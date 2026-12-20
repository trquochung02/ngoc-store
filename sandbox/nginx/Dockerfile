# ---- Stage 1: Build React SPA ----
FROM node:20-alpine AS frontend-build
WORKDIR /app
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

# ---- Stage 2: Single Unified Lean Nginx Gateway (Serves React SPA + Reverse Proxy + TLS + Anti-DDoS) ----
FROM nginx:1.27-alpine

RUN apk add --no-cache openssl curl tzdata
ENV TZ=Asia/Ho_Chi_Minh

RUN mkdir -p /etc/nginx/certs /var/log/nginx

COPY --from=frontend-build /app/dist /usr/share/nginx/html
COPY sandbox/nginx/nginx.conf /etc/nginx/nginx.conf
COPY sandbox/nginx/conf.d/microservices.conf /etc/nginx/conf.d/default.conf
COPY sandbox/nginx/entrypoint.sh /entrypoint.sh

RUN sed -i 's/\r$//' /entrypoint.sh && chmod +x /entrypoint.sh

EXPOSE 80 443

HEALTHCHECK --interval=15s --timeout=3s --retries=6 --start-period=10s \
  CMD curl -fsS http://127.0.0.1/sandbox-health || exit 1

ENTRYPOINT ["/entrypoint.sh"]
