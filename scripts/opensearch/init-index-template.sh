#!/bin/bash
OPENSEARCH_URL="${OPENSEARCH_URL:-http://localhost:9200}"

echo "Waiting for OpenSearch..."
until curl -sf "$OPENSEARCH_URL/_cluster/health" > /dev/null 2>&1; do sleep 2; done
echo "OpenSearch is ready."

curl -X PUT "$OPENSEARCH_URL/_index_template/logsmith-logs" \
  -H 'Content-Type: application/json' -d '{
  "index_patterns": ["logs-*"],
  "priority": 200,
  "template": {
    "settings": {
      "number_of_shards": 1,
      "number_of_replicas": 0,
      "index.mapping.total_fields.limit": 500
    },
    "mappings": {
      "dynamic": true,
      "properties": {
        "@timestamp":             { "type": "date" },
        "tenant_id":              { "type": "keyword" },
        "service_id":             { "type": "keyword" },
        "level":                  { "type": "keyword" },
        "message":                { "type": "text" },
        "raw":                    { "type": "text", "index": false },
        "ingested_at":            { "type": "date" },
        "parser_profile_version": { "type": "integer" }
      },
      "dynamic_templates": [
        { "strings": { "match_mapping_type": "string", "mapping": { "type": "keyword" } } },
        { "longs":   { "match_mapping_type": "long",   "mapping": { "type": "long" } } },
        { "doubles": { "match_mapping_type": "double",  "mapping": { "type": "double" } } }
      ]
    }
  }
}'
echo ""
echo "Index template 'logsmith-logs' created."

curl -X PUT "$OPENSEARCH_URL/_index_template/logsmith-restore-logs" \
  -H 'Content-Type: application/json' -d '{
  "index_patterns": ["logs-restore-v1-*"],
  "priority": 250,
  "template": {
    "settings": {
      "number_of_shards": 1,
      "number_of_replicas": 0,
      "index.mapping.total_fields.limit": 500
    },
    "mappings": {
      "dynamic": true,
      "properties": {
        "@timestamp":             { "type": "date" },
        "tenant_id":              { "type": "keyword" },
        "service_id":             { "type": "keyword" },
        "level":                  { "type": "keyword" },
        "message":                { "type": "text" },
        "raw":                    { "type": "text", "index": false },
        "ingested_at":            { "type": "date" },
        "parser_profile_version": { "type": "integer" }
      },
      "dynamic_templates": [
        { "strings": { "match_mapping_type": "string", "mapping": { "type": "keyword" } } },
        { "longs":   { "match_mapping_type": "long",   "mapping": { "type": "long" } } },
        { "doubles": { "match_mapping_type": "double",  "mapping": { "type": "double" } } }
      ]
    }
  }
}'
echo ""
echo "Index template 'logsmith-restore-logs' created."
