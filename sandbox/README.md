# Bảo Các Ngọc Quý — Isolated Docker + Nginx + Public HTTPS Sandbox

Môi trường **Sandbox cô lập hoàn toàn** với **Nginx Gateway** + **Cloudflare Tunnel HTTPS công khai**, cho phép truy cập từ mọi điện thoại 4G/máy tính ngoài Internet hoặc dùng trong mạng LAN.

## Kiến trúc Sandbox

```
Điện thoại 4G / Máy khác (Internet)       Máy trong LAN / Local
              │                                    │
              ▼ (HTTPS SSL thật)                   ▼ (:8088 HTTP / :8443 HTTPS)
     ngoc-sandbox-tunnel (cloudflared) ──► ngoc-sandbox-nginx (Rate-Limit + TLS)
                                                   │
                              Mạng cô lập: ngoc_sandbox_net
                               ├── ngoc-sandbox-frontend (React SPA)
                               ├── ngoc-sandbox-backend  (Java 17 Spring Boot)
                               └── ngoc-sandbox-mysql    (MySQL 8.0)
```

## Lệnh sử dụng nhanh

1. **Khởi chạy Sandbox (tự động cấp tên miền HTTPS công khai):**
   ```powershell
   powershell -ExecutionPolicy Bypass -File F:\Ngic\sandbox\scripts\sandbox-up.ps1
   ```
2. **Xem lại đường link HTTPS công khai hiện tại (truy cập từ 4G/máy khác):**
   ```powershell
   powershell -ExecutionPolicy Bypass -File F:\Ngic\sandbox\scripts\get-public-url.ps1
   ```
3. **Chạy test tự động Webhook SePay/Casso qua Nginx HTTPS:**
   ```powershell
   powershell -ExecutionPolicy Bypass -File F:\Ngic\sandbox\scripts\test-webhook.ps1
   ```
4. **Mở cổng Firewall nếu muốn vào bằng IP LAN (`http://192.168.1.3:8088`)** *(chạy PowerShell bằng Run as Administrator)*:
   ```powershell
   New-NetFirewallRule -DisplayName "Ngoc Sandbox Nginx" -Direction Inbound -Protocol TCP -LocalPort 8088,8443 -Action Allow
   ```
5. **Dừng / Reset sạch dữ liệu Sandbox:**
   ```powershell
   powershell -ExecutionPolicy Bypass -File F:\Ngic\sandbox\scripts\sandbox-down.ps1
   # Hoặc xóa sạch DB + ảnh/video sandbox:
   powershell -ExecutionPolicy Bypass -File F:\Ngic\sandbox\scripts\sandbox-down.ps1 -ResetData
   ```

---

## Gắn Tên Miền Cố Định Miễn Phí (không đổi link khi restart Docker)

Link `*.trycloudflare.com` chạy tức thì không cần tài khoản nhưng sẽ đổi ngẫu nhiên mỗi khi tạo lại container `ngoc-sandbox-tunnel`. Để có **1 tên miền cố định vĩnh viễn miễn phí** (ví dụ `baocacngoc.dpdns.org` hoặc `baocacngoc.eu.org`):

1. Đăng ký 1 tên miền phụ miễn phí hỗ trợ đổi Nameserver (trỏ được sang Cloudflare DNS):
   - **DigitalPlat FreeDomain (`*.dpdns.org`)** — duyệt nhanh qua GitHub, hỗ trợ trỏ thẳng Nameserver về Cloudflare.
   - **EU.org (`*.eu.org`)** — tên miền miễn phí lâu đời (từ 1996), hỗ trợ trỏ Nameserver về Cloudflare (nhưng xét duyệt chậm hơn).
2. Thêm tên miền đó vào **Cloudflare Free Plan** → vào **Zero Trust → Networks → Tunnels → Create a tunnel**.
3. Tạo Public Hostname trỏ tên miền về `http://nginx:80` và copy **Tunnel Token**.
4. Trong [docker-compose.sandbox.yml](docker-compose.sandbox.yml), đổi dòng `command` của service `tunnel` thành:
   ```yaml
   command: tunnel --no-autoupdate run --token ${SANDBOX_TUNNEL_TOKEN}
   ```
   rồi điền `SANDBOX_TUNNEL_TOKEN=<token>` vào `.env.sandbox` và chạy lại `sandbox-up.ps1`.
