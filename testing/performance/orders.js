import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 10 },   // ramp-up
    { duration: '60s', target: 30 },   // sustained load
    { duration: '30s', target: 0 },    // ramp-down
  ],
  thresholds: {
    http_req_failed:   ['rate<0.05'],
    http_req_duration: ['p(95)<1000'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  // Unique idempotency key per iteration → measures CREATE throughput.
  const key = `k6-${__VU}-${__ITER}`;
  const payload = JSON.stringify({
    customerId: `customer-${__VU}`,
    sku: 'SKU-001',
    quantity: 1,
    amount: 19.99,
  });

  const res = http.post(`${BASE_URL}/api/orders`, payload, {
    headers: {
      'Content-Type': 'application/json',
      'Idempotency-Key': key,
    },
  });

  check(res, {
    'created or replayed': (r) => r.status === 201 || r.status === 200,
  });

  // Read path — exercises gateway → inventory route + Redis cache hit.
  const inv = http.get(`${BASE_URL}/api/inventory/SKU-001`);
  check(inv, { 'inventory reachable': (r) => r.status === 200 || r.status === 404 });

  sleep(1);
}
