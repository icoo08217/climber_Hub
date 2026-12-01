SELECT COUNT(*) AS reservation_count FROM reservation;
SELECT member_id, timeslot_id, COUNT(*) AS duplicate_count
FROM reservation
GROUP BY member_id, timeslot_id
HAVING COUNT(*) > 1;
