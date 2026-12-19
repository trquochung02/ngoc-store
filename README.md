# BẢO CÁC NGỌC QUÝ - HỆ THỐNG THƯƠNG MẠI ĐIỆN TỬ BÁN NGỌC & ĐÁ QUÝ

Website thương mại điện tử chuyên kinh doanh ngọc quý thiên nhiên (Ngọc Phỉ Thúy Jadeite, Ngọc Bích Hòa Điền, Ruby, Sapphire...), tích hợp 3 phân quyền (**Admin**, **Saler**, **Guest/Buyer**), thanh toán tự động qua **VietQR** và cơ chế đối soát tiền về tài khoản người bán bằng API ngân hàng.

---

## 🌟 Công Nghệ Sử Dụng

- **Backend:** Java 17, Spring Boot 3.2.5, Spring Security 6 (JWT + BCrypt), Spring Data JPA, Hibernate, Maven.
- **Cơ Sở Dữ Liệu:** MySQL 8.0 (Database: `ngoc_store`).
- **Frontend:** React 18, Vite, Tailwind CSS (Luxury Jade & Gold Theme), Lucide Icons, Axios, Canvas Confetti.
- **Thanh Toán:** Chuẩn VietQR Napas247 động liên kết tài khoản ngân hàng của Saler, hỗ trợ Webhook tự động (SePay/Casso/Bank API) và Polling thời gian thực.

---

## 👑 3 Nhóm Phân Quyền Chính

### 1. Khách Mua Hàng (Guest & Buyer)
- **Không bắt buộc đăng nhập:** Khách vãng lai tự do xem danh mục, tìm kiếm, xem giấy kiểm định, ảnh độ phân giải cao và đặt mua.
- **Popup Mua Nhanh Thông Minh:** Khi bấm *Mua Ngay*, nếu chưa đăng nhập sẽ hiện popup:
  - Lựa chọn 1: Đăng ký tài khoản mới (tích điểm hội viên).
  - Lựa chọn 2: Đăng nhập tài khoản có sẵn.
  - Lựa chọn 3: **Mua nhanh không cần tài khoản**, chỉ cần nhập:
    - **Họ và tên người nhận**
    - **Số điện thoại nhận hàng**
    - **Địa chỉ giao hàng**
- **Thanh toán VietQR động:** Hiển thị mã QR ngân hàng của chính Saler bán món hàng đó kèm đúng số tiền và cú pháp chuyển khoản `NGOCxxxxxx`.
- **Tự động kiểm tra tiền về:** Hệ thống tự động polling kiểm tra mỗi 3 giây. Ngay khi tiền vào tài khoản người bán, màn hình tự động chuyển sang trạng thái **"Giao dịch thành công"** kèm pháo hoa và hóa đơn chi tiết.
- **Tra cứu đơn hàng:** Khách chỉ cần nhập số điện thoại hoặc mã đơn để kiểm tra tiến độ giao hàng bất cứ lúc nào.

### 2. Người Bán Hàng (Saler)
- **Đăng bán sản phẩm ngọc:** Nhập thông tin chuyên sâu (Chủng loại ngọc, xuất xứ, màu sắc, ni tay/kích thước, trọng lượng, số giấy kiểm định VGC/PNJ/SJC).
- **Upload và quản lý ảnh:** Tải trực tiếp nhiều ảnh từ máy tính (lưu trữ tại thư mục `/uploads/` của backend) hoặc nhập link ảnh, xem preview ảnh lập tức.
- **Cấu hình ngân hàng nhận tiền:** Chọn ngân hàng (MBBank, Vietcombank, Techcombank, ACB, VPBank...), nhập STK, Tên chủ TK -> Tự động sinh mã VietQR chuẩn cho cửa hàng của mình.
- **Quản lý đơn hàng:** Xem danh sách khách đặt mua (cả Guest và Buyer), theo dõi trạng thái thanh toán và cập nhật trạng thái vận chuyển (Xác nhận, Đang giao, Đã giao).
- **Thống kê doanh thu:** Thống kê doanh thu thực tế đã nhận tiền, số đơn hoàn tất, số đơn chờ.

### 3. Quản Trị Viên (Admin)
- **Dashboard toàn diện:** Tổng doanh thu toàn sàn (GMV), tổng số đơn hàng, tổng người dùng, tổng số Saler.
- **Quản lý người dùng & Saler:** Xem chi tiết tài khoản, thông tin ngân hàng của Saler, kích hoạt hoặc khóa tài khoản vi phạm.
- **Giám sát giao dịch ngân hàng:** Nhật ký chi tiết các giao dịch đối soát tiền về (Webhook / API ngân hàng).

---

## 🔑 Tài Khoản Mẫu Đã Tạo Sẵn

| Vai trò | Tên đăng nhập | Mật khẩu | Thông tin chi tiết |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin` | `123456` | Quản trị viên toàn hệ thống |
| **Saler 1** | `saler1` | `123456` | Shop **Ngọc Quý Bảo Các** (MBBank: `0988776655`, Chủ TK: `TRAN QUY BAO`) |
| **Saler 2** | `saler2` | `123456` | Shop **Thế Giới Cẩm Thạch Hoàng Gia** (Vietcombank: `001100456789`, Chủ TK: `LE HOANG GIA`) |
| **Buyer** | `buyer1` | `123456` | Hội viên Nguyễn Minh Thư |

*(Trên trang Đăng nhập có sẵn 3 nút bấm 1-click để đăng nhập nhanh từng vai trò).*

---

## 🚀 Hướng Dẫn Khởi Chạy Dự Án

### 1. Khởi chạy Backend (Java 17 Spring Boot)
```powershell
cd f:\Ngic\backend
$env:JAVA_HOME = "C:\Users\admin\.jdks\corretto-17.0.18"
java -jar target\ngoc-store-backend-1.0.0.jar
```
Backend sẽ khởi chạy tại: `http://localhost:8080`

### 2. Khởi chạy Frontend (React + Vite)
```powershell
cd f:\Ngic\frontend
npm run dev
```
Frontend sẽ khởi chạy tại: `http://localhost:5173`

---

## 💳 Cơ Chế Xác Thực Thanh Toán Tiền Về Tự Động

1. Khi khách đặt hàng, hệ thống cấp mã đơn dạng `NGOCxxxxxx`.
2. Khách mở ứng dụng ngân hàng quét mã VietQR hiển thị trên màn hình.
3. Khi tiền vào tài khoản người bán:
   - Trong môi trường thực tế: Webhook ngân hàng (SePay / Casso / MBBank) gửi payload về `POST /api/payment/webhook`.
   - Trong quá trình phát triển & test: Trên popup thanh toán có nút **"⚡ Giả Lập Tiền Đã Vào (Test Demo)"**, gọi trực tiếp API `POST /api/payment/simulate` để kiểm tra toàn bộ luồng tự động ghi nhận giao dịch thành công mà không cần chuyển tiền thật.
