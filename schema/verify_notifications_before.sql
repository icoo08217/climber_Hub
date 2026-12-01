SELECT COUNT(*) AS notifications_table_count
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_name = 'notifications';

SELECT COUNT(*) AS reservation_count FROM reservation;
