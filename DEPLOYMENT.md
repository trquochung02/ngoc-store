# Hướng Dẫn Triển Khai Production & Kết Nối Ngân Hàng Thật (SePay / Casso)

## 1. Triển khai bằng Docker Compose (Khuyên dùng)

1. Sao chép file mẫu cấu hình:
   ```bash
   cp .env.example .env
   ```
2. Chỉnh sửa `.env` với mật khẩu MySQL mạnh, `JWT_SECRET` ngẫu nhiên 64 ký tự và `WEBHOOK_API_KEY` bảo mật. Đảm bảo `ALLOW_PAYMENT_SIMULATE=false`.
3. Khởi chạy toàn bộ hệ thống (MySQL + Spring Boot Java 17 + React/Nginx):
   ```bash
   docker compose up -d --build
   ```
4. Gắn HTTPS (bắt buộc cho Webhook ngân hàng): đặt Cloudflare Proxy / Caddy / Certbot Nginx phía trước cổng 80 để bật SSL (`https://domain-cua-ban.vn`).

---

## 2. Kết nối biến động số dư ngân hàng thật (SePay / Casso)

1. Đăng ký tài khoản **SePay** (https://sepay.vn) hoặc **Casso** (https://casso.vn) và liên kết tài khoản ngân hàng của Saler (MBBank, Vietcombank, ACB, TPBank...).
2. Cấu hình **Webhook URL**:
   - URL: `https://domain-cua-ban.vn/api/payment/webhook`
   - Method: `POST`
   - **SePay:** Chọn xác thực *API Key*, nhập đúng giá trị `WEBHOOK_API_KEY` trong `.env` (SePay gửi header `Authorization: Apikey <WEBHOOK_API_KEY>`).
   - **Casso:** Nhập `WEBHOOK_API_KEY` vào ô *Secure Token* (Casso gửi header `secure-token: <WEBHOOK_API_KEY>`).
3. Quy trình đối soát tự động 3 lớp khi tiền vào tài khoản:
   - **Lớp 1:** Xác thực API Key header (sai key trả về `401 Unauthorized`).
   - **Lớp 2:** Kiểm tra `referenceNumber` chống trùng lặp + đối chiếu `accountNumber` trùng khớp chính xác STK của Saler sở hữu đơn hàng (nếu sai STK ghi log `ACCOUNT_MISMATCH` và từ chối).
   - **Lớp 3:** Trích mã `NGOCxxxxxx`, cộng dồn `paidAmount`:
     - Nếu thiếu tiền → chuyển đơn sang `PARTIAL`, tự sinh lại QR cho phần còn thiếu và ghi log đối soát.
     - Nếu đủ hoặc dư → chuyển đơn sang `PAID`, tự động chuyển giao hàng sang `CONFIRMED` và gửi thông báo Telegram (nếu có cấu hình).

---

## 3. Bật thông báo Telegram tức thì (Tùy chọn)

1. Nhắn `@BotFather` trên Telegram để tạo bot lấy `TELEGRAM_BOT_TOKEN`.
2. Lấy `TELEGRAM_CHAT_ID` của nhóm quản trị / Saler và điền vào `.env`.
3. Hệ thống tự động gửi tin nhắn mỗi khi có: Đơn mới, Tiền về đủ, Khách chuyển thiếu, và Cập nhật mã vận đơn.
