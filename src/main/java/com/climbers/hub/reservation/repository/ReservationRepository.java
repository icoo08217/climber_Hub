package com.climbers.hub.reservation.repository;

import com.climbers.hub.reservation.domain.Reservation;
import com.climbers.hub.reservation.constant.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    boolean existsByTimeSlot_TimeslotId(Long timeslotId);

    long countByTimeSlot_TimeslotIdAndStatus(Long timeslotId, ReservationStatus status);

    long countByTimeSlot_TimeslotIdAndStatusIn(Long timeslotId, List<ReservationStatus> statuses);

    Optional<Reservation> findByMember_MemberIdAndTimeSlot_TimeslotId(Long memberId, Long timeslotId);

    Optional<Reservation> findByReservationIdAndMember_MemberId(Long reservationId, Long memberId);

    List<Reservation> findAllByMember_MemberIdOrderByReservationDateDescTimeSlot_StartTimeDesc(Long memberId);

    @Query("select reservation from Reservation reservation "
            + "join fetch reservation.member join fetch reservation.timeSlot slot "
            + "where slot.gym.gymId = :gymId "
            + "order by reservation.reservationDate desc, slot.startTime desc")
    List<Reservation> findAllForOwnerGym(@Param("gymId") Long gymId);

    Optional<Reservation> findByReservationIdAndTimeSlot_Gym_GymId(Long reservationId, Long gymId);
}
