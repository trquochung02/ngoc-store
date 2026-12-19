package com.ngocstore.service;

import com.ngocstore.dto.CartItemDto;
import com.ngocstore.dto.CheckoutResponse;
import com.ngocstore.dto.OrderCheckoutRequest;
import com.ngocstore.dto.OrderResponse;
import com.ngocstore.entity.*;
import com.ngocstore.repository.OrderItemRepository;
import com.ngocstore.repository.OrderRepository;
import com.ngocstore.repository.ProductRepository;
import com.ngocstore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final PaymentService paymentService;
    private final RedisCacheService redisCacheService;
    private final OrderEventProducer orderEventProducer;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Multi-Saler Checkout with Pessimistic Stock Locking & Immediate 15-Minute Stock Reservation.
     * Automatically splits cart items belonging to different Salers into separate Orders,
     * each with its own VietQR linked to that exact Saler's bank account!
     */
    @Transactional
    public CheckoutResponse checkout(OrderCheckoutRequest req) {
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
        req.setCustomerPhone(normalizedPhone);
        if (req.getCustomerAddress() == null || req.getCustomerAddress().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ nhận hàng!");
        }

        User buyer = null;
        if (req.getBuyerId() != null) {
            buyer = userRepository.findById(req.getBuyerId()).orElse(null);
        }

        // Consolidate duplicate productIds in request & sort by ID to prevent DB lock deadlocks
        Map<Long, Integer> qtyByProduct = new TreeMap<>();
        for (CartItemDto dto : req.getItems()) {
            if (dto.getProductId() == null || dto.getQuantity() == null || dto.getQuantity() <= 0) {
                throw new IllegalArgumentException("Số lượng sản phẩm không hợp lệ!");
            }
            qtyByProduct.merge(dto.getProductId(), dto.getQuantity(), Integer::sum);
        }

        // Lock products FOR UPDATE, verify stock, reserve immediately, and group by Saler ID
        Map<Long, User> salerMap = new LinkedHashMap<>();
        Map<Long, List<OrderItem>> itemsBySaler = new LinkedHashMap<>();
        Map<Long, BigDecimal> totalBySaler = new LinkedHashMap<>();

        for (Map.Entry<Long, Integer> entry : qtyByProduct.entrySet()) {
            Long productId = entry.getKey();
            int qty = entry.getValue();

            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không tồn tại: #" + productId));

            if ("DELETED".equalsIgnoreCase(product.getStatus()) || "HIDDEN".equalsIgnoreCase(product.getStatus())) {
                throw new IllegalArgumentException("Sản phẩm '" + product.getName() + "' hiện không mở bán!");
            }
            if (product.getStock() == null || product.getStock() < qty) {
                throw new IllegalArgumentException(
                        "Sản phẩm '" + product.getName() + "' chỉ còn " + (product.getStock() != null ? product.getStock() : 0)
                                + " tác phẩm trong kho (có thể khách khác vừa giữ chỗ thanh toán)!");
            }

            User saler = product.getSaler();
            if (saler == null) {
                throw new IllegalArgumentException("Không tìm thấy thông tin người bán cho sản phẩm: " + product.getName());
            }
            if (saler.getBankAccountNo() == null || saler.getBankAccountNo().isBlank()) {
                throw new IllegalArgumentException(
                        "Cửa hàng '" + (saler.getShopName() != null ? saler.getShopName() : saler.getFullName())
                                + "' chưa cấu hình tài khoản ngân hàng VietQR nên tạm thời chưa thể nhận đơn!");
            }

            // Reserve stock immediately so unique jade items (stock=1) cannot be double-bought!
            int remainingStock = product.getStock() - qty;
            product.setStock(remainingStock);
            if (remainingStock == 0) {
                product.setStatus("SOLD_OUT");
            }
            productRepository.save(product);

            BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(qty));

            String primaryImage = null;
            if (product.getImages() != null && !product.getImages().isEmpty()) {
                primaryImage = product.getImages().stream()
                        .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                        .findFirst()
                        .map(ProductImage::getImageUrl)
                        .orElse(product.getImages().get(0).getImageUrl());
            }

            OrderItem orderItem = OrderItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .productImage(primaryImage)
                    .bangleType(product.getBangleType())
                    .wristSize(product.getWristSize())
                    .quantity(qty)
                    .price(product.getPrice())
                    .totalPrice(itemTotal)
                    .build();

            Long salerId = saler.getId();
            salerMap.putIfAbsent(salerId, saler);
            itemsBySaler.computeIfAbsent(salerId, k -> new ArrayList<>()).add(orderItem);
            totalBySaler.merge(salerId, itemTotal, BigDecimal::add);
        }

        List<OrderResponse> createdResponses = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (Map.Entry<Long, User> entry : salerMap.entrySet()) {
            Long salerId = entry.getKey();
            User saler = entry.getValue();
            List<OrderItem> salerItems = itemsBySaler.get(salerId);
            BigDecimal salerTotal = totalBySaler.get(salerId);
            grandTotal = grandTotal.add(salerTotal);

            String orderCode = generateUniqueOrderCode();
            String qrUrl = paymentService.generateVietQrUrl(
                    saler.getBankCode(),
                    saler.getBankAccountNo(),
                    saler.getBankAccountName(),
                    salerTotal,
                    orderCode
            );

            LocalDateTime now = LocalDateTime.now();
            Order order = Order.builder()
                    .orderCode(orderCode)
                    .buyer(buyer)
                    .saler(saler)
                    .customerName(req.getCustomerName().trim())
                    .customerPhone(req.getCustomerPhone().trim())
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
                    .build();

            order = orderRepository.save(order);

            for (OrderItem oi : salerItems) {
                oi.setOrder(order);
                orderItemRepository.save(oi);
            }
            order.setItems(salerItems);

            log.info("Created order {} for Saler [{}] ({}) total={}",
                    orderCode, saler.getShopName(), saler.getBankAccountNo(), salerTotal);

            OrderResponse response = OrderResponse.fromEntity(order);
            redisCacheService.cacheOrderStatus(orderCode, response);
            orderEventProducer.publishOrderCreated(order);
            createdResponses.add(response);
        }

        redisCacheService.evictCatalogAndProducts();

        return CheckoutResponse.builder()
                .splitBySaler(createdResponses.size() > 1)
                .orderCount(createdResponses.size())
                .grandTotal(grandTotal)
                .primaryOrder(createdResponses.get(0))
                .orders(createdResponses)
                .build();
    }

    public OrderResponse getOrderByCode(String orderCode) {
        Order order = orderRepository.findByOrderCode(orderCode.trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + orderCode));
        return OrderResponse.fromEntity(order, false);
    }

    public OrderResponse getOrderStatus(String orderCode) {
        String code = orderCode.trim().toUpperCase();
        OrderResponse cached = redisCacheService.getCachedOrderStatus(code);
        if (cached != null) {
            return cached;
        }
        Order order = orderRepository.findByOrderCode(code)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + orderCode));
        OrderResponse response = OrderResponse.fromEntity(order, false);
        redisCacheService.cacheOrderStatus(code, response);
        return response;
    }

    /**
     * Public phone lookup masks exact customer address & middle digits of phone for privacy
     * unless the caller is authenticated as that buyer or an ADMIN.
     */
    public List<OrderResponse> getOrdersByCustomerPhone(String phone, User requester) {
        boolean isAdmin = requester != null && requester.getRole() == Role.ADMIN;
        return orderRepository.findByCustomerPhoneOrderByCreatedAtDesc(phone.trim()).stream()
                .map(o -> {
                    boolean isOwner = requester != null && o.getBuyer() != null
                            && o.getBuyer().getId().equals(requester.getId());
                    boolean mask = !(isAdmin || isOwner);
                    return OrderResponse.fromEntity(o, mask);
                })
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getOrdersByBuyer(Long buyerId) {
        return orderRepository.findByBuyer_IdOrderByCreatedAtDesc(buyerId).stream()
                .map(o -> OrderResponse.fromEntity(o, false))
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getOrdersBySaler(Long salerId) {
        return orderRepository.findBySaler_IdOrderByCreatedAtDesc(salerId).stream()
                .map(o -> OrderResponse.fromEntity(o, false))
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getAllOrdersAdmin() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(o -> OrderResponse.fromEntity(o, false))
                .collect(Collectors.toList());
    }

    /**
     * Enforces Saler ownership check, updates shipping status + carrier + tracking number,
     * and restores stock safely if order is CANCELLED.
     */
    @Transactional
    public OrderResponse updateShippingStatus(Long orderId, User actor, ShippingStatus status, String carrier, String trackingNumber) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng!"));

        boolean isAdmin = actor.getRole() == Role.ADMIN;
        boolean isOwnerSaler = order.getSaler() != null && order.getSaler().getId().equals(actor.getId());
        if (!isAdmin && !isOwnerSaler) {
            throw new SecurityException("Bạn không có quyền cập nhật đơn hàng thuộc cửa hàng khác!");
        }

        order.setShippingStatus(status);
        if (carrier != null) {
            order.setShippingCarrier(carrier.isBlank() ? null : carrier.trim());
        }
        if (trackingNumber != null) {
            order.setTrackingNumber(trackingNumber.isBlank() ? null : trackingNumber.trim());
        }

        if (status == ShippingStatus.CANCELLED) {
            if (order.getPaymentStatus() == PaymentStatus.PENDING) {
                order.setPaymentStatus(PaymentStatus.CANCELLED);
            }
            restoreStockForOrder(order);
        }

        order = orderRepository.save(order);
        redisCacheService.evictOrderStatus(order.getOrderCode());
        if (status == ShippingStatus.CANCELLED) {
            redisCacheService.evictCatalogAndProducts();
        }
        orderEventProducer.publishShippingUpdated(order);
        return OrderResponse.fromEntity(order, false);
    }

    /**
     * Expires unpaid PENDING orders past expiresAt and restores reserved jade stock.
     */
    @Transactional
    public int expireUnpaidOrders() {
        List<Order> expired = orderRepository.findByPaymentStatusInAndExpiresAtBefore(
                List.of(PaymentStatus.PENDING),
                LocalDateTime.now()
        );
        int count = 0;
        for (Order order : expired) {
            order.setPaymentStatus(PaymentStatus.EXPIRED);
            order.setShippingStatus(ShippingStatus.CANCELLED);
            restoreStockForOrder(order);
            orderRepository.save(order);
            redisCacheService.evictOrderStatus(order.getOrderCode());
            count++;
            log.info("Auto-expired unpaid order {} and restored reserved stock.", order.getOrderCode());
        }
        if (count > 0) {
            redisCacheService.evictCatalogAndProducts();
        }
        return count;
    }

    private void restoreStockForOrder(Order order) {
        if (Boolean.TRUE.equals(order.getStockRestored()) || order.getItems() == null) {
            return;
        }
        for (OrderItem item : order.getItems()) {
            if (item.getProduct() != null) {
                Product p = productRepository.findByIdForUpdate(item.getProduct().getId()).orElse(null);
                if (p != null) {
                    int restored = (p.getStock() != null ? p.getStock() : 0) + item.getQuantity();
                    p.setStock(restored);
                    if (restored > 0 && "SOLD_OUT".equalsIgnoreCase(p.getStatus())) {
                        p.setStatus("ACTIVE");
                    }
                    productRepository.save(p);
                }
            }
        }
        order.setStockRestored(true);
    }

    private String generateUniqueOrderCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = "NGOC" + (100000 + RANDOM.nextInt(900000));
            if (!orderRepository.existsByOrderCode(candidate)) {
                return candidate;
            }
        }
        return "NGOC" + System.currentTimeMillis();
    }
}
