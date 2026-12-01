package com.climbers.hub.gym;

import com.climbers.hub.gym.constant.GymVerificationStatus;
import com.climbers.hub.gym.domain.Gym;
import com.climbers.hub.gym.repository.GymRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
class GymReviewAdminApiTest {
    @Autowired MockMvc mvc;
    @Autowired GymRepository gymRepository;

    private Gym pendingGym;
    private Gym otherPendingGym;

    @BeforeEach
    void setUp() {
        pendingGym = gymRepository.save(Gym.builder()
                .name("검수 대기 암장").address("서울시 테스트구 이전 주소")
                .latitude(37.5).longitude(127.0)
                .verificationStatus(GymVerificationStatus.PENDING).active(false).build());
        otherPendingGym = gymRepository.save(Gym.builder()
                .name("거절 대상 암장").address("서울시 테스트구 2")
                .latitude(37.6).longitude(127.1)
                .verificationStatus(GymVerificationStatus.PENDING).active(false).build());
    }

    @Test
    void onlyAdminCanUseGymReviewApi() throws Exception {
        mvc.perform(get("/api/admin/gym-reviews").with(user("member").roles("USER")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/admin/gym-reviews").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingCount").value(2))
                .andExpect(jsonPath("$.gyms.length()").value(2));
    }

    @Test
    void adminUpdatesAndVerifiesGym() throws Exception {
        mvc.perform(patch("/api/admin/gyms/{gymId}/details", pendingGym.getGymId())
                        .with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"수정된 암장","description":"볼더링 암장","address":"서울시 테스트구 새 주소",
                                 "phone":"02-1234-5678","latitude":37.55,"longitude":127.05,
                                 "openHours":"10:00~22:00","pricingInfo":"1일권 20,000원"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("수정된 암장"))
                .andExpect(jsonPath("$.address").value("서울시 테스트구 새 주소"))
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));

        mvc.perform(patch("/api/admin/gyms/{gymId}/verification", pendingGym.getGymId())
                        .with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.verifiedAt").isNotEmpty());

        mvc.perform(get("/api/gyms/{gymId}", pendingGym.getGymId())
                        .with(user("member").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("수정된 암장"));
    }

    @Test
    void adminRejectsGymAndCannotChoosePendingAsResult() throws Exception {
        mvc.perform(patch("/api/admin/gyms/{gymId}/verification", otherPendingGym.getGymId())
                        .with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("REJECTED"))
                .andExpect(jsonPath("$.active").value(false));

        mvc.perform(patch("/api/admin/gyms/{gymId}/verification", pendingGym.getGymId())
                        .with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/gyms").with(user("member").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.gymId == %s)]", otherPendingGym.getGymId()).isEmpty());
    }
}
