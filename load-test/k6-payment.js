import http from 'k6/http';
import { check, sleep } from 'k6';

// Load test for POST /api/payments.
// Run: k6 run load-test/k6-payment.js
//      BASE_URL=http://localhost:8080 k6 run load-test/k6-payment.js
export const options = {
  stages: [
    { duration: '30s', target: 10 },
    { duration: '1m', target: 50 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  // Unique paymentId per iteration so idempotency does not mask throughput
  // by returning DUPLICATE for repeated ids.
  const payload = JSON.stringify({
    paymentId: 'pay-' + __VU + '-' + __ITER + '-' + Date.now(),
    accountId: 'acct-' + (__VU % 100),
    amount: 25.5,
    currency: 'USD',
    occurredAt: new Date().toISOString(),
  });

  const res = http.post(BASE_URL + '/api/payments', payload, {
    headers: { 'Content-Type': 'application/json' },
  });

  check(res, {
    'status is 201 PROCESSED': (r) => r.status === 201,
  });

  sleep(1);
}
