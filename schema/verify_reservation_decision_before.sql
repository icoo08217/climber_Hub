SELECT status, COUNT(*) AS reservation_count
FROM reservation
GROUP BY status
ORDER BY status;

SELECT COUNT(*) AS decision_column_count
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'reservation'
  AND column_name IN ('decision_reason', 'processed_at');
