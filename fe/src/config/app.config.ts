export const APP_CONFIG = {
  appName: 'Quản lý và xếp phòng ký túc xá',
  appShortName: 'QL & Xếp phòng KTX',
  version: 'v1.1.0',
  footerText: 'Hệ thống Quản lý và xếp phòng ký túc xá sinh viên',
  footerLinks: [
    { label: 'API Docs', href: '/swagger-ui.html' },
  ],
  apiBaseUrl: (import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080').replace(/\/+$/, ''),
  docsBaseUrl: (() => {
    const raw = (import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080').replace(/\/+$/, '');
    if (!raw || raw === '/api') return '';
    return raw.endsWith('/api') ? raw.slice(0, -4) : raw;
  })(),
  defaultSeedNumber: 20260901,
  defaultSolverTimeLimitSeconds: 30,
  weightSumTolerance: 1e-4,
} as const;
