# Load Testing

K6 script for estimating max transactions/sec the bank API can sustain.

## Run

```bash
# Default: localhost:8080, 50 accounts in pool
k6 run loadtest/script.js

# Custom host and account pool size
k6 run -e BASE_URL=http://localhost:8080 -e ACCOUNTS=100 loadtest/script.js
```

## What it does

**Setup phase:** creates a pool of accounts (default 50) and seeds each with
1,000,000 EUR so debits don't fail mid-test.

**Test phase:** `ramping-arrival-rate` executor — ramps request rate up
through 5 stages over 2.5 minutes:

| Stage | Target rate | Duration |
|-------|-------------|----------|
| 1     | 100 req/s   | 30s      |
| 2     | 200 req/s   | 30s      |
| 3     | 400 req/s   | 30s      |
| 4     | 800 req/s   | 30s      |
| 5     | 1500 req/s  | 30s      |

Each iteration is a single `POST /accounts/{id}/transactions` (IN or OUT,
50/50) against a random account from the pool. This isolates the metric
to transaction throughput.

## Reading results

Look at the summary for:

- `http_reqs` and its rate — total throughput in req/s
- `tx_latency` p95/p99 — when these spike, you've hit capacity
- `http_req_failed` rate — when this climbs above ~1%, app is saturated
- `dropped_iterations` — k6 couldn't issue requests at target rate
  (means VUs maxed out, increase `maxVUs` or app is the bottleneck)

The estimated max TPS is the highest stage where p95 stays under 500ms
and error rate stays below 1%.

## Thresholds

- `http_req_failed` < 1%
- `tx_latency` p95 < 500ms, p99 < 1000ms

When these break, k6 marks the run as failed — that's the signal you've
exceeded capacity.
