# Build stage
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
# ปิดข้อมูลสาธิต และเรียก API ผ่านโดเมนเดียวกัน (/api)
ENV VITE_USE_MOCK=false \
    VITE_DEMO_LOGIN=false \
    VITE_API_BASE_URL=/api \
    VITE_GOOGLE_OAUTH_LOGIN_URL=/oauth2/authorization/google
RUN npm run build

# Run stage: nginx เสิร์ฟไฟล์ที่ build แล้ว
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html