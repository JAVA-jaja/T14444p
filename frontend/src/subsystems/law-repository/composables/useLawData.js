import { onMounted } from 'vue'
import { ensureLoaded } from '@/subsystems/law-repository/store/repository'
import { sessionState } from '@/shared/auth/session'

/** Loads the shared law data once per sign-in. */
export const useLawData = () => onMounted(() => ensureLoaded(`${sessionState.auth.token}|${sessionState.role}`))
