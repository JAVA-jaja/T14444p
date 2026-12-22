# ============================================================
# Frontend: Vue 3 + Vite
# ขั้นที่ 1 build เป็นไฟล์ static ด้วย Node -> ขั้นที่ 2 เสิร์ฟด้วย nginx
# ============================================================

# [STAGE 1/2] BUILD
FROM node:24-alpine AS build
WORKDIR /app

# 1.1) ติดตั้ง dependencies ตาม lock file (copy เฉพาะ package*.json ก่อน เพื่อใช้ cache)
COPY package.json package-lock.json ./
RUN npm ci

# 1.2) คัดลอกโค้ดแล้ว build
COPY . .

# ตัวแปรที่ขึ้นต้นด้วย VITE_ ถูก "ฝัง" ลงในไฟล์ JS ตอน build
# เปลี่ยนค่า = ต้อง build image ใหม่ด้วย --build-arg
ARG VITE_API_BASE_URL=""
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
ARG VITE_API_URL=""
ENV VITE_API_URL=$VITE_API_URL
ARG VITE_USE_MOCK=false
ENV VITE_USE_MOCK=$VITE_USE_MOCK
ARG VITE_DEMO_LOGIN=false
ENV VITE_DEMO_LOGIN=$VITE_DEMO_LOGIN

# path ย่อยที่เว็บอยู่ (ถ้าเว็บอยู่ที่ root ของโดเมน ใช้ / ได้เลย)
ARG BASE_PATH=/
RUN npm run build -- --base=$BASE_PATH

# [STAGE 2/2] RUN
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
