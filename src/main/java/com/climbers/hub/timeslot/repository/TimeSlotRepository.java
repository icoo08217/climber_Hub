package com.climbers.hub.timeslot.repository;

import com.climbers.hub.timeslot.domain.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {
    List<TimeSlot> findAllByGym_GymIdOrderBySlotDateAscStartTimeAsc(Long gymId);

    List<TimeSlot> findAllByGym_GymIdAndSlotDate(Long gymId, LocalDate slotDate);

    Optional<TimeSlot> findByTimeslotIdAndGym_GymId(Long timeslotId, Long gymId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select slot from TimeSlot slot join fetch slot.gym where slot.timeslotId = :timeslotId")
    Optional<TimeSlot> findByIdForUpdate(@Param("timeslotId") Long timeslotId);
}
