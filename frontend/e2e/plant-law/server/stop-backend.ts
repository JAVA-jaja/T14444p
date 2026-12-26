import { spawnSync } from 'node:child_process';

/** ปิด container ของ backend ทดสอบหลังรันครบ */
export default () => { spawnSync('docker', ['rm', '-f', 't14-e2e-backend']); };
