package com.climbers.hub.notification;

import com.climbers.hub.auth.MemberPrincipal;
import com.climbers.hub.gym.constant.GymVerificationStatus;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NotificationApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired MemberRepository memberRepository;
    @Autowired GymRepository gymRepository;
    @Autowired GymStaffRepository gymStaffRepository;
    @Autowired TimeSlotRepository timeSlotRepository;
    @Autowired ReservationRepository reservationRepository;

    private Member member;
    private Member other;
    private Member owner;
    private Gym gym;
    private Reservation approvedTarget;
    private Reservation rejectedTarget;

    @BeforeEach
    void setUp() {
        member = saveMember("notify_member", "알림 회원", "notify-member@example.com");
        other = saveMember("notify_other", "다른 회원", "notify-other@example.com");
        owner = saveMember("notify_owner", "알림 관리인", "notify-owner@example.com");
        gym = gymRepository.save(Gym.builder()
                .name("알림 암장").address("서울시 알림구 1")
                .latitude(37.5).longitude(127.0)
                .verificationStatus(GymVerificationStatus.VERIFIED).active(true).build());
        gymStaffRepository.save(GymStaff.owner(owner, gym));
        approvedTarget = saveReservation(LocalTime.of(18, 0));
        rejectedTarget = saveReservation(LocalTime.of(19, 0));
    }

    @Test
    void memberReceivesAndReadsReservationDecisionNotifications() throws Exception {
        process(approvedTarget, "APPROVED", "이용 가능");
        process(rejectedTarget, "REJECTED", "시설 점검");

        String response = mvc.perform(get("/api/notifications")
                        .with(user(MemberPrincipal.local(member))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2))
                .andExpect(jsonPath("$.notifications.length()").value(2))
                .andExpect(jsonPath("$.notifications[0].type").value("RESERVATION_REJECTED"))
                .andExpect(jsonPath("$.notifications[0].message").value(
                        org.hamcrest.Matchers.containsString("시설 점검")))
                .andExpect(jsonPath("$.notifications[1].type").value("RESERVATION_APPROVED"))
                .andReturn().getResponse().getContentAsString();
        long notificationId = objectMapper.readTree(response)
                .get("notifications").get(0).get("notificationId").asLong();

        mvc.perform(get("/api/notifications/unread-count")
                        .with(user(MemberPrincipal.local(member))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));

        mvc.perform(patch("/api/notifications/{notificationId}/read", notificationId)
                        .with(user(MemberPrincipal.local(other))).with(csrf()))
                .andExpect(status().isNotFound());

        mvc.perform(patch("/api/notifications/{notificationId}/read", notificationId)
                        .with(user(MemberPrincipal.local(member))).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.readAt").isNotEmpty());

        mvc.perform(patch("/api/notifications/read-all")
                        .with(user(MemberPrincipal.local(member))).with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/notifications/unread-count")
                        .with(user(MemberPrincipal.local(member))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
    }

    @Test
    void notificationsAreSeparatedByMember() throws Exception {
        process(approvedTarget, "APPROVED", null);

        mvc.perform(get("/api/notifications").with(user(MemberPrincipal.local(other))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0))
                .andExpect(jsonPath("$.notifications").isEmpty());
    }

    private Member saveMember(String loginId, String name, String email) {
        return memberRepository.save(Member.builder()
                .loginId(loginId).name(name).email(email).password("not-used").build());
    }

    private Reservation saveReservation(LocalTime startTime) {
        TimeSlot slot = timeSlotRepository.save(TimeSlot.builder()
                .gym(gym).slotDate(LocalDate.of(2099, 12, 10))
                .startTime(startTime).endTime(startTime.plusHours(1))
                .capacity(10).active(true).build());
        return reservationRepository.save(Reservation.builder()
                .member(member).timeSlot(slot).reservationDate(slot.getSlotDate())
                .status(ReservationStatus.READY).build());
    }

    private void process(Reservation reservation, String statusValue, String reason) throws Exception {
        String reasonJson = reason == null ? "null" : objectMapper.writeValueAsString(reason);
        mvc.perform(patch("/api/owner/gyms/{gymId}/reservations/{reservationId}/status",
                        gym.getGymId(), reservation.getReservationId())
                        .with(user(MemberPrincipal.local(owner))).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"" + statusValue + "\",\"reason\":" + reasonJson + "}"))
                .andExpect(status().isOk());
    }
}
