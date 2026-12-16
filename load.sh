#!/usr/bin/env bash
# Generates a bit of everything so the dashboards have something to show. Ctrl-C to stop.
HOST=${HOST:-localhost}
while true; do
  cid=$(uuidgen)
  curl -s -o /dev/null -X POST $HOST:8081/api/orders -H 'Content-Type: application/json' -H "X-Correlation-Id: $cid" \
    -d "{\"customer\":\"user-$((RANDOM%20))\",\"item\":\"item-$((RANDOM%5))\",\"amount\":$((RANDOM%200)).5}"
  curl -s -o /dev/null $HOST:8081/api/orders
  curl -s -o /dev/null $HOST:8082/api/notifications
  [ $((RANDOM%5)) -eq 0 ] && curl -s -o /dev/null -X POST "$HOST:8081/api/events/burst?count=$((RANDOM%30+5))"
  [ $((RANDOM%6)) -eq 0 ] && curl -s -o /dev/null "$HOST:8081/api/chaos/slow?ms=$((RANDOM%1500))"
  [ $((RANDOM%8)) -eq 0 ] && curl -s -o /dev/null $HOST:8081/api/chaos/error
  curl -s -o /dev/null $HOST:8082/api/notifications/999999
  # gRPC order -> notification (unary, server-stream, and some failures)
  curl -s -o /dev/null $HOST:8081/api/grpc/orders/$((RANDOM%50+1))/notifications
  curl -s -o /dev/null "$HOST:8081/api/grpc/notifications/recent?limit=$((RANDOM%20+1))"
  [ $((RANDOM%6)) -eq 0 ] && curl -s -o /dev/null $HOST:8081/api/grpc/orders/0/notifications
  [ $((RANDOM%10)) -eq 0 ] && curl -s -o /dev/null $HOST:8081/api/grpc/orders/-1/notifications
  # GraphQL notification -> order, plus direct queries (one deliberately invalid)
  curl -s -o /dev/null $HOST:8082/api/graphql/notifications/$((RANDOM%50+1))/order
  curl -s -o /dev/null "$HOST:8082/api/graphql/orders?status=NOTIFIED"
  [ $((RANDOM%8)) -eq 0 ] && curl -s -o /dev/null $HOST:8081/graphql -H 'Content-Type: application/json' -d '{"query":"{ nope }"}'
  sleep 0.5
done
