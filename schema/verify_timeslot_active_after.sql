SELECT COUNT(*) AS timeslot_count,
       COALESCE(SUM(CRC32(CONCAT_WS('|', timeslot_id, gym_id, day_of_week, start_time, end_time, capacity))), 0) AS timeslot_checksum,
       SUM(active = b'1') AS active_timeslot_count
FROM timeslot;

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'timeslot' AND COLUMN_NAME = 'active';

SELECT INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS columns_in_order, NON_UNIQUE
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'timeslot'
  AND INDEX_NAME IN ('uk_timeslot_gym_day_time', 'idx_timeslot_gym_day_active')
GROUP BY INDEX_NAME, NON_UNIQUE
ORDER BY INDEX_NAME;
