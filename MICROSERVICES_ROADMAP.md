# Kiến Trúc Microservices Hoàn Chỉnh — Bảo Các Ngọc Quý (6/6 Dịch Vụ Độc Lập)

Toàn bộ hệ thống **Bảo Các Ngọc Quý** đã hoàn tất quá trình chuyển đổi 5 giai đoạn theo mô hình **Strangler Fig** thành **6 Microservices Java 17 độc lập**, tuân thủ **Database-per-Service**, giao tiếp sự kiện bất đồng bộ qua **Apache Kafka (KRaft)**, tối ưu tốc độ & bảo mật thu hồi JWT tức thì qua **Redis 7**, và định tuyến minh bạch qua **Nginx API Gateway**.

## Kiến Trúc Hệ Thống (Target Topology — Đã Hoàn Thành 100%)

```mermaid
flowchart TD
    Client["Trình duyệt / GitHub Pages / Mobile"] --> GW["Nginx API Gateway (:80 / :443)<br/>Chặn tuyệt đối /internal/** từ ngoài"]

    GW -->|"/api/auth/**, /api/products/salers,<br/>/api/admin/users, /api/admin/infra-status"| Auth["auth-service (:8081)"]
    GW -->|"/api/products/**, /api/categories/**,<br/>/api/saler/products, /api/admin/products"| Catalog["catalog-service (:8082)"]
    GW -->|"/api/payment/**, /api/admin/transactions"| Pay["payment-service (:8083)"]
    GW -->|"/api/files/**, /uploads/**"| Media["media-service (:8084)"]
    GW -->|"/api/notifications/**"| Notif["notification-service (:8085)"]
    GW -->|"/api/orders/**, /api/saler/orders,<br/>/api/admin/orders, /api/admin/dashboard"| Order["order-service (:8086)"]

    Order -.->|"Saga: /internal/stock/reserve & restore"| Catalog
    Order -.->|"Verify STK Saler: /internal/users/{id}"| Auth
    Order -.->|"VietQR: /internal/payment/vietqr"| Pay
    Pay -.->|"Reconcile: /internal/orders/reconcile"| Order

    Auth --> Redis["Redis 7 (Cache + JWT Revocation + SETNX)"]
    Catalog --> Redis
    Pay --> Redis
    Media --> Redis
    Order --> Redis

    Order -->|"publish orders / payments / shipping"| Kafka["Apache Kafka 3.8 KRaft"]
    Kafka -->|"consume all domain events"| Notif

    Auth --> DbAuth[("ngoc_auth_db")]
    Catalog --> DbCat[("ngoc_catalog_db")]
    Order --> DbOrd[("ngoc_order_db")]
    Pay --> DbPay[("ngoc_payment_db")]
    Media --> VolMedia[("ms_uploads_data")]
    Notif --> TG["Telegram Bot API / Audit Feed"]
```

## Trạng Thái 5 Giai Đoạn Triển Khai

| Giai đoạn | Microservice | Cổng | Ranh giới dữ liệu / Hạ tầng | Trạng thái |
| :--- | :--- | :---: | :--- | :--- |
| **Phase 1** | **`notification-service`** | `8085` | Stateless Kafka Consumer (`ngoc.orders.created`, `ngoc.payments.verified`, `ngoc.shipping.updated`) + Telegram Bot + Ring-buffer | **Hoàn thành (Tested)** |
| **Phase 2** | **`media-service`** | `8084` | Volume ảnh/video soi ngọc, xác thực JWT Stateless + Redis Revocation | **Hoàn thành (Tested)** |
| **Phase 3** | **`catalog-service`** | `8082` | Schema riêng `ngoc_catalog_db`, Redis Catalog Cache, khóa tồn kho `PESSIMISTIC_WRITE` (`/internal/stock/reserve` & `/restore`) | **Hoàn thành (Tested)** |
| **Phase 4** | **`payment-service`** | `8083` | Schema riêng `ngoc_payment_db` (`bank_transactions`), Webhook SePay/Casso 3 lớp + Redis `SETNX` + VietQR | **Hoàn thành (Tested)** |
| **Phase 5** | **`auth-service` + `order-service`** | `8081` / `8086` | `ngoc_auth_db` (JWT Authority, cấu hình STK Saler, Redis JWT Revocation) + `ngoc_order_db` (tách đơn đa Saler, **Saga bù trừ kho**, auto-expire 15p, Kafka Producer) | **Hoàn thành (Tested)** |

## Hai Chế Độ Khởi Chạy Linh Hoạt

1. **Chế độ Full Microservices (6 dịch vụ độc lập — không chạy Monolith, khuyến nghị cho VPS >= 2 GB RAM như Oracle Cloud ARM 12 GB):**
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\sandbox\scripts\microservices-up.ps1
   ```
   *(Hoặc trên Linux/VPS: `cd sandbox && docker compose -f docker-compose.microservices.yml --env-file .env.sandbox up -d --build`)*
2. **Chế độ Hybrid Tiết Kiệm RAM (cho máy cá nhân WSL2 1.28 GB RAM — lõi Backend + `notification-service` + `media-service`):**
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\sandbox\scripts\sandbox-up.ps1
   ```
