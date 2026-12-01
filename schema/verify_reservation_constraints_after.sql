SELECT COUNT(*) AS reservation_count FROM reservation;
SELECT index_name, non_unique, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS columns_in_index
FROM information_schema.statistics
WHERE table_schema = DATABASE()
  AND table_name = 'reservation'
  AND index_name IN ('uk_reservation_member_timeslot', 'idx_reservation_member_date_status')
GROUP BY index_name, non_unique
ORDER BY index_name;
