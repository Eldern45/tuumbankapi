import http from 'k6/http';
import { check } from 'k6';
import { Trend, Counter } from 'k6/metrics';
import { uuidv4 } from 'https://jslib.k6.io/k6-utils/1.4.0/index.js';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const ACCOUNT_POOL_SIZE = parseInt(__ENV.ACCOUNTS || '50');

const txLatency = new Trend('tx_latency');
const txErrors = new Counter('tx_errors');

export const options = {
    scenarios: {
        ramp_tps: {
            executor: 'ramping-arrival-rate',
            startRate: 50,
            timeUnit: '1s',
            preAllocatedVUs: 50,
            maxVUs: 500,
            stages: [
                { target: 100, duration: '30s' },
                { target: 200, duration: '30s' },
                { target: 400, duration: '30s' },
                { target: 800, duration: '30s' },
                { target: 1500, duration: '30s' },
            ],
        },
    },
    thresholds: {
        http_req_failed: ['rate<0.01'],
        tx_latency: ['p(95)<500', 'p(99)<1000'],
    },
};

export function setup() {
    const accounts = [];
    for (let i = 0; i < ACCOUNT_POOL_SIZE; i++) {
        const res = http.post(`${BASE_URL}/accounts`, JSON.stringify({
            customerId: uuidv4(),
            country: 'EE',
            currencies: ['EUR'],
        }), { headers: { 'Content-Type': 'application/json' } });
        if (res.status !== 201) {
            throw new Error(`setup failed: ${res.status} ${res.body}`);
        }
        accounts.push(res.json().accountId);
    }

    for (const id of accounts) {
        const seed = http.post(`${BASE_URL}/accounts/${id}/transactions`, JSON.stringify({
            amount: '1000000.00', currency: 'EUR', direction: 'IN', description: 'seed',
        }), { headers: { 'Content-Type': 'application/json' } });
        if (seed.status !== 201) {
            throw new Error(`seed failed: ${seed.status} ${seed.body}`);
        }
    }

    return { accounts };
}

export default function (data) {
    const accountId = data.accounts[Math.floor(Math.random() * data.accounts.length)];
    const direction = Math.random() < 0.5 ? 'IN' : 'OUT';

    const res = http.post(`${BASE_URL}/accounts/${accountId}/transactions`, JSON.stringify({
        amount: '1.00',
        currency: 'EUR',
        direction,
        description: `k6 ${direction}`,
    }), { headers: { 'Content-Type': 'application/json' } });

    txLatency.add(res.timings.duration);
    const ok = check(res, { 'tx 201': (r) => r.status === 201 });
    if (!ok) txErrors.add(1);
}
