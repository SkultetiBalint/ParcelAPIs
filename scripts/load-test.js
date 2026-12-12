// ParcelAPI terheléses mérés (k6). Futtatás:
//   k6 run -e BASE_URL=http://localhost:8080 scripts/load-test.js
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
  thresholds: {
    'http_req_duration{name:parcels}': ['p(95)<300'],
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
