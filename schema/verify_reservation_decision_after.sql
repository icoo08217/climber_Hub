SELECT column_name, column_type, is_nullable, column_comment
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'reservation'
  AND column_name IN ('status', 'decision_reason', 'processed_at')
ORDER BY ordinal_position;

SELECT status, COUNT(*) AS reservation_count
FROM reservation
GROUP BY status
ORDER BY status;
