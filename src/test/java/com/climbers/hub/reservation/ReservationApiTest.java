package com.climbers.hub.reservation;

import com.climbers.hub.auth.MemberPrincipal;
import com.climbers.hub.gym.constant.GymVerificationStatus;
import com.climbers.hub.gym.domain.Gym;
import com.climbers.hub.gym.repository.GymRepository;
import com.climbers.hub.member.domain.Member;
import com.climbers.hub.member.repository.MemberRepository;
import com.climbers.hub.timeslot.domain.TimeSlot;
import com.climbers.hub.timeslot.repository.TimeSlotRepository;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.reservation.domain.Reservation;
import com.climbers.hub.reservation.repository.ReservationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReservationApiTest {
    @Autowired MockMvc mvc;
    @Autowired MemberRepository memberRepository;
    @Autowired GymRepository gymRepository;
    @Autowired TimeSlotRepository timeSlotRepository;
    @Autowired ReservationRepository reservationRepository;
    @Autowired ObjectMapper objectMapper;

    private Member member;
    private Member other;
    private Gym gym;
    private TimeSlot slot;

    @BeforeEach
    void setUp() {
        member = memberRepository.save(Member.builder()
                .loginId("reservation_member").name("예약 회원").email("reservation@example.com")
                .password("not-used").build());
        other = memberRepository.save(Member.builder()
                .loginId("reservation_other").name("다른 회원").email("reservation-other@example.com")
                .password("not-used").build());
        gym = gymRepository.save(Gym.builder()
                .name("예약 암장").address("서울시 테스트구 3")
                .verificationStatus(GymVerificationStatus.VERIFIED).active(true).build());
        slot = timeSlotRepository.save(TimeSlot.builder()
                .gym(gym).slotDate(LocalDate.of(2099, 12, 1))
                .startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(19, 0))
                .capacity(1).active(true).build());
    }

    @Test
    void memberBooksListsCancelsAndRebooks() throws Exception {
        mvc.perform(get("/api/gyms/{gymId}/availability", gym.getGymId())
                        .param("date", "2099-12-01").with(user(MemberPrincipal.local(member))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].timeslotId").value(slot.getTimeslotId()))
                .andExpect(jsonPath("$[0].remainingCapacity").value(1))
                .andExpect(jsonPath("$[0].alreadyReserved").value(false));

        long reservationId = create(member, slot, 201);

        mvc.perform(post("/api/reservations").with(user(MemberPrincipal.local(member))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeslotId\":" + slot.getTimeslotId() + "}"))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/reservations/me").with(user(MemberPrincipal.local(member))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservationId").value(reservationId))
                .andExpect(jsonPath("$[0].gymName").value("예약 암장"))
                .andExpect(jsonPath("$[0].status").value("READY"));

        mvc.perform(patch("/api/reservations/{reservationId}/cancel", reservationId)
                        .with(user(MemberPrincipal.local(other))).with(csrf()))
                .andExpect(status().isNotFound());

        mvc.perform(patch("/api/reservations/{reservationId}/cancel", reservationId)
                        .with(user(MemberPrincipal.local(member))).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCEL"));

        long reactivatedId = create(member, slot, 201);
        org.assertj.core.api.Assertions.assertThat(reactivatedId).isEqualTo(reservationId);
    }

    @Test
    void capacityAndInactiveSlotAreRejected() throws Exception {
        create(member, slot, 201);

        mvc.perform(post("/api/reservations").with(user(MemberPrincipal.local(other))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeslotId\":" + slot.getTimeslotId() + "}"))
                .andExpect(status().isConflict());

        TimeSlot inactive = timeSlotRepository.save(TimeSlot.builder()
                .gym(gym).slotDate(LocalDate.of(2099, 12, 2))
                .startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(19, 0))
                .capacity(5).active(false).build());
        mvc.perform(post("/api/reservations").with(user(MemberPrincipal.local(other))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeslotId\":" + inactive.getTimeslotId() + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void approvedReservationKeepsSeatAndMemberCanCancelIt() throws Exception {
        long reservationId = create(member, slot, 201);
        Reservation reservation = reservationRepository.findById(reservationId).orElseThrow();
        reservation.process(ReservationStatus.APPROVED, "승인 완료");
        reservationRepository.flush();

        mvc.perform(get("/api/gyms/{gymId}/availability", gym.getGymId())
                        .param("date", "2099-12-01").with(user(MemberPrincipal.local(member))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reservedCount").value(1))
                .andExpect(jsonPath("$[0].remainingCapacity").value(0))
                .andExpect(jsonPath("$[0].alreadyReserved").value(true));

        mvc.perform(post("/api/reservations").with(user(MemberPrincipal.local(other))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeslotId\":" + slot.getTimeslotId() + "}"))
                .andExpect(status().isConflict());

        mvc.perform(patch("/api/reservations/{reservationId}/cancel", reservationId)
                        .with(user(MemberPrincipal.local(member))).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCEL"));
    }

    private long create(Member bookingMember, TimeSlot bookingSlot, int expectedStatus) throws Exception {
        String response = mvc.perform(post("/api/reservations")
                        .with(user(MemberPrincipal.local(bookingMember))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timeslotId\":" + bookingSlot.getTimeslotId() + "}"))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.status").value("READY"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("reservationId").asLong();
    }
}
