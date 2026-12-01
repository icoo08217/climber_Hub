-- Apply once after taking a backup. Changes recurring weekday schedules to date-specific operation slots.
-- This migration is safe for the current shared DB because timeslot has no rows.
ALTER TABLE timeslot
  DROP INDEX uk_timeslot_gym_day_time,
  DROP INDEX idx_timeslot_gym_day_active,
  ADD COLUMN slot_date DATE NOT NULL COMMENT '예약 운영 날짜' AFTER gym_id,
  DROP COLUMN day_of_week,
  ADD CONSTRAINT uk_timeslot_gym_date_time UNIQUE (gym_id, slot_date, start_time, end_time),
  ADD KEY idx_timeslot_gym_date_active (gym_id, slot_date, active);
