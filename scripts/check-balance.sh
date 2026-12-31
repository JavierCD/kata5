#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:8080}"
COUNT="${2:-6}"

check_route() {
  local route="$1"
  echo "=== Testing ${BASE_URL}${route} (${COUNT} requests) ==="
  for i in $(seq 1 "$COUNT"); do
    response=$(curl -sS -D - "${BASE_URL}${route}")
    status=$(echo "$response" | head -n 1 | tr -d '\r')
    node=$(echo "$response" | grep -i '^X-Node:' | awk '{print $2}' | tr -d '\r')
    version=$(echo "$response" | grep -i '^X-Version:' | awk '{print $2}' | tr -d '\r')
    body=$(echo "$response" | tail -n 1)
    echo "  #$i -> $status | X-Node=$node | X-Version=$version | body=$body"
  done
}

check_route "/api/v1/books"
echo ""
check_route "/api/v2/books"