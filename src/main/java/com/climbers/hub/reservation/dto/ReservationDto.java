package com.climbers.hub.reservation.dto;

import com.climbers.hub.reservation.domain.Reservation;
import com.climbers.hub.timeslot.domain.TimeSlot;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class ReservationDto {
    private ReservationDto() {
    }

    public record CreateRequest(@NotNull Long timeslotId) {
    }

    public record AvailabilityResponse(Long timeslotId, LocalDate slotDate, LocalTime startTime,
                                       LocalTime endTime, int capacity, long reservedCount,
                                       long remainingCapacity, boolean alreadyReserved) {
        public static AvailabilityResponse from(TimeSlot slot, long reservedCount, boolean alreadyReserved) {
            return new AvailabilityResponse(slot.getTimeslotId(), slot.getSlotDate(), slot.getStartTime(),
                    slot.getEndTime(), slot.getCapacity(), reservedCount,
                    Math.max(0, slot.getCapacity() - reservedCount), alreadyReserved);
        }
    }

    public record ReservationResponse(Long reservationId, Long gymId, String gymName, String gymAddress,
                                      Long timeslotId, LocalDate reservationDate, LocalTime startTime,
                                      LocalTime endTime, String status, String decisionReason,
                                      LocalDateTime processedAt) {
        public static ReservationResponse from(Reservation reservation) {
            TimeSlot slot = reservation.getTimeSlot();
            return new ReservationResponse(reservation.getReservationId(), slot.getGym().getGymId(),
                    slot.getGym().getName(), slot.getGym().getAddress(), slot.getTimeslotId(),
                    reservation.getReservationDate(), slot.getStartTime(), slot.getEndTime(),
                    reservation.getStatus().name(), reservation.getDecisionReason(),
                    reservation.getProcessedAt());
        }
    }
}
