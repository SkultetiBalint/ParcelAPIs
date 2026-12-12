// ParcelAPI terheléses mérés (k6). Futtatás:
//   k6 run -e BASE_URL=http://localhost:8080 scripts/load-test.js
// A CI-ban: .github/workflows/perf-ci.yml (kézzel indítható). Az összesítő a k6-summary.* fájlokba kerül.
// A demó profil fiókját használja (felülírható: -e USERNAME=... -e PASSWORD=...).
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE = `${__ENV.BASE_URL || 'http://localhost:8080'}/gateway-api/v1`;

export const options = {
  stages: [
    { duration: '30s', target: 50 },
    { duration: '2m', target: 50 },
    { duration: '30s', target: 0 },
  ],
  summaryTrendStats: ['avg', 'min', 'med', 'p(90)', 'p(95)', 'p(99)', 'max'],
  thresholds: {
    // A célérték (Q4 minőségi jellemző): a csomaglista p95-e 300 ms alatt.
    'http_req_duration{name:parcels}': ['p(95)<300'],
    // Tájékoztató küszöbök: ezek miatt az összesítő végpontonként is kiírja az időket,
    // így látszik, melyik kérés a szűk keresztmetszet.
    'http_req_duration{name:parcel}': ['p(95)<1000'],
    'http_req_duration{name:trackings}': ['p(95)<1000'],
    'http_req_duration{name:apms}': ['p(95)<1000'],
    http_req_failed: ['rate<0.01'],
  },
};

export function setup() {
  const res = http.post(
    `${BASE}/auth/login`,
    JSON.stringify({ username: __ENV.USERNAME || 'operator', password: __ENV.PASSWORD || 'Operator123!' }),
    { headers: { 'Content-Type': 'application/json' } },
  );
  check(res, { 'bejelentkezés 200': (r) => r.status === 200 });
  return { token: res.json('token') };
}

export default function (data) {
  const params = { headers: { Authorization: `Bearer ${data.token}` } };

  const parcels = http.get(`${BASE}/parcels`, { ...params, tags: { name: 'parcels' } });
  check(parcels, { 'csomaglista 200': (r) => r.status === 200 });

  const list = parcels.json();
  if (Array.isArray(list) && list.length > 0) {
    const id = list[Math.floor(Math.random() * list.length)].id;
    http.get(`${BASE}/parcels/${id}`, { ...params, tags: { name: 'parcel' } });
    http.get(`${BASE}/parcels/${id}/trackings`, { ...params, tags: { name: 'trackings' } });
  }
  http.get(`${BASE}/apms`, { ...params, tags: { name: 'apms' } });
  sleep(1);
}

const ENDPOINTS = ['parcels', 'parcel', 'trackings', 'apms'];

function ms(v) {
  return typeof v === 'number' ? `${v.toFixed(1)} ms` : '–';
}

// Rövid, géppel is olvasható összesítő: Markdown (a CI-futás összefoglalójába), egy pár soros
// szöveg (a CI annotációiba) és a teljes JSON (artifact).
export function handleSummary(data) {
  const m = data.metrics;
  const reqs = m.http_reqs ? m.http_reqs.values : { count: 0, rate: 0 };
  const failedRate = m.http_req_failed ? m.http_req_failed.values.rate : 0;
  const total = m.http_req_duration ? m.http_req_duration.values : {};
  const thresholdsOk = Object.keys(m).every((k) => {
    const t = m[k].thresholds;
    return !t || Object.keys(t).every((name) => t[name].ok);
  });
  const perEndpoint = ENDPOINTS.map((name) => {
    const sub = m[`http_req_duration{name:${name}}`];
    const v = sub ? sub.values : {};
    return { name, med: v.med, p95: v['p(95)'], p99: v['p(99)'], max: v.max };
  });
  const head = [
    `Kérések: ${reqs.count} (${reqs.rate.toFixed(1)} kérés/s), hibaarány: ${(failedRate * 100).toFixed(2)}%`,
    `Összes kérés: medián ${ms(total.med)}, p95 ${ms(total['p(95)'])}, max ${ms(total.max)}`,
    `Küszöbök: ${thresholdsOk ? 'teljesültek' : 'NEM teljesültek'}`,
  ];
  const md = [
    '### k6 terheléses mérés (50 virtuális felhasználó, 3 perc)',
    '',
    ...head.map((l) => `- ${l}`),
    '',
    '| Végpont | medián | p95 | p99 | max |',
    '|---|---|---|---|---|',
    ...perEndpoint.map((e) => `| ${e.name} | ${ms(e.med)} | ${ms(e.p95)} | ${ms(e.p99)} | ${ms(e.max)} |`),
    '',
  ].join('\n');
  const txt = [
    ...head,
    ...perEndpoint.map((e) => `${e.name}: medián ${ms(e.med)}, p95 ${ms(e.p95)}, p99 ${ms(e.p99)}, max ${ms(e.max)}`),
  ].join('\n');
  return {
    stdout: `${md}\n`,
    'k6-summary.md': md,
    'k6-summary.txt': `${txt}\n`,
    'k6-summary.json': JSON.stringify(data, null, 2),
  };
}
