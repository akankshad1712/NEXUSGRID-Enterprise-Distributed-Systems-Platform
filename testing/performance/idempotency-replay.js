import http from 'k6/http';
import { check, sleep } from 'k6';

// Replay storm: same idempotency key from many VUs simultaneously.
// Success criterion: exactly ONE 201; all others 200 (replayed) —
// never a duplicate order. Verify with /api/orders/stats afterwards.
export const options = {
  scenarios: {
    replay_storm: {
      executor: 'per-vu-iterations',
      vus: 50,
      iterations: 5,
      maxDuration: '2m',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const SHARED_KEY = __ENV.SHARED_KEY || `replay-${Date.now()}`;

export default function () {
  const payload = JSON.stringify({
    customerId: 'customer-replay',
    sku: 'SKU-002',
    quantity: 1,
    amount: 15.55,
  });

  const res = http.post(`${BASE_URL}/api/orders`, payload, {
    headers: {
      'Content-Type': 'application/json',
      'Idempotency-Key': SHARED_KEY,
    },
  });

  check(res, {
    'created-or-replayed (no duplicate)': (r) => r.status === 200 || r.status === 201,
    'no server error': (r) => r.status < 500,
  });

  sleep(0.1);
}
