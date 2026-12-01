package com.climbers.hub.timeslot.dto;

import com.climbers.hub.gym.domain.Gym;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.reservation.domain.Reservation;
import com.climbers.hub.timeslot.domain.TimeSlot;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class OwnerDashboardDto {
    private OwnerDashboardDto() {
    }

    public record TimeSlotRequest(
            @NotNull LocalDate slotDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull @Min(1) @Max(1000) Integer capacity,
            @NotNull Boolean active) {
    }

    public record TimeSlotResponse(Long timeslotId, LocalDate slotDate, LocalTime startTime,
                                   LocalTime endTime, Integer capacity, long reservedCount, boolean active) {
        public static TimeSlotResponse from(TimeSlot slot, long reservedCount) {
            return new TimeSlotResponse(slot.getTimeslotId(), slot.getSlotDate(), slot.getStartTime(),
                    slot.getEndTime(), slot.getCapacity(), reservedCount, slot.isActive());
        }
    }

    public record ReservationResponse(Long reservationId, Long timeslotId, LocalDate reservationDate,
                                      LocalTime startTime, LocalTime endTime, int capacity,
                                      long reservedCount, Long memberId, String memberName,
                                      String memberLoginId, String memberEmail, String memberPhone,
                                      ReservationStatus status, String decisionReason,
                                      LocalDateTime processedAt) {
        public static ReservationResponse from(Reservation reservation, long reservedCount) {
            TimeSlot slot = reservation.getTimeSlot();
            return new ReservationResponse(reservation.getReservationId(), slot.getTimeslotId(),
                    reservation.getReservationDate(), slot.getStartTime(), slot.getEndTime(),
                    slot.getCapacity(), reservedCount, reservation.getMember().getMemberId(),
                    reservation.getMember().getName(), reservation.getMember().getLoginId(),
                    reservation.getMember().getEmail(), reservation.getMember().getPhone(),
                    reservation.getStatus(), reservation.getDecisionReason(), reservation.getProcessedAt());
        }
    }

    public record ReservationStatusRequest(@NotNull ReservationStatus status,
                                           @Size(max = 500) String reason) {
    }

    public record GymResponse(Long gymId, String name, String address, String phone, String openHours,
                              String verificationStatus, boolean active, List<TimeSlotResponse> timeSlots,
                              List<ReservationResponse> reservations) {
        public static GymResponse from(Gym gym, List<TimeSlotResponse> timeSlots,
                                       List<ReservationResponse> reservations) {
            return new GymResponse(gym.getGymId(), gym.getName(), gym.getAddress(), gym.getPhone(),
                    gym.getOpenHours(), gym.getVerificationStatus().name(), gym.isActive(),
                    timeSlots, reservations);
        }
    }

    public record DashboardResponse(List<GymResponse> gyms) {
    }
}
