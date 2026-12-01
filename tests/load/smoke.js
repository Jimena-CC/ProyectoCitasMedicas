import http from 'k6/http';
import { check, sleep } from 'k6';
export const options = { vus: Number(__ENV.VUS || 5), duration: __ENV.DURATION || '30s', thresholds: { http_req_failed: ['rate<0.01'], http_req_duration: ['p(95)<3000'], checks: ['rate>0.99'] } };
const base = __ENV.BASE_URL || 'http://gateway';
export default function () {
  const responses = http.batch([['GET', `${base}/api/v1/locations`], ['GET', `${base}/api/v1/specialties`]]);
  for (const response of responses) check(response, {'HTTP 200': r => r.status === 200});
  sleep(1);
}
