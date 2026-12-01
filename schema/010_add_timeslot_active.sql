-- Apply once after taking a backup. Adds reservation intake state and schedule integrity indexes.
ALTER TABLE timeslot
  ADD COLUMN active BIT(1) NOT NULL DEFAULT b'1' COMMENT '예약 접수 활성 여부' AFTER capacity,
  ADD CONSTRAINT uk_timeslot_gym_day_time UNIQUE (gym_id, day_of_week, start_time, end_time),
  ADD KEY idx_timeslot_gym_day_active (gym_id, day_of_week, active);
