package com.ngocstore.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ngocstore.order.dto.OrderDtos;
import com.ngocstore.order.entity.Order;
import com.ngocstore.order.entity.OrderItem;
import com.ngocstore.order.entity.PaymentStatus;
import com.ngocstore.order.entity.ShippingStatus;
import com.ngocstore.order.repository.OrderRepository;
import com.ngocstore.order.security.StatelessJwtFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OrderDomainService {

    private static final String ORDER_STATUS_PREFIX = "ngoc:order:status:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final OrderServiceClients clients;
    private final OrderKafkaProducer kafkaProducer;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    public OrderDomainService(
            OrderRepository orderRepository,
            OrderServiceClients clients,
            OrderKafkaProducer kafkaProducer,
            ObjectMapper objectMapper,
            @Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.orderRepository = orderRepository;
        this.clients = clients;
        this.kafkaProducer = kafkaProducer;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    /**
     * Multi-Saler Distributed Checkout using Saga Orchestration + Compensation:
     * 1. Reserve stock atomically on catalog-service (PESSIMISTIC_WRITE)
     * 2. Verify live Saler bank account on auth-service
     * 3. Split orders by Saler, generate VietQR via payment-service, persist to ngoc_order_db
     * 4. On ANY failure after Step 1, automatically compensate by calling catalog-service /internal/stock/restore!
     */
    @Transactional
    public OrderDtos.CheckoutResponse checkout(OrderDtos.OrderCheckoutRequest req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new IllegalArgumentException("Giỏ hàng của bạn đang trống!");
        }
        if (req.getCustomerName() == null || req.getCustomerName().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập họ và tên người nhận!");
        }
        if (req.getCustomerPhone() == null || req.getCustomerPhone().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập số điện thoại nhận hàng!");
        }
        String normalizedPhone = req.getCustomerPhone().replaceAll("[\\s.\\-]", "");
        if (!normalizedPhone.matches("^(\\+84|84|0)[0-9]{8,10}$")) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ! Vui lòng nhập số điện thoại Việt Nam (9-11 số).");
        }
        if (req.getCustomerAddress() == null || req.getCustomerAddress().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ nhận hàng!");
        }

        // Step 1: Reserve stock remotely in catalog-service
        List<OrderDtos.ReservedItemSnapshot> reserved = clients.reserveStock(req.getItems());

        try {
            // Step 2: Group reserved items by Saler and verify each Saler's bank account via auth-service
            Map<Long, OrderDtos.SalerSnapshot> salerMap = new LinkedHashMap<>();
            Map<Long, List<OrderItem>> itemsBySaler = new LinkedHashMap<>();
            Map<Long, BigDecimal> totalBySaler = new LinkedHashMap<>();

            for (OrderDtos.ReservedItemSnapshot snap : reserved) {
                Long salerId = snap.getSalerId();
                OrderDtos.SalerSnapshot saler = salerMap.computeIfAbsent(salerId, id -> {
                    OrderDtos.SalerSnapshot s = clients.fetchSaler(id);
                    if (s == null || s.getBankAccountNo() == null || s.getBankAccountNo().isBlank()) {
                        String name = s != null && s.getShopName() != null ? s.getShopName() : ("Saler #" + id);
                        throw new IllegalArgumentException(
                                "Cửa hàng '" + name + "' chưa cấu hình tài khoản ngân hàng VietQR nên tạm thời chưa thể nhận đơn!");
                    }
                    return s;
                });

                BigDecimal itemTotal = snap.getPrice().multiply(BigDecimal.valueOf(snap.getQuantity()));
                OrderItem oi = OrderItem.builder()
                        .productId(snap.getProductId())
                        .productName(snap.getProductName())
                        .productImage(snap.getProductImage())
                        .bangleType(snap.getBangleType())
                        .wristSize(snap.getWristSize())
                        .quantity(snap.getQuantity())
                        .price(snap.getPrice())
                        .totalPrice(itemTotal)
                        .build();

                itemsBySaler.computeIfAbsent(salerId, k -> new ArrayList<>()).add(oi);
                totalBySaler.merge(salerId, itemTotal, BigDecimal::add);
            }

            // Step 3: Persist per-Saler Orders, generate VietQR, cache & publish Kafka events
            List<OrderDtos.OrderResponse> created = new ArrayList<>();
            BigDecimal grandTotal = BigDecimal.ZERO;

            for (Map.Entry<Long, OrderDtos.SalerSnapshot> entry : salerMap.entrySet()) {
                Long salerId = entry.getKey();
                OrderDtos.SalerSnapshot saler = entry.getValue();
                List<OrderItem> salerItems = itemsBySaler.get(salerId);
                BigDecimal salerTotal = totalBySaler.get(salerId);
                grandTotal = grandTotal.add(salerTotal);

                String orderCode = generateUniqueOrderCode();
                String qrUrl = clients.generateVietQrUrl(
                        saler.getBankCode(), saler.getBankAccountNo(), saler.getBankAccountName(), salerTotal, orderCode);

                LocalDateTime now = LocalDateTime.now();
                Order order = Order.builder()
                        .orderCode(orderCode)
                        .buyerId(req.getBuyerId())
                        .salerId(saler.getId())
                        .salerName(saler.getFullName())
                        .salerPhone(saler.getPhone())
                        .salerAddress(saler.getAddress())
                        .shopName(saler.getShopName())
                        .bankName(saler.getBankName())
                        .bankCode(saler.getBankCode())
                        .bankAccountNo(saler.getBankAccountNo())
                        .bankAccountName(saler.getBankAccountName())
                        .customerName(req.getCustomerName().trim())
                        .customerPhone(normalizedPhone)
                        .customerAddress(req.getCustomerAddress().trim())
                        .customerNote(req.getCustomerNote() != null ? req.getCustomerNote().trim() : null)
                        .totalAmount(salerTotal)
                        .paidAmount(BigDecimal.ZERO)
                        .paymentStatus(PaymentStatus.PENDING)
                        .shippingStatus(ShippingStatus.PENDING)
                        .paymentMethod("VIETQR")
                        .qrCodeUrl(qrUrl)
                        .createdAt(now)
                        .expiresAt(now.plusMinutes(15))
                        .stockRestored(false)
                        .items(new ArrayList<>())
                        .build();

                for (OrderItem oi : salerItems) {
                    oi.setOrder(order);
                    order.getItems().add(oi);
                }

                order = orderRepository.save(order);
                OrderDtos.OrderResponse resp = OrderDtos.OrderResponse.fromEntity(order);
                cacheOrderStatus(orderCode, resp);
                kafkaProducer.publishOrderCreated(order);
                created.add(resp);
            }

            return OrderDtos.CheckoutResponse.builder()
                    .splitBySaler(created.size() > 1)
                    .orderCount(created.size())
                    .grandTotal(grandTotal)
                    .primaryOrder(created.get(0))
                    .orders(created)
                    .build();
        } catch (RuntimeException ex) {
            // Saga Compensation: release reserved stock back to catalog-service immediately!
            List<OrderDtos.CartItemDto> toRestore = reserved.stream()
                    .map(r -> new OrderDtos.CartItemDto(r.getProductId(), r.getQuantity()))
                    .collect(Collectors.toList());
            log.warn("[ORDER-MS][SAGA] Checkout failed ({}), compensating stock restore for {} items", ex.getMessage(), toRestore.size());
            clients.restoreStock(toRestore);
            throw ex;
        }
    }

    /**
     * Called internally by payment-service when verified webhook or simulation money arrives.
     */
    @Transactional
    public Map<String, Object> reconcilePayment(
            String orderCode, BigDecimal amount, String receivedAccount, String refNo) {
        Optional<Order> opt = orderRepository.findByOrderCode(orderCode.trim().toUpperCase());
        if (opt.isEmpty()) {
            return Map.of("success", false, "code", "ORDER_NOT_FOUND", "txStatus", "UNMATCHED",
                    "message", "Không tìm thấy đơn hàng: " + orderCode);
        }

        Order order = opt.get();
        String expectedAccount = order.getBankAccountNo();

        if (receivedAccount != null && !receivedAccount.isBlank()
                && expectedAccount != null && !expectedAccount.isBlank()
                && !normalizeAccount(receivedAccount).equals(normalizeAccount(expectedAccount))) {
            return Map.of(
                    "success", false, "code", "ACCOUNT_MISMATCH", "txStatus", "ACCOUNT_MISMATCH",
                    "orderId", order.getId(), "expectedAmount", order.getTotalAmount(), "expectedAccount", expectedAccount,
                    "message", "Số tài khoản nhận tiền (" + receivedAccount + ") không khớp STK Saler (" + expectedAccount + ")!");
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return Map.of(
                    "success", true, "code", "ALREADY_PAID", "txStatus", "OVERPAID",
                    "orderId", order.getId(), "expectedAmount", order.getTotalAmount(), "expectedAccount", expectedAccount,
                    "message", "Đơn hàng " + orderCode + " đã được thanh toán đủ trước đó.");
        }

        BigDecimal prevPaid = order.getPaidAmount() != null ? order.getPaidAmount() : BigDecimal.ZERO;
        BigDecimal newPaid = prevPaid.add(amount);
        order.setPaidAmount(newPaid);
        BigDecimal remaining = order.getTotalAmount().subtract(newPaid);

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            order.setPaymentStatus(PaymentStatus.PARTIAL);
            order.setExpiresAt(LocalDateTime.now().plusMinutes(15));
            order.setQrCodeUrl(clients.generateVietQrUrl(
                    order.getBankCode(), order.getBankAccountNo(), order.getBankAccountName(), remaining, order.getOrderCode()));
            orderRepository.save(order);
            evictOrderStatus(order.getOrderCode());
            kafkaProducer.publishPaymentVerified(order, "PARTIAL", amount, remaining, refNo);

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("success", true);
            res.put("code", "PARTIAL");
            res.put("txStatus", "PARTIAL");
            res.put("orderId", order.getId());
            res.put("expectedAmount", order.getTotalAmount());
            res.put("expectedAccount", expectedAccount);
            res.put("paidAmount", newPaid);
            res.put("remainingAmount", remaining);
            res.put("message", "Đã nhận " + amount.longValue() + "đ. Còn thiếu " + remaining.longValue() + "đ.");
            return res;
        }

        // Full payment arrived! Re-reserve stock on catalog-service if previously restored on expiry
        if (Boolean.TRUE.equals(order.getStockRestored()) && order.getItems() != null) {
            try {
                List<OrderDtos.CartItemDto> reReserve = order.getItems().stream()
                        .filter(i -> i.getProductId() != null)
                        .map(i -> new OrderDtos.CartItemDto(i.getProductId(), i.getQuantity()))
                        .collect(Collectors.toList());
                if (!reReserve.isEmpty()) clients.reserveStock(reReserve);
                order.setStockRestored(false);
            } catch (Exception e) {
                log.warn("Late payment re-reserve warning for {}: {}", order.getOrderCode(), e.getMessage());
            }
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(LocalDateTime.now());
        if (order.getShippingStatus() == ShippingStatus.PENDING || order.getShippingStatus() == ShippingStatus.CANCELLED) {
            order.setShippingStatus(ShippingStatus.CONFIRMED);
        }
        orderRepository.save(order);
        evictOrderStatus(order.getOrderCode());

        String txStatus = remaining.compareTo(BigDecimal.ZERO) < 0 ? "OVERPAID" : "MATCHED";
        kafkaProducer.publishPaymentVerified(order, txStatus, amount, BigDecimal.ZERO, refNo);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("code", txStatus);
        res.put("txStatus", txStatus);
        res.put("orderId", order.getId());
        res.put("expectedAmount", order.getTotalAmount());
        res.put("expectedAccount", expectedAccount);
        res.put("message", "Xác nhận tiền đã về đủ tài khoản người bán thành công!");
        return res;
    }

    public OrderDtos.OrderResponse getOrderByCode(String code) {
        Order o = orderRepository.findByOrderCode(code.trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + code));
        return OrderDtos.OrderResponse.fromEntity(o, false);
    }

    public OrderDtos.OrderResponse getOrderStatus(String code) {
        String upper = code.trim().toUpperCase();
        OrderDtos.OrderResponse cached = getCachedOrderStatus(upper);
        if (cached != null) return cached;
        OrderDtos.OrderResponse fresh = getOrderByCode(upper);
        cacheOrderStatus(upper, fresh);
        return fresh;
    }

    public List<OrderDtos.OrderResponse> getOrdersByCustomerPhone(String phone, StatelessJwtFilter.UserPrincipal actor) {
        boolean isAdmin = actor != null && "ADMIN".equalsIgnoreCase(actor.getRole());
        return orderRepository.findByCustomerPhoneOrderByCreatedAtDesc(phone.trim()).stream()
                .map(o -> {
                    boolean isOwner = actor != null && o.getBuyerId() != null && o.getBuyerId().equals(actor.getId());
                    return OrderDtos.OrderResponse.fromEntity(o, !(isAdmin || isOwner));
                })
                .collect(Collectors.toList());
    }

    public List<OrderDtos.OrderResponse> getOrdersByBuyer(Long buyerId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId).stream()
                .map(o -> OrderDtos.OrderResponse.fromEntity(o, false))
                .collect(Collectors.toList());
    }

    public List<OrderDtos.OrderResponse> getOrdersBySaler(Long salerId) {
        return orderRepository.findBySalerIdOrderByCreatedAtDesc(salerId).stream()
                .map(o -> OrderDtos.OrderResponse.fromEntity(o, false))
                .collect(Collectors.toList());
    }

    public List<OrderDtos.OrderResponse> getAllOrdersAdmin() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(o -> OrderDtos.OrderResponse.fromEntity(o, false))
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderDtos.OrderResponse updateShippingStatus(
            Long orderId, StatelessJwtFilter.UserPrincipal actor, ShippingStatus status, String carrier, String tracking) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(actor.getRole());
        boolean isOwnerSaler = order.getSalerId() != null && order.getSalerId().equals(actor.getId());
        if (!isAdmin && !isOwnerSaler) {
            throw new SecurityException("Bạn không có quyền cập nhật đơn hàng thuộc cửa hàng khác!");
        }

        order.setShippingStatus(status);
        if (carrier != null) order.setShippingCarrier(carrier.isBlank() ? null : carrier.trim());
        if (tracking != null) order.setTrackingNumber(tracking.isBlank() ? null : tracking.trim());

        if (status == ShippingStatus.CANCELLED) {
            if (order.getPaymentStatus() == PaymentStatus.PENDING) order.setPaymentStatus(PaymentStatus.CANCELLED);
            restoreOrderStock(order);
        }

        order = orderRepository.save(order);
        evictOrderStatus(order.getOrderCode());
        kafkaProducer.publishShippingUpdated(order);
        return OrderDtos.OrderResponse.fromEntity(order, false);
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void expireUnpaidOrders() {
        List<Order> expired = orderRepository.findByPaymentStatusInAndExpiresAtBefore(
                List.of(PaymentStatus.PENDING), LocalDateTime.now());
        for (Order order : expired) {
            order.setPaymentStatus(PaymentStatus.EXPIRED);
            order.setShippingStatus(ShippingStatus.CANCELLED);
            restoreOrderStock(order);
            orderRepository.save(order);
            evictOrderStatus(order.getOrderCode());
            log.info("[ORDER-MS] Auto-expired unpaid order {} and restored stock via catalog-service.", order.getOrderCode());
        }
    }

    public Map<String, Object> getSalerStatistics(Long salerId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRevenue", orderRepository.sumTotalAmountBySalerAndStatus(salerId, PaymentStatus.PAID));
        stats.put("totalOrders", orderRepository.countBySalerId(salerId));
        stats.put("paidOrdersCount", orderRepository.countBySalerIdAndPaymentStatus(salerId, PaymentStatus.PAID));
        stats.put("pendingOrdersCount", orderRepository.countBySalerIdAndPaymentStatusIn(salerId, List.of(PaymentStatus.PENDING, PaymentStatus.PARTIAL)));
        stats.put("totalProducts", clients.fetchSalerProductCount(salerId));
        return stats;
    }

    public Map<String, Object> getAdminDashboardStats() {
        Map<String, Object> userStats = clients.fetchAdminUserStats();
        Map<String, Object> catalogStats = clients.fetchAdminCatalogStats();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRevenue", orderRepository.sumTotalAmountByStatus(PaymentStatus.PAID));
        stats.put("totalOrders", orderRepository.count());
        stats.put("paidOrders", orderRepository.countByPaymentStatus(PaymentStatus.PAID));
        stats.put("pendingOrders", orderRepository.countByPaymentStatusIn(List.of(PaymentStatus.PENDING, PaymentStatus.PARTIAL)));
        stats.put("totalProducts", catalogStats.getOrDefault("totalProducts", 0));
        stats.put("totalUsers", userStats.getOrDefault("totalUsers", 0));
        stats.put("salersCount", userStats.getOrDefault("salersCount", 0));
        stats.put("buyersCount", userStats.getOrDefault("buyersCount", 0));
        return stats;
    }

    public Map<String, Object> getHealthStatus() {
        return Map.of(
                "service", "order-service",
                "status", "UP",
                "orders", orderRepository.count(),
                "publishedEvents", kafkaProducer.getPublishedCount()
        );
    }

    private void restoreOrderStock(Order order) {
        if (Boolean.TRUE.equals(order.getStockRestored()) || order.getItems() == null) return;
        List<OrderDtos.CartItemDto> items = order.getItems().stream()
                .filter(i -> i.getProductId() != null)
                .map(i -> new OrderDtos.CartItemDto(i.getProductId(), i.getQuantity()))
                .collect(Collectors.toList());
        if (!items.isEmpty()) clients.restoreStock(items);
        order.setStockRestored(true);
    }

    private String normalizeAccount(String acc) {
        return acc.replaceAll("[^0-9A-Za-z]", "").toUpperCase();
    }

    private String generateUniqueOrderCode() {
        for (int i = 0; i < 20; i++) {
            String candidate = "NGOC" + (100000 + RANDOM.nextInt(900000));
            if (!orderRepository.existsByOrderCode(candidate)) return candidate;
        }
        return "NGOC" + System.currentTimeMillis();
    }

    private OrderDtos.OrderResponse getCachedOrderStatus(String code) {
        if (!redisEnabled || redisTemplate == null) return null;
        try {
            String raw = redisTemplate.opsForValue().get(ORDER_STATUS_PREFIX + code);
            return raw != null ? objectMapper.readValue(raw, OrderDtos.OrderResponse.class) : null;
        } catch (Exception e) { return null; }
    }

    private void cacheOrderStatus(String code, OrderDtos.OrderResponse dto) {
        if (!redisEnabled || redisTemplate == null || dto == null) return;
        try {
            redisTemplate.opsForValue().set(ORDER_STATUS_PREFIX + code, objectMapper.writeValueAsString(dto), Duration.ofSeconds(20));
        } catch (Exception ignored) {}
    }

    private void evictOrderStatus(String code) {
        if (!redisEnabled || redisTemplate == null || code == null) return;
        try { redisTemplate.delete(ORDER_STATUS_PREFIX + code.toUpperCase()); } catch (Exception ignored) {}
    }
}
