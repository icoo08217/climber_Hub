package com.climbers.hub.timeslot.service;

import com.climbers.hub.gym.constant.GymStaffRole;
import com.climbers.hub.gym.domain.Gym;
import com.climbers.hub.gym.repository.GymStaffRepository;
import com.climbers.hub.notification.service.NotificationService;
import com.climbers.hub.reservation.repository.ReservationRepository;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.reservation.domain.Reservation;
import com.climbers.hub.timeslot.domain.TimeSlot;
import com.climbers.hub.timeslot.dto.OwnerDashboardDto;
import com.climbers.hub.timeslot.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OwnerDashboardService {
    private static final List<ReservationStatus> OCCUPIED_STATUSES =
            List.of(ReservationStatus.READY, ReservationStatus.APPROVED);
    private final GymStaffRepository gymStaffRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final ReservationRepository reservationRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public OwnerDashboardDto.DashboardResponse getDashboard(Long memberId) {
        List<OwnerDashboardDto.GymResponse> gyms = gymStaffRepository
                .findAllByMember_MemberIdAndGymRoleOrderByGym_NameAsc(memberId, GymStaffRole.OWNER).stream()
                .map(staff -> {
                    Gym gym = staff.getGym();
                    List<OwnerDashboardDto.TimeSlotResponse> slots = timeSlotRepository
                            .findAllByGym_GymIdOrderBySlotDateAscStartTimeAsc(gym.getGymId()).stream()
                            .map(slot -> OwnerDashboardDto.TimeSlotResponse.from(slot, occupiedCount(slot)))
                            .toList();
                    List<OwnerDashboardDto.ReservationResponse> reservations = reservationRepository
                            .findAllForOwnerGym(gym.getGymId()).stream()
                            .map(reservation -> OwnerDashboardDto.ReservationResponse.from(
                                    reservation, occupiedCount(reservation.getTimeSlot())))
                            .toList();
                    return OwnerDashboardDto.GymResponse.from(gym, slots, reservations);
                })
                .toList();
        return new OwnerDashboardDto.DashboardResponse(gyms);
    }

    @Transactional
    public OwnerDashboardDto.TimeSlotResponse create(Long memberId, Long gymId,
                                                     OwnerDashboardDto.TimeSlotRequest request) {
        Gym gym = requireOwnedGym(memberId, gymId);
        validateRequest(gymId, null, request);
        TimeSlot slot = TimeSlot.builder()
                .gym(gym)
                .slotDate(request.slotDate())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .capacity(request.capacity())
                .active(request.active())
                .build();
        return OwnerDashboardDto.TimeSlotResponse.from(timeSlotRepository.save(slot), 0);
    }

    @Transactional
    public OwnerDashboardDto.TimeSlotResponse update(Long memberId, Long gymId, Long timeslotId,
                                                     OwnerDashboardDto.TimeSlotRequest request) {
        requireOwnedGym(memberId, gymId);
        TimeSlot slot = timeSlotRepository.findByTimeslotIdAndGym_GymId(timeslotId, gymId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "예약 시간대를 찾을 수 없습니다."));
        validateRequest(gymId, timeslotId, request);
        slot.update(request.slotDate(), request.startTime(), request.endTime(),
                request.capacity(), request.active());
        return OwnerDashboardDto.TimeSlotResponse.from(slot, occupiedCount(slot));
    }

    @Transactional
    public OwnerDashboardDto.ReservationResponse processReservation(
            Long memberId, Long gymId, Long reservationId,
            OwnerDashboardDto.ReservationStatusRequest request) {
        requireOwnedGym(memberId, gymId);
        Reservation reservation = reservationRepository
                .findByReservationIdAndTimeSlot_Gym_GymId(reservationId, gymId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "담당 암장의 예약을 찾을 수 없습니다."));
        validateTransition(reservation.getStatus(), request.status());
        String reason = normalizeReason(request.reason());
        if (request.status() == ReservationStatus.REJECTED && reason == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "거절 사유를 입력해주세요.");
        }
        reservation.process(request.status(), reason);
        notificationService.notifyReservationProcessed(reservation);
        return OwnerDashboardDto.ReservationResponse.from(
                reservation, occupiedCount(reservation.getTimeSlot()));
    }

    @Transactional
    public void delete(Long memberId, Long gymId, Long timeslotId) {
        requireOwnedGym(memberId, gymId);
        TimeSlot slot = timeSlotRepository.findByTimeslotIdAndGym_GymId(timeslotId, gymId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "예약 시간대를 찾을 수 없습니다."));
        if (reservationRepository.existsByTimeSlot_TimeslotId(timeslotId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "예약 내역이 있는 시간대는 삭제할 수 없습니다. 접수를 중지해주세요.");
        }
        timeSlotRepository.delete(slot);
    }

    private Gym requireOwnedGym(Long memberId, Long gymId) {
        return gymStaffRepository.findByMember_MemberIdAndGym_GymIdAndGymRole(
                        memberId, gymId, GymStaffRole.OWNER)
                .map(staff -> staff.getGym())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "담당 암장만 관리할 수 있습니다."));
    }

    private void validateRequest(Long gymId, Long excludedTimeslotId,
                                 OwnerDashboardDto.TimeSlotRequest request) {
        if (!request.startTime().isBefore(request.endTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "종료 시간은 시작 시간보다 늦어야 합니다.");
        }
        boolean overlaps = timeSlotRepository.findAllByGym_GymIdAndSlotDate(gymId, request.slotDate()).stream()
                .filter(slot -> !slot.getTimeslotId().equals(excludedTimeslotId))
                .anyMatch(slot -> overlaps(request.startTime(), request.endTime(),
                        slot.getStartTime(), slot.getEndTime()));
        if (overlaps) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "같은 날짜에 겹치는 예약 시간대가 있습니다.");
        }
    }

    private boolean overlaps(LocalTime start, LocalTime end, LocalTime existingStart, LocalTime existingEnd) {
        return start.isBefore(existingEnd) && end.isAfter(existingStart);
    }

    private long occupiedCount(TimeSlot slot) {
        return reservationRepository.countByTimeSlot_TimeslotIdAndStatusIn(
                slot.getTimeslotId(), OCCUPIED_STATUSES);
    }

    private void validateTransition(ReservationStatus current, ReservationStatus next) {
        boolean allowed = current == ReservationStatus.READY
                && List.of(ReservationStatus.APPROVED, ReservationStatus.REJECTED,
                ReservationStatus.CANCEL).contains(next);
        allowed = allowed || current == ReservationStatus.APPROVED && next == ReservationStatus.CANCEL;
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "현재 상태에서는 요청한 처리를 할 수 없습니다.");
        }
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        return reason.trim();
    }
}
