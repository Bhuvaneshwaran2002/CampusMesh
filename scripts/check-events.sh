#!/usr/bin/env bash
set -euo pipefail
[[ "$CAMPUS_QA" == isolated ]]
# Notification-created events are acknowledged exclusively by the Kafka listener.
for attempt in {1..40}; do
  result=$(docker compose exec -T postgres psql -U campusmesh -d campusmesh -Atc "
    select count(*)>0 and bool_and(o.sent_at is not null and p.event_id is not null)
    from booking_outbox o left join processed_events p using(event_id)
    where o.payload::jsonb->>'eventType'='NOTIFICATION_CREATED'")
  if [[ "$result" == t ]]; then
    echo "PASS notification events published and consumed"
    exit 0
  fi
  sleep 3
done
echo "Kafka delivery not confirmed" >&2
exit 1
