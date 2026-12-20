# Lộ Trình Chuyển Đổi Sang Kiến Trúc Microservices (Strangler Fig)

Hệ thống **Bảo Các Ngọc Quý** được tách dần từ Monolith (`backend`) sang **6 Microservices độc lập** theo đúng nguyên tắc **Strangler Fig Pattern**:
- **Không làm gián đoạn Frontend & API hiện tại:** `ngoc-sandbox-nginx` đóng vai trò **API Gateway** định tuyến theo đường dẫn (`/api/notifications/`, `/api/files/`, `/uploads/`, `/api/products/`, `/api/payment/`, `/api/orders/`, `/api/auth/`).
- **Giao tiếp bất đồng bộ qua Apache Kafka (KRaft):** Các sự kiện `ngoc.orders.created`, `ngoc.payments.verified`, `ngoc.shipping.updated` giúp các service không gọi chồng chéo nhau.
- **Bảo mật Stateless JWT + Redis Revocation:** Khi Admin khóa tài khoản, `auth` ghi khóa `ngoc:user:revoked:{userId}` lên Redis để mọi microservice từ chối JWT ngay lập tức trong `< 2ms` mà không cần truy vấn chéo database.

## Kiến Trúc Đích (Target Microservices Topology)

```mermaid
flowchart TD
    Client["Trình duyệt / GitHub Pages / Mobile"] --> GW["Nginx API Gateway (:80 / :443)"]

    GW -->|"/api/notifications/**"| Notif["notification-service (:8085)"]
    GW -->|"/api/files/** & /uploads/**"| Media["media-service (:8084)"]
    GW -->|"/api/products/** & /api/categories/**"| Catalog["catalog-service (:8082)"]
    GW -->|"/api/payment/** & /api/admin/transactions"| Pay["payment-service (:8083)"]
    GW -->|"/api/orders/**"| Order["order-service (:8086)"]
    GW -->|"/api/auth/** & /api/admin/users"| Auth["auth-service (:8081)"]

    Auth --> Redis["Redis 7 (Cache + JWT Revocation + SETNX)"]
    Media --> Redis
    Catalog --> Redis
    Pay --> Redis
    Order --> Redis

    Order -->|"publish orders/shipping"| Kafka["Apache Kafka 3.8 KRaft"]
    Pay -->|"publish payments.verified"| Kafka
    Kafka -->|"consume all domain events"| Notif
    Kafka -->|"consume payments.verified"| Order

    Auth --> DbAuth[("ngoc_auth_db")]
    Catalog --> DbCat[("ngoc_catalog_db")]
    Order --> DbOrd[("ngoc_order_db")]
    Pay --> DbPay[("ngoc_payment_db")]
    Media --> VolMedia[("sandbox_uploads_data")]
    Notif --> TG["Telegram Bot API / Audit Feed"]
```

## Lộ Trình 5 Giai Đoạn Triển Khai

| Giai đoạn | Microservice | Cổng | Ranh giới dữ liệu / Hạ tầng | Trạng thái |
| :--- | :--- | :---: | :--- | :--- |
| **Phase 1** | **`notification-service`** | `8085` | Stateless Kafka Consumer (`ngoc.orders.created`, `ngoc.payments.verified`, `ngoc.shipping.updated`) + Telegram Bot + Ring-buffer sự kiện gần nhất | **Hoàn thành (Tested)** |
| **Phase 2** | **`media-service`** | `8084` | Volume ảnh/video soi ngọc (`sandbox_uploads_data`), kiểm tra định dạng/chống path-traversal, xác thực JWT Stateless + Redis Revocation | **Hoàn thành (Tested)** |
| **Phase 3** | **`catalog-service`** | `8082` | Schema `ngoc_catalog_db` (`products`, `product_images`, `categories`), Redis Catalog Cache, internal API giữ/hoàn kho | Tiếp theo |
| **Phase 4** | **`payment-service`** | `8083` | Schema `ngoc_payment_db` (`bank_transactions`), VietQR generator, Webhook SePay/Casso 3 lớp + Redis `SETNX`, phát Kafka `ngoc.payments.verified` | Tiếp theo |
| **Phase 5** | **`auth-service` + `order-service`** | `8081` / `8086` | Tách nốt lõi `ngoc_auth_db` (`users`, JWT, cấu hình ngân hàng Saler) và `ngoc_order_db` (`orders`, `order_items`, tách đơn đa Saler, Scheduler 15 phút) | Hoàn tất cắt Monolith |

> [!TIP]
> **Tối ưu RAM cho máy cá nhân & Oracle Cloud VPS:**
> - **Phase 1 + Phase 2** không dùng JPA/Hibernate nên mỗi service chỉ chiếm ~75–95 MiB RAM (`-Xms24m -Xmx72m`), tổng toàn bộ 8 container vẫn dưới **~580 MiB** — chạy nhẹ nhàng trong giới hạn `1280 MB` của WSL2.
> - Từ **Phase 3 → 5**, khi có đủ 6 Java Microservices, khuyến nghị chạy trên VPS (như Oracle Cloud ARM 12 GB RAM) hoặc bật Docker Compose profiles khi phát triển cục bộ.
