export const CERT_SUBSYSTEM = 8

const m = permission => ({ subsystem: CERT_SUBSYSTEM, permission })

export const routes = [
  {
    path: '/certificates',
    name: 'cert.home',
    component: () => import('./views/CertLandingView.vue'),
    meta: m('cert.access')
  },
  {
    path: '/verify',
    name: 'cert.verify',
    component: () => import('./views/PublicVerifyView.vue'),
    meta: { subsystem: CERT_SUBSYSTEM, public: true, layout: 'blank' }
  },
  {
    path: '/verify/:certNumber',
    name: 'cert.verify.number',
    component: () => import('./views/PublicVerifyView.vue'),
    meta: { subsystem: CERT_SUBSYSTEM, public: true, layout: 'blank' }
  },
  {
    path: '/my-certificates',
    name: 'cert.my',
    component: () => import('./views/MyCertificatesView.vue'),
    meta: m('cert.my.view')
  },
  {
    path: '/my-certificates/:id/renew',
    name: 'cert.renew',
    component: () => import('./views/RenewalFormView.vue'),
    meta: m('cert.my.view')
  },
  {
    path: '/admin/certificates',
    name: 'cert.admin',
    component: () => import('./views/CertificateAdminView.vue'),
    meta: m('cert.manage')
  }
]
