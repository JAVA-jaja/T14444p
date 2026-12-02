<<<<<<< HEAD
# T14444
=======
# แพลตฟอร์มสารสนเทศสิทธิพันธุ์พืช

หน้าเข้าสู่ระบบตามภาพอ้างอิง แยก frontend และ backend สำหรับพัฒนาต่อ

## โครงสร้าง

- `frontend/` — Vue 3 + Vite, responsive login page
- `backend/` — Java 17 + Spring Boot REST API
- `backend/.../config` — CORS และ application configuration
- `backend/.../controller` — HTTP endpoints และ error handling
- `backend/.../dto` — request/response models
- `backend/.../service` — authentication logic

## เริ่มระบบ

Frontend: `cd frontend`, `npm install`, `npm run dev`

Backend: ตั้งค่า `AUTH_USERNAME` และ `AUTH_PASSWORD` จากนั้น `cd backend` แล้วรัน `mvn spring-boot:run`

MongoDB: ในโฟลเดอร์ `backend` คัดลอก `.env.example` เป็น `.env` แล้วเปลี่ยนรหัสผ่าน จากนั้นรัน `docker compose up -d` ฐานข้อมูลจะเก็บข้อมูลไว้ใน Docker volume ชื่อ `mongodb_data` และ Spring Boot เชื่อมต่อผ่าน `MONGODB_URI` (ค่าเริ่มต้นสำหรับ local development ตั้งไว้ใน `application.properties`)

Frontend เปิดที่ `http://localhost:5173`; API เปิดที่ `http://localhost:8080/api/auth/login`.

> ค่าบัญชี MongoDB เริ่มต้นมีไว้เพื่อพัฒนาในเครื่องเท่านั้น ห้ามใช้ค่าเหล่านี้ในระบบจริง ควรกำหนด `MONGO_ROOT_USERNAME`, `MONGO_ROOT_PASSWORD` และ `MONGODB_URI` ให้ตรงกันผ่าน environment ที่ปลอดภัย
>
> จุดเชื่อมต่อยืนยันตัวตนใน backend เป็นโครงเริ่มต้นและออก token ชั่วคราวเมื่อกำหนดบัญชีผ่าน environment variables แล้ว ควรเปลี่ยนเป็น identity store และ signed session token ก่อนนำขึ้นใช้งานจริง
>>>>>>> jaja
