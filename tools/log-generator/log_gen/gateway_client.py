"""Batched POST client for backfill mode."""
import time

import requests


class GatewayClient:
    def __init__(self, gateway_url, ingestion_key, batch_size=1000, timeout=30):
        self.url = gateway_url.rstrip("/") + "/ingest"
        self.headers = {
            "Content-Type": "application/json",
            "X-INGESTION-KEY": ingestion_key,
        }
        self.batch_size = batch_size
        self.timeout = timeout
        self.session = requests.Session()
        self._buffer = []
        self.total_posted = 0

    def add(self, log_line):
        self._buffer.append({"log": log_line})
        if len(self._buffer) >= self.batch_size:
            self.flush()

    def flush(self):
        if not self._buffer:
            return
        body = self._buffer
        self._buffer = []
        self._post_with_retry(body)
        self.total_posted += len(body)

    def _post_with_retry(self, body):
        delays = [1, 4, 16]
        last_err = None
        for attempt, delay in enumerate([0] + delays):
            if delay:
                time.sleep(delay)
            try:
                resp = self.session.post(self.url, json=body, headers=self.headers, timeout=self.timeout)
            except requests.RequestException as e:
                last_err = e
                continue
            if 200 <= resp.status_code < 300:
                return
            if 400 <= resp.status_code < 500:
                raise RuntimeError(f"fatal gateway response {resp.status_code}: {resp.text[:300]}")
            last_err = RuntimeError(f"gateway 5xx: {resp.status_code} {resp.text[:300]}")
        raise RuntimeError(f"gateway POST failed after retries: {last_err}")

    def close(self):
        self.flush()
        self.session.close()
