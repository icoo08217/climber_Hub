ALTER TABLE reservation
    ADD CONSTRAINT uk_reservation_member_timeslot UNIQUE (member_id, timeslot_id),
    ADD INDEX idx_reservation_member_date_status (member_id, reservation_date, status);
