<script setup>
import { ref, computed, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Html5Qrcode } from 'html5-qrcode'
import AppIcon from '@/shared/ui/AppIcon.vue'
import BaseButton from '@/shared/ui/BaseButton.vue'
import DemoDataNotice from '@/shared/ui/DemoDataNotice.vue'
import InfoBanner from '@/shared/ui/InfoBanner.vue'
import StateBlock from '@/shared/ui/StateBlock.vue'
import { USE_MOCK } from '@/shared/services/http'
import { fmtD } from '@/shared/utils/format'
import CertStatusBadge from '../components/CertStatusBadge.vue'
import { certificateService, getCertStatusMeta } from '../services/certificateService'

const route = useRoute()
const router = useRouter()

const certNumberInput = ref('')
const result = ref(null)
const loading = ref(false)
const error = ref('')
const notFound = ref(false)
const searchedOnce = ref(false)

// QR Scanner Modal state
const qrOpen = ref(false)
const qrError = ref('')
const qrStarting = ref(false)
let qrScanner = null

const DEMO_QR_SAMPLES = [
  { number: 'CERT-2569-00124', label: 'ใช้งานได้ปกติ' },
  { number: 'CERT-2569-00125', label: 'ใกล้หมดอายุ' },
  { number: 'CERT-2568-00089', label: 'หมดอายุ' },
  { number: 'CERT-2569-00130', label: 'ถูกระงับชั่วคราว' }
]

const resultMeta = computed(() => getCertStatusMeta(result.value?.status))

function extractCertNumber (rawText) {
  const txt = String(rawText || '').trim()
  const match = /\/verify\/([^/?#]+)/i.exec(txt)
  return match ? decodeURIComponent(match[1]) : txt
}

async function runVerify (rawNum) {
  const num = extractCertNumber(rawNum)
  certNumberInput.value = num
  if (!num) {
    error.value = 'กรุณากรอกเลขที่ใบรับรอง'
    result.value = null
    notFound.value = false
    return
  }

  searchedOnce.value = true
  loading.value = true
  error.value = ''
  notFound.value = false
  result.value = null

  try {
    result.value = await certificateService.verifyPublic(num)
  } catch (e) {
    if (e?.status === 404) {
      notFound.value = true
    } else {
      error.value = e?.message || 'ไม่สามารถตรวจสอบใบรับรองได้'
    }
  } finally {
    loading.value = false
  }
}

function submitSearch () {
  const num = certNumberInput.value.trim()
  if (!num) {
    error.value = 'กรุณากรอกเลขที่ใบรับรอง'
    return
  }
  router.replace({ name: 'cert.verify.number', params: { certNumber: num } })
  runVerify(num)
}

async function openQrModal () {
  qrOpen.value = true
  qrError.value = ''
  qrStarting.value = true
  await nextTick()
  try {
    qrScanner = new Html5Qrcode('qr-reader-box')
    await qrScanner.start(
      { facingMode: 'environment' },
      { fps: 10, qrbox: { width: 220, height: 220 } },
      async decodedText => {
        await closeQrModal()
        const num = extractCertNumber(decodedText)
        router.replace({ name: 'cert.verify.number', params: { certNumber: num } })
        runVerify(num)
      },
      () => {}
    )
  } catch {
    qrError.value = 'ไม่สามารถเปิดกล้องได้ กรุณาอนุญาตการใช้กล้อง (HTTPS/localhost) หรือเลือก/กรอกเลขที่ใบรับรองแทน'
  } finally {
    qrStarting.value = false
  }
}

async function closeQrModal () {
  const scanner = qrScanner
  qrScanner = null
  qrStarting.value = false
  qrOpen.value = false
  if (scanner) {
    try {
      if (scanner.isScanning) {
        await scanner.stop()
      }
      scanner.clear()
    } catch {
      // ignore cleanup errors
    }
  }
}

function pickSample (num) {
  closeQrModal()
  router.replace({ name: 'cert.verify.number', params: { certNumber: num } })
  runVerify(num)
}

watch(
  () => route.params.certNumber,
  val => {
    if (val) runVerify(String(val))
  }
)

onMounted(() => {
  if (route.params.certNumber) {
    runVerify(String(route.params.certNumber))
  }
})

onUnmounted(() => {
  closeQrModal()
})
</script>

<template>
  <div class="pub-shell">
    <header class="pub-nav">
      <div class="pub-brand">
        <span class="pub-logo"><AppIcon name="leaf" :size="22" /></span>
        <div class="pub-title">
          <b>ระบบเกษตรไทย</b>
          <small>ระบบตรวจสอบความถูกต้องใบรับรอง</small>
        </div>
      </div>

      <div class="pub-links">
        <RouterLink to="/plants" class="pub-link">
          <AppIcon name="arrow-left" :size="16" />
          <span>แคตตาล็อกพันธุ์พืช</span>
        </RouterLink>
        <RouterLink to="/login" class="pub-link">
          <AppIcon name="user" :size="16" />
          <span>เข้าสู่ระบบ</span>
        </RouterLink>
      </div>
    </header>

    <main class="pub-main">
      <div class="pub-wrap">
        <DemoDataNotice />

        <section class="card pub-card">
          <div class="stack s8" style="text-align:center;align-items:center">
            <div class="pub-badge-icon"><AppIcon name="shield-check" :size="28" /></div>
            <h1>ตรวจสอบสถานะใบรับรอง</h1>
            <p class="t2">กรอกเลขที่ใบรับรองหรือสแกน QR Code บนใบรับรองเพื่อตรวจสอบสถานะปัจจุบัน (ไม่ต้องเข้าสู่ระบบ)</p>
          </div>

          <form class="pub-form" @submit.prevent="submitSearch">
            <div class="inwrap" style="flex:1 1 260px">
              <AppIcon name="search" :size="18" />
              <input
                v-model="certNumberInput"
                type="search"
                class="input"
                placeholder="กรอกเลขที่ใบรับรอง เช่น CERT-2569-00124"
                aria-label="เลขที่ใบรับรอง"
              />
            </div>
            <BaseButton type="submit" size="lg" icon="search">ตรวจสอบ</BaseButton>
            <BaseButton type="button" variant="outline" size="lg" icon="grid" @click="openQrModal">
              สแกน QR Code
            </BaseButton>
          </form>

          <div v-if="USE_MOCK" class="pills" style="justify-content:center">
            <span>ตัวอย่างทดสอบ:</span>
            <button
              v-for="s in DEMO_QR_SAMPLES"
              :key="s.number"
              type="button"
              @click="pickSample(s.number)"
            >
              {{ s.number }} ({{ s.label }})
            </button>
          </div>
        </section>

        <StateBlock
          v-if="loading"
          kind="loading"
          title="กำลังตรวจสอบข้อมูลใบรับรอง…"
          message="กรุณารอสักครู่"
        />

        <StateBlock
          v-else-if="notFound"
          kind="error"
          title="ไม่พบข้อมูลใบรับรองนี้"
          message="กรุณาตรวจสอบเลขที่ใบรับรองอีกครั้ง หรือสแกน QR Code จากเอกสารต้นฉบับ"
        />

        <StateBlock
          v-else-if="error"
          kind="error"
          title="ไม่สามารถตรวจสอบได้"
          :message="error"
        >
          <BaseButton icon="refresh" @click="submitSearch">ลองใหม่</BaseButton>
        </StateBlock>

        <section v-else-if="result" class="card" aria-label="ผลการตรวจสอบใบรับรอง">
          <InfoBanner
            :tone="resultMeta.tone"
            :icon="resultMeta.icon"
            :title="`สถานะใบรับรอง: ${result.statusLabel || resultMeta.label}`"
            :message="result.status === 'ACTIVE'
              ? 'ใบรับรองฉบับนี้มีผลบังคับใช้ตามกฎหมาย ณ ขณะนี้'
              : (result.status === 'EXPIRING_SOON'
                ? 'ใบรับรองฉบับนี้ยังใช้งานได้ แต่ใกล้ครบกำหนดวันหมดอายุ'
                : 'ใบรับรองฉบับนี้ไม่สามารถใช้อ้างอิงการรับรองได้ในขณะนี้')"
          />

          <div class="row" style="justify-content:space-between;gap:12px">
            <h2 class="num">{{ result.certificateNumber }}</h2>
            <CertStatusBadge :status="result.status" />
          </div>

          <hr class="sep" />

          <dl class="kv">
            <div>
              <dt>เลขที่ใบรับรอง</dt>
              <dd class="num">{{ result.certificateNumber }}</dd>
            </div>
            <div>
              <dt>ชื่อผู้ได้รับรอง</dt>
              <dd>{{ result.farmerName }}</dd>
            </div>
            <div>
              <dt>พันธุ์พืชที่รับรอง</dt>
              <dd>{{ result.varietyName }}</dd>
            </div>
            <div>
              <dt>วันที่ออกใบรับรอง</dt>
              <dd class="num">{{ fmtD(result.issueDate) }}</dd>
            </div>
            <div>
              <dt>วันเริ่มรับรอง</dt>
              <dd class="num">{{ fmtD(result.validFrom) }}</dd>
            </div>
            <div>
              <dt>วันหมดอายุ</dt>
              <dd class="num">{{ fmtD(result.expiryDate) }}</dd>
            </div>
          </dl>
        </section>

        <StateBlock
          v-else-if="!searchedOnce"
          title="พร้อมตรวจสอบความถูกต้อง"
          message="ระบุเลขที่ใบรับรองด้านบนหรือกดปุ่ม สแกน QR Code เพื่อตรวจสอบสถานะล่าสุด"
        />
      </div>
    </main>

    <div v-if="qrOpen" class="modal-root" @click.self="closeQrModal" @keydown.esc="closeQrModal">
      <div class="modal" role="dialog" aria-modal="true" aria-labelledby="qr-modal-title">
        <div class="mh">
          <div class="mi"><AppIcon name="grid" /></div>
          <h2 id="qr-modal-title">สแกน QR Code ใบรับรอง</h2>
          <button type="button" class="icon-btn" aria-label="ปิดหน้าต่าง" @click="closeQrModal">
            <AppIcon name="x" />
          </button>
        </div>

        <p v-if="qrStarting" class="cap t2">กำลังเปิดกล้อง…</p>
        <div id="qr-reader-box" class="qr-box" />

        <InfoBanner v-if="qrError" tone="warn" icon="alert-circle" title="ไม่สามารถใช้กล้องได้" :message="qrError" />

        <div v-if="USE_MOCK" class="stack s8">
          <span class="cap strong">เลือกสแกน QR ตัวอย่าง (โหมดสาธิต):</span>
          <div class="row" style="gap:8px">
            <BaseButton
              v-for="s in DEMO_QR_SAMPLES"
              :key="s.number"
              variant="outline"
              size="sm"
              @click="pickSample(s.number)"
            >
              {{ s.number }} ({{ s.label }})
            </BaseButton>
          </div>
        </div>

        <div class="mf">
          <BaseButton variant="outline" @click="closeQrModal">ปิดหน้าต่าง</BaseButton>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pub-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg-2);
}

.pub-nav {
  background: var(--sb-bg);
  color: #ffffff;
  min-height: 64px;
  padding: 12px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.pub-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.pub-logo {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: var(--olive);
  color: var(--sb-active-text);
  display: grid;
  place-items: center;
}

.pub-title {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.pub-title b {
  font-size: 16px;
}

.pub-title small {
  font-size: 12px;
  color: var(--sb-muted);
}

.pub-links {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.pub-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #ffffff;
  text-decoration: none;
  font-size: 14px;
  padding: 8px 12px;
  border-radius: var(--r-md);
  border: 1px solid var(--sb-line);
}

.pub-link:hover {
  background: var(--sb-hover);
}

.pub-main {
  flex: 1;
  padding: 28px 16px 48px;
  display: flex;
  justify-content: center;
}

.pub-wrap {
  width: min(760px, 100%);
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.pub-card {
  padding: 28px 24px;
}

.pub-badge-icon {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: var(--cream);
  color: var(--sb-bg);
  display: grid;
  place-items: center;
}

.pub-form {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.qr-box {
  width: 100%;
  min-height: 200px;
  border-radius: var(--r-md);
  border: 1px dashed var(--border-s);
  background: var(--bg-2);
  display: grid;
  place-items: center;
  overflow: hidden;
}

@media (max-width: 600px) {
  .pub-nav {
    padding: 12px 16px;
  }
  .pub-card {
    padding: 20px 16px;
  }
  .pub-form .btn {
    flex: 1 1 100%;
  }
}
</style>
