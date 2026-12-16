#!/usr/bin/env bash
# Usage: ./run.sh order | notification   (build first: mvn -q -DskipTests package)
set -euo pipefail
cd "$(dirname "$0")"
case "${1:-}" in
  order)        exec java -jar order-service/target/order-service-0.0.1-SNAPSHOT.jar ;;
  notification) exec java -jar notification-service/target/notification-service-0.0.1-SNAPSHOT.jar ;;
  *) echo "usage: $0 order|notification" >&2; exit 1 ;;
esac
