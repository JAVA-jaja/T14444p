/* Role → permission table of the platform (single place every check reads from).
   Roles come from ระบบจัดการผู้ใช้งานและสิทธิ์เข้าถึง; subsystems never add new roles.
   This file holds only platform-level permissions. Each subsystem declares its own, namespaced
   permissions in src/subsystems/<name>/permissions.js and registers them in src/subsystems/index.js,
   so one subsystem's rights never grant anything in another. Routes declare `meta.permission`;
   the sidebar, the route guard and page buttons all call can(). The backend must enforce the same rules. */

/** Platform roles (agreed with the team). */
export const ROLES = ['Admin', 'Verifier', 'Farmer', 'Public']

export const PERMISSIONS = {
  'platform.view': 'หน้าระดับแพลตฟอร์ม (หน้าแรก, Design System, หน้าของระบบที่ยังไม่มีเมนู)'
}

export const ROLE_PERMISSIONS = {
  Admin: ['platform.view'],
  Verifier: ['platform.view'],
  Farmer: ['platform.view'],
  Public: ['platform.view']
}

/**
 * Adds a subsystem's permissions.
 * @param {{ permissions: Record<string,string>, rolePermissions: Record<string,string[]> }} def
 */
export function registerPermissions ({ permissions = {}, rolePermissions = {} }) {
  for (const key of Object.keys(permissions)) {
    if (PERMISSIONS[key]) throw new Error(`Permission "${key}" is already registered`)
    PERMISSIONS[key] = permissions[key]
  }
  for (const [role, list] of Object.entries(rolePermissions)) {
    if (!ROLES.includes(role)) throw new Error(`Unknown role "${role}" — roles come from the user-management subsystem`)
    for (const p of list) {
      if (!PERMISSIONS[p]) throw new Error(`Permission "${p}" for ${role} is not declared`)
      if (!ROLE_PERMISSIONS[role].includes(p)) ROLE_PERMISSIONS[role].push(p)
    }
  }
}

/** Does `role` have `permission`? A missing permission (undefined) means "no restriction". */
export function can (role, permission) {
  if (!permission) return true
  return (ROLE_PERMISSIONS[role] || []).includes(permission)
}
