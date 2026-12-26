/* เปิด backend สำหรับ E2E ใน Docker: ล้างเฉพาะฐานข้อมูลทดสอบ plant_rights_e2e แล้วให้ backend ใส่ข้อมูลตั้งต้นใหม่
   ไม่แตะ plant_rights_v2 ที่ใช้พัฒนา ค่าเชื่อมต่อเป็นค่าเริ่มต้นของ backend ในเครื่องพัฒนา (application.properties)
   E2E_BACKEND=mvn = รันจากโค้ดในโฟลเดอร์ backend แทน image (ใช้แรมมากกว่า) */
import { spawn, spawnSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const [api, web] = process.argv.slice(2);
const DB = 'plant_rights_e2e';
const MONGO = process.env.E2E_MONGO_CONTAINER || 'plant-rights-mongodb';
const IMAGE = process.env.E2E_BACKEND_IMAGE || 't14-backend:e2e-all';
const NAME = 't14-e2e-backend';
const backend = fileURLToPath(new URL('../../../../backend/', import.meta.url));
const properties = readFileSync(`${backend}src/main/resources/application.properties`, 'utf8');
const uri = properties.match(/MONGODB_URI:(mongodb:[^}]+)\}/)[1].replace(/\/[^/?]+(\?|$)/, `/${DB}$1`);
if (!uri.includes(`/${DB}`)) throw new Error('ต้องใช้ฐานข้อมูลทดสอบเท่านั้น');

const docker = (...args) => spawnSync('docker', args, { encoding: 'utf8' });
const drop = docker('exec', MONGO, 'mongosh', uri, '--quiet', '--eval', 'db.dropDatabase().ok');
if (drop.status !== 0) {
  console.error(`เปิดฐานข้อมูลไม่ได้: เปิด Docker Desktop และ container "${MONGO}" ก่อน\n${drop.stderr}`);
  process.exit(1);
}

const env = { MONGODB_URI: uri, FRONTEND_ORIGIN: `http://localhost:${web}`, AUTH_TEST_ACCOUNTS_ENABLED: 'true' };
let app;
if (process.env.E2E_BACKEND === 'mvn') {
  app = spawn('mvn -o -q spring-boot:run', { cwd: backend, shell: true, stdio: 'inherit', env: { ...process.env, ...env, PORT: api, UPLOAD_DIR: `${backend}target/e2e-uploads` } });
} else {
  docker('rm', '-f', NAME); // ค้างจากรอบก่อนที่ถูกปิดกลางคัน
  const network = Object.keys(JSON.parse(docker('inspect', MONGO, '--format', '{{json .NetworkSettings.Networks}}').stdout))[0];
  env.MONGODB_URI = uri.replace('localhost:27017', `${MONGO}:27017`);
  app = spawn('docker', ['run', '--rm', '--name', NAME, '--network', network, '-p', `127.0.0.1:${api}:8080`,
    ...Object.entries(env).flatMap(([k, v]) => ['-e', `${k}=${v}`]), IMAGE], { stdio: 'inherit' });
}
app.on('exit', code => process.exit(code ?? 0));
