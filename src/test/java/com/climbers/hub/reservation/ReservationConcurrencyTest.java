package com.climbers.hub.reservation;

import com.climbers.hub.gym.constant.GymVerificationStatus;
import com.climbers.hub.gym.domain.Gym;
import com.climbers.hub.gym.repository.GymRepository;
import com.climbers.hub.member.domain.Member;
import com.climbers.hub.member.repository.MemberRepository;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.reservation.repository.ReservationRepository;
import com.climbers.hub.reservation.service.ReservationService;
import com.climbers.hub.timeslot.domain.TimeSlot;
import com.climbers.hub.timeslot.repository.TimeSlotRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrencyTest {
    @Autowired ReservationService reservationService;
    @Autowired ReservationRepository reservationRepository;
    @Autowired TimeSlotRepository timeSlotRepository;
    @Autowired GymRepository gymRepository;
    @Autowired MemberRepository memberRepository;

    @AfterEach
    void cleanUp() {
        reservationRepository.deleteAll();
        timeSlotRepository.deleteAll();
        gymRepository.deleteAll();
        memberRepository.deleteAll();
    }

    @Test
    void onlyOneConcurrentReservationCanTakeTheLastSeat() throws Exception {
        Member first = memberRepository.save(Member.builder()
                .loginId("concurrent_first").name("첫 회원").email("concurrent-first@example.com")
                .password("not-used").build());
        Member second = memberRepository.save(Member.builder()
                .loginId("concurrent_second").name("둘째 회원").email("concurrent-second@example.com")
                .password("not-used").build());
        Gym gym = gymRepository.save(Gym.builder()
                .name("동시 예약 암장").address("서울시 테스트구 4")
                .verificationStatus(GymVerificationStatus.VERIFIED).active(true).build());
        TimeSlot slot = timeSlotRepository.save(TimeSlot.builder()
                .gym(gym).slotDate(LocalDate.of(2099, 12, 3))
                .startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(19, 0))
                .capacity(1).active(true).build());

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> results = List.of(
                    executor.submit(() -> tryReserve(first.getMemberId(), slot.getTimeslotId(), ready, start)),
                    executor.submit(() -> tryReserve(second.getMemberId(), slot.getTimeslotId(), ready, start))
            );
            ready.await();
            start.countDown();

            long successes = 0;
            for (Future<Boolean> result : results) {
                if (result.get()) {
                    successes++;
                }
            }
            assertThat(successes).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
        assertThat(reservationRepository.countByTimeSlot_TimeslotIdAndStatus(
                slot.getTimeslotId(), ReservationStatus.READY)).isEqualTo(1);
    }

    private boolean tryReserve(Long memberId, Long timeslotId, CountDownLatch ready,
                               CountDownLatch start) throws InterruptedException {
        ready.countDown();
        start.await();
        try {
            reservationService.create(memberId, timeslotId);
            return true;
        } catch (RuntimeException expected) {
            return false;
        }
    }
}
