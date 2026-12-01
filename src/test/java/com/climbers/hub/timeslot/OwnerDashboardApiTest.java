package com.climbers.hub.timeslot;

import com.climbers.hub.auth.MemberPrincipal;
import com.climbers.hub.gym.domain.Gym;
import com.climbers.hub.gym.domain.GymStaff;
import com.climbers.hub.gym.repository.GymRepository;
import com.climbers.hub.gym.repository.GymStaffRepository;
import com.climbers.hub.member.domain.Member;
import com.climbers.hub.member.repository.MemberRepository;
import com.climbers.hub.reservation.constant.ReservationStatus;
import com.climbers.hub.reservation.domain.Reservation;
import com.climbers.hub.reservation.repository.ReservationRepository;
import com.climbers.hub.timeslot.domain.TimeSlot;
import com.climbers.hub.timeslot.repository.TimeSlotRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class OwnerDashboardApiTest {
    @Autowired MockMvc mvc;
    @Autowired MemberRepository memberRepository;
    @Autowired GymRepository gymRepository;
    @Autowired GymStaffRepository gymStaffRepository;
    @Autowired TimeSlotRepository timeSlotRepository;
    @Autowired ReservationRepository reservationRepository;

    private Member owner;
    private Member other;
    private Gym ownedGym;

    @BeforeEach
    void setUp() {
        owner = memberRepository.save(Member.builder()
                .loginId("dashboard_owner").name("관리인").email("dashboard-owner@example.com")
                .password("not-used").build());
        other = memberRepository.save(Member.builder()
                .loginId("ordinary_member").name("일반 회원").email("ordinary@example.com")
                .password("not-used").build());
        ownedGym = gymRepository.save(Gym.builder()
                .name("담당 암장").address("서울시 테스트구 1").phone("02-000-0000")
                .openHours("평일 10:00~22:00").build());
        gymRepository.save(Gym.builder().name("다른 암장").address("서울시 테스트구 2").build());
        gymStaffRepository.save(GymStaff.owner(owner, ownedGym));
    }

    @Test
    void dashboardOnlyReturnsAssignedGyms() throws Exception {
        mvc.perform(get("/api/owner/dashboard").with(user(MemberPrincipal.local(owner))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gyms.length()").value(1))
                .andExpect(jsonPath("$.gyms[0].gymId").value(ownedGym.getGymId()))
                .andExpect(jsonPath("$.gyms[0].name").value("담당 암장"))
                .andExpect(jsonPath("$.gyms[0].timeSlots").isEmpty());

        mvc.perform(get("/api/owner/dashboard").with(user(MemberPrincipal.local(other))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gyms").isEmpty());
    }

    @Test
    void ownerCreatesUpdatesAndDeletesDateSpecificTimeSlot() throws Exception {
        String createRequest = """
                {"slotDate":"2026-11-28","startTime":"18:00","endTime":"19:30","capacity":12,"active":true}
                """;
        String response = mvc.perform(post("/api/owner/gyms/{gymId}/timeslots", ownedGym.getGymId())
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(createRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slotDate").value("2026-11-28"))
                .andExpect(jsonPath("$.capacity").value(12))
                .andReturn().getResponse().getContentAsString();
        long timeslotId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("timeslotId").asLong();

        mvc.perform(post("/api/owner/gyms/{gymId}/timeslots", ownedGym.getGymId())
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotDate\":\"2026-11-28\",\"startTime\":\"19:00\",\"endTime\":\"20:00\",\"capacity\":8,\"active\":true}"))
                .andExpect(status().isConflict());

        mvc.perform(patch("/api/owner/gyms/{gymId}/timeslots/{timeslotId}", ownedGym.getGymId(), timeslotId)
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotDate\":\"2026-11-28\",\"startTime\":\"18:00\",\"endTime\":\"20:00\",\"capacity\":15,\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(15))
                .andExpect(jsonPath("$.active").value(false));

        mvc.perform(delete("/api/owner/gyms/{gymId}/timeslots/{timeslotId}", ownedGym.getGymId(), timeslotId)
                        .with(user(MemberPrincipal.local(owner))).with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    void memberCannotManageAnotherGymSchedule() throws Exception {
        mvc.perform(post("/api/owner/gyms/{gymId}/timeslots", ownedGym.getGymId())
                        .with(user(MemberPrincipal.local(other))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotDate\":\"2026-11-29\",\"startTime\":\"10:00\",\"endTime\":\"11:00\",\"capacity\":5,\"active\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ownerViewsAndProcessesAssignedGymReservations() throws Exception {
        TimeSlot firstSlot = saveSlot(LocalDate.of(2099, 12, 4), LocalTime.of(18, 0));
        TimeSlot secondSlot = saveSlot(LocalDate.of(2099, 12, 4), LocalTime.of(19, 0));
        Reservation first = reservationRepository.save(Reservation.builder()
                .member(other).timeSlot(firstSlot).reservationDate(firstSlot.getSlotDate())
                .status(ReservationStatus.READY).build());
        Reservation second = reservationRepository.save(Reservation.builder()
                .member(other).timeSlot(secondSlot).reservationDate(secondSlot.getSlotDate())
                .status(ReservationStatus.READY).build());

        mvc.perform(get("/api/owner/dashboard").with(user(MemberPrincipal.local(owner))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gyms[0].reservations.length()").value(2))
                .andExpect(jsonPath("$.gyms[0].reservations[0].memberName").value("일반 회원"))
                .andExpect(jsonPath("$.gyms[0].reservations[0].reservedCount").value(1))
                .andExpect(jsonPath("$.gyms[0].timeSlots[0].reservedCount").value(1));

        mvc.perform(patch("/api/owner/gyms/{gymId}/reservations/{reservationId}/status",
                        ownedGym.getGymId(), second.getReservationId())
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"reason\":\"  \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/api/owner/gyms/{gymId}/reservations/{reservationId}/status",
                        ownedGym.getGymId(), first.getReservationId())
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"reason\":\"이용 가능\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionReason").value("이용 가능"))
                .andExpect(jsonPath("$.reservedCount").value(1));

        mvc.perform(patch("/api/owner/gyms/{gymId}/reservations/{reservationId}/status",
                        ownedGym.getGymId(), second.getReservationId())
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"reason\":\"시설 점검\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.decisionReason").value("시설 점검"))
                .andExpect(jsonPath("$.reservedCount").value(0));

        mvc.perform(patch("/api/owner/gyms/{gymId}/reservations/{reservationId}/status",
                        ownedGym.getGymId(), first.getReservationId())
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCEL\",\"reason\":\"운영 일정 변경\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCEL"))
                .andExpect(jsonPath("$.decisionReason").value("운영 일정 변경"))
                .andExpect(jsonPath("$.reservedCount").value(0));

        mvc.perform(patch("/api/owner/gyms/{gymId}/reservations/{reservationId}/status",
                        ownedGym.getGymId(), first.getReservationId())
                        .with(user(MemberPrincipal.local(other))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCEL\"}"))
                .andExpect(status().isForbidden());
    }

    private TimeSlot saveSlot(LocalDate date, LocalTime start) {
        return timeSlotRepository.save(TimeSlot.builder()
                .gym(ownedGym).slotDate(date).startTime(start).endTime(start.plusHours(1))
                .capacity(5).active(true).build());
    }
}
