# Bảo Các Ngọc Quý — Maison de Jade (Full Microservices Platform)

Nền tảng thương mại điện tử ngọc phỉ thúy & đá quý cao cấp chạy hoàn toàn trên kiến trúc **6 Microservices Java 17 (Spring Boot 3.2.5)**, **React 18 + TailwindCSS**, **MySQL 8.0 (Database-per-Service)**, **Redis 7**, **Apache Kafka 3.8.1 (KRaft)** và **Nginx API Gateway**.

## Kiến Trúc 6 Microservices Độc Lập

| Microservice | Cổng | Database / Lưu trữ | Trách nhiệm chính |
| :--- | :---: | :--- | :--- |
| **`services/auth-service`** | `8081` | `ngoc_auth_db` | Tài khoản (`ADMIN`/`SALER`/`BUYER`), cấp JWT HS256, cấu hình STK Saler, thu hồi JWT tức thì qua Redis, tổng hợp sức khỏe hạ tầng |
| **`services/catalog-service`** | `8082` | `ngoc_catalog_db` | Sản phẩm, danh mục, phân loại dáng vòng (`Bản Hẹ`, `Bản Đũa`, `Bản Quý Phi`, `Bản Tròn`, `Chột Vòng`), Redis Cache, khóa/hoàn kho `PESSIMISTIC_WRITE` |
| **`services/payment-service`** | `8083` | `ngoc_payment_db` | Sổ cái `bank_transactions`, tạo VietQR động, xác thực Webhook SePay/Casso 3 lớp + chống trùng Redis `SETNX` |
| **`services/media-service`** | `8084` | `ms_uploads_data` | Upload & stream ảnh/video soi ngọc, xác thực JWT Stateless + Redis Revocation |
| **`services/notification-service`** | `8085` | *(Stateless)* | Lắng nghe Apache Kafka (`ngoc.orders.created`, `ngoc.payments.verified`, `ngoc.shipping.updated`), gửi Telegram Bot & feed sự kiện |
| **`services/order-service`** | `8086` | `ngoc_order_db` | Mua hàng không cần đăng nhập, tách đơn đa Saler, **Saga tự hoàn kho** khi lỗi, lịch tự hủy 15 phút, Kafka Producer |

Xem sơ đồ kiến trúc chi tiết tại [`MICROSERVICES_ROADMAP.md`](./MICROSERVICES_ROADMAP.md).

## Khởi Chạy Nhanh Bằng Docker

1. Tạo file môi trường từ bản mẫu:
   ```powershell
   Copy-Item .\sandbox\.env.sandbox.example .\sandbox\.env.sandbox
   ```
2. Khởi chạy trọn bộ 6 Microservices + MySQL + Redis + Kafka + Nginx API Gateway + Cloudflare Tunnel:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\sandbox\scripts\sandbox-up.ps1
   ```
3. Truy cập:
   - Cục bộ HTTP/HTTPS: `http://localhost:8088` / `https://localhost:8443`
   - GitHub Pages (Frontend cố định): https://trquochung02.github.io/ngoc-store/

## Tài Khoản Demo Mặc Định
- **Admin:** `admin` / `123456`
- **Saler 1 (Ngọc Quý Bảo Các — MBBank):** `saler1` / `123456`
- **Saler 2 (Thế Giới Cẩm Thạch Hoàng Gia — VCB):** `saler2` / `123456`
- **Buyer:** `buyer1` / `123456` *(hoặc đặt mua vãng lai không cần đăng nhập)*
