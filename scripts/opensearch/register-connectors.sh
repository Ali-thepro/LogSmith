#!/bin/bash
CONNECT_URL="${CONNECT_URL:-http://localhost:8083}"

echo "Waiting for Kafka Connect..."
until curl -sf "$CONNECT_URL/connectors" > /dev/null 2>&1; do sleep 5; done

echo "Registering coldwriter S3 sink..."
curl -X POST "$CONNECT_URL/connectors" -H 'Content-Type: application/json' \
  -d @src/coldwriter/coldwriter-s3-sink.json

echo ""
echo "Registering OpenSearch sink..."
curl -X POST "$CONNECT_URL/connectors" -H 'Content-Type: application/json' \
  -d @src/coldwriter/normaliser-opensearch-sink.json

echo ""
echo "Done. Verify at $CONNECT_URL/connectors"
