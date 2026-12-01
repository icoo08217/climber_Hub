package com.climbers.hub.reservation.domain;

import com.climbers.hub.domain.BaseEntity;
import com.climbers.hub.member.domain.Member;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.timeslot.domain.TimeSlot;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity @Getter
@Table(name = "reservation",
        uniqueConstraints = @UniqueConstraint(name = "uk_reservation_member_timeslot",
                columnNames = {"member_id", "timeslot_id"}),
        indexes = @Index(name = "idx_reservation_member_date_status",
                columnList = "member_id, reservation_date, status"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation extends BaseEntity {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long reservationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "timeslot_id" , nullable = false)
    private TimeSlot timeSlot;

    @Column(nullable = false)
    private LocalDate reservationDate; // 예약 날짜

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @Column(length = 500)
    private String decisionReason;

    private LocalDateTime processedAt;

    @Builder
    public Reservation(Member member, TimeSlot timeSlot, LocalDate reservationDate, ReservationStatus status) {
        this.member = member;
        this.timeSlot = timeSlot;
        this.reservationDate = reservationDate;
        this.status = status;
    }

    public void cancel() {
        this.status = ReservationStatus.CANCEL;
        this.decisionReason = null;
        this.processedAt = LocalDateTime.now();
    }

    public void reactivate() {
        this.status = ReservationStatus.READY;
        this.reservationDate = timeSlot.getSlotDate();
        this.decisionReason = null;
        this.processedAt = null;
    }

    public void process(ReservationStatus nextStatus, String reason) {
        this.status = nextStatus;
        this.decisionReason = reason;
        this.processedAt = LocalDateTime.now();
    }
}
