package com.climbers.hub.reservation.service;

import com.climbers.hub.gym.constant.GymVerificationStatus;
import com.climbers.hub.member.domain.Member;
import com.climbers.hub.member.repository.MemberRepository;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.reservation.domain.Reservation;
import com.climbers.hub.reservation.dto.ReservationDto;
import com.climbers.hub.reservation.repository.ReservationRepository;
import com.climbers.hub.timeslot.domain.TimeSlot;
import com.climbers.hub.timeslot.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReservationService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final List<ReservationStatus> OCCUPIED_STATUSES =
            List.of(ReservationStatus.READY, ReservationStatus.APPROVED);

    private final TimeSlotRepository timeSlotRepository;
    private final ReservationRepository reservationRepository;
    private final MemberRepository memberRepository;

    @Transactional(readOnly = true)
    public List<ReservationDto.AvailabilityResponse> getAvailability(Long memberId, Long gymId, LocalDate date) {
        return timeSlotRepository.findAllByGym_GymIdAndSlotDate(gymId, date).stream()
                .filter(TimeSlot::isActive)
                .filter(slot -> slot.getGym().isActive()
                        && slot.getGym().getVerificationStatus() == GymVerificationStatus.VERIFIED)
                .filter(this::isFuture)
                .sorted(Comparator.comparing(TimeSlot::getStartTime))
                .map(slot -> {
                    long reserved = reservationRepository.countByTimeSlot_TimeslotIdAndStatusIn(
                            slot.getTimeslotId(), OCCUPIED_STATUSES);
                    boolean mine = reservationRepository
                            .findByMember_MemberIdAndTimeSlot_TimeslotId(memberId, slot.getTimeslotId())
                            .filter(reservation -> OCCUPIED_STATUSES.contains(reservation.getStatus()))
                            .isPresent();
                    return ReservationDto.AvailabilityResponse.from(slot, reserved, mine);
                })
                .toList();
    }

    @Transactional
    public ReservationDto.ReservationResponse create(Long memberId, Long timeslotId) {
        TimeSlot slot = timeSlotRepository.findByIdForUpdate(timeslotId)
                .orElseThrow(() -> notFound("예약 시간대를 찾을 수 없습니다."));
        validateBookable(slot);

        Reservation existing = reservationRepository
                .findByMember_MemberIdAndTimeSlot_TimeslotId(memberId, timeslotId)
                .orElse(null);
        if (existing != null && existing.getStatus() != ReservationStatus.CANCEL) {
            throw conflict("이미 예약한 시간대입니다.");
        }

        long reserved = reservationRepository.countByTimeSlot_TimeslotIdAndStatusIn(
                timeslotId, OCCUPIED_STATUSES);
        if (reserved >= slot.getCapacity()) {
            throw conflict("예약 정원이 마감되었습니다.");
        }

        if (existing != null) {
            existing.reactivate();
            return ReservationDto.ReservationResponse.from(existing);
        }

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> notFound("회원 정보를 찾을 수 없습니다."));
        Reservation reservation = Reservation.builder()
                .member(member)
                .timeSlot(slot)
                .reservationDate(slot.getSlotDate())
                .status(ReservationStatus.READY)
                .build();
        return ReservationDto.ReservationResponse.from(reservationRepository.saveAndFlush(reservation));
    }

    @Transactional(readOnly = true)
    public List<ReservationDto.ReservationResponse> getMine(Long memberId) {
        return reservationRepository
                .findAllByMember_MemberIdOrderByReservationDateDescTimeSlot_StartTimeDesc(memberId).stream()
                .map(ReservationDto.ReservationResponse::from)
                .toList();
    }

    @Transactional
    public ReservationDto.ReservationResponse cancel(Long memberId, Long reservationId) {
        Reservation reservation = reservationRepository
                .findByReservationIdAndMember_MemberId(reservationId, memberId)
                .orElseThrow(() -> notFound("예약 내역을 찾을 수 없습니다."));
        if (!OCCUPIED_STATUSES.contains(reservation.getStatus())) {
            throw conflict("이미 취소되었거나 완료된 예약입니다.");
        }
        if (!isFuture(reservation.getTimeSlot())) {
            throw conflict("이미 시작된 예약은 취소할 수 없습니다.");
        }
        reservation.cancel();
        return ReservationDto.ReservationResponse.from(reservation);
    }

    private void validateBookable(TimeSlot slot) {
        if (!slot.isActive()) {
            throw conflict("현재 접수를 중지한 시간대입니다.");
        }
        if (!slot.getGym().isActive()
                || slot.getGym().getVerificationStatus() != GymVerificationStatus.VERIFIED) {
            throw conflict("현재 예약할 수 없는 암장입니다.");
        }
        if (!isFuture(slot)) {
            throw conflict("이미 시작되었거나 지난 시간대입니다.");
        }
    }

    private boolean isFuture(TimeSlot slot) {
        return LocalDateTime.of(slot.getSlotDate(), slot.getStartTime())
                .isAfter(LocalDateTime.now(SEOUL));
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
