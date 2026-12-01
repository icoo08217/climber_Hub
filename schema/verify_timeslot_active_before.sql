SELECT COUNT(*) AS timeslot_count,
       COALESCE(SUM(CRC32(CONCAT_WS('|', timeslot_id, gym_id, day_of_week, start_time, end_time, capacity))), 0) AS timeslot_checksum
FROM timeslot;

SELECT COUNT(*) AS duplicate_schedule_groups
FROM (
  SELECT gym_id, day_of_week, start_time, end_time
  FROM timeslot
  GROUP BY gym_id, day_of_week, start_time, end_time
  HAVING COUNT(*) > 1
) duplicates;
