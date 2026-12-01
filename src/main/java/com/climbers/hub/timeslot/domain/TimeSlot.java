package com.climbers.hub.timeslot.domain;

import com.climbers.hub.domain.BaseEntity;
import com.climbers.hub.gym.domain.Gym;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity @Getter
@Table(name = "timeslot",
        uniqueConstraints = @UniqueConstraint(name = "uk_timeslot_gym_date_time",
                columnNames = {"gym_id", "slot_date", "start_time", "end_time"}),
        indexes = @Index(name = "idx_timeslot_gym_date_active", columnList = "gym_id, slot_date, active"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TimeSlot extends BaseEntity {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long timeslotId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gym_id" , nullable = false)
    private Gym gym; // 이 시간대가 속한 클라이밍장

    @Column(nullable = false)
    private LocalDate slotDate; // 예약 운영 날짜

    @Column(nullable = false)
    private LocalTime startTime; // 시작 시간

    @Column(nullable = false)
    private LocalTime endTime; // 종료 시간

    @Column(nullable = false)
    private Integer capacity; // 총 예약 가능인원

    @Column(nullable = false)
    private boolean active;

    @Builder
    public TimeSlot(Gym gym, LocalDate slotDate, LocalTime startTime, LocalTime endTime, Integer capacity,
                    Boolean active) {
        this.gym = gym;
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
        this.active = active == null || active;
    }

    public void update(LocalDate slotDate, LocalTime startTime, LocalTime endTime,
                       Integer capacity, boolean active) {
        this.slotDate = slotDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.capacity = capacity;
        this.active = active;
    }
}
