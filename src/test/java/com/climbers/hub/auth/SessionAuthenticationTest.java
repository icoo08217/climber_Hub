package com.climbers.hub.auth;

import com.climbers.hub.member.repository.MemberRepository;
import com.climbers.hub.media.service.MediaStorage;
import com.climbers.hub.media.service.StoredMedia;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SessionAuthenticationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired MemberRepository members;
    @Autowired PasswordEncoder encoder;
    @MockitoBean MediaStorage mediaStorage;

    String signup(String id, String email) throws Exception {
        return json.writeValueAsString(Map.of("loginId", id, "email", email, "name", "클라이머", "password", "password123"));
    }

    void createMember() throws Exception {
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(signup("climber95", "climber@example.com"))).andExpect(status().isCreated());
    }

    @Test
    void signupHashesPasswordAndRejectsDuplicateIdAndEmail() throws Exception {
        createMember();
        var member = members.findByLoginId("climber95").orElseThrow();
        assertThat(encoder.matches("password123", member.getPassword())).isTrue();
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(signup("climber95", "other@example.com"))).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(signup("another_id", "climber@example.com"))).andExpect(status().isConflict());
    }

    @Test
    void signupStoresNormalizedPhoneAndSearchedAddress() throws Exception {
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"loginId":"contact_user","name":"연락처 회원","email":"contact@example.com",
                                 "password":"password123","phone":"01012345678","postalCode":"06236",
                                 "roadAddress":"서울 강남구 테헤란로 1","detailAddress":"101호"}
                                """))
                .andExpect(status().isCreated());

        var member = members.findByLoginId("contact_user").orElseThrow();
        assertThat(member.getPhone()).isEqualTo("010-1234-5678");
        assertThat(member.getPostalCode()).isEqualTo("06236");
        assertThat(member.getRoadAddress()).isEqualTo("서울 강남구 테헤란로 1");
        assertThat(member.getDetailAddress()).isEqualTo("101호");
    }

    @Test
    void loginPersistsSessionRotatesIdAndCsrfAndLogoutInvalidatesIt() throws Exception {
        createMember();
        MvcResult csrfResult = mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) csrfResult.getRequest().getSession(false);
        String oldSessionId = session.getId();
        var csrfBody = json.readTree(csrfResult.getResponse().getContentAsString());
        String headerName = csrfBody.get("headerName").asText();
        String oldToken = csrfBody.get("token").asText();
        mvc.perform(post("/api/auth/login").session(session).header(headerName, oldToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"loginId\":\"climber95\",\"password\":\"password123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.loginId").value("climber95"))
                .andExpect(jsonPath("$.password").doesNotExist()).andExpect(jsonPath("$.accessToken").doesNotExist());
        assertThat(session.getId()).isNotEqualTo(oldSessionId);
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("climber@example.com"));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/logout").session(session).header(headerName, oldToken)).andExpect(status().isForbidden());
        MvcResult newCsrf = mvc.perform(get("/api/auth/csrf").session(session)).andReturn();
        String newToken = json.readTree(newCsrf.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(post("/api/auth/logout").session(session).header(headerName, newToken)).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsEmailLoginWrongPasswordAndUnknownId() throws Exception {
        createMember();
        for (String[] attempt : new String[][]{{"climber@example.com", "password123"}, {"climber95", "wrong"}, {"unknown", "password123"}}) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(Map.of("loginId", attempt[0], "password", attempt[1]))))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void requiresCsrfAndValidSignupFields() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                .content(signup("climber95", "climber@example.com"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"password123\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(signup("BAD ID", "invalid"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("loginId", "valid_id", "name", "사용자", "email", "a@example.com", "password", "가".repeat(25)))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ordinaryMemberCannotReadOrModifyOtherMembers() throws Exception {
        createMember();
        MvcResult result = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"password123\"}")).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        mvc.perform(get("/member/list").session(session)).andExpect(status().isForbidden());
        mvc.perform(patch("/member/1").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"password\":\"changed123\"}")).andExpect(status().isForbidden());
    }

    @Test
    void memberCanUpdateOwnProfileButCannotUseDuplicateEmail() throws Exception {
        createMember();
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(signup("other_user", "other@example.com"))).andExpect(status().isCreated());
        MvcResult login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"password123\"}"))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mvc.perform(patch("/api/members/me/profile").session(session).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 이름\",\"email\":\"new@example.com\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/members/me/profile").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 이름\",\"email\":\"NEW@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"))
                .andExpect(jsonPath("$.email").value("new@example.com"))
                .andExpect(jsonPath("$.loginId").value("climber95"));
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("새 이름"));
        mvc.perform(patch("/api/members/me/profile").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"새 이름\",\"email\":\"other@example.com\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/api/members/me/profile").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"   \",\"email\":\"invalid\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void localMemberChangesPasswordAfterCurrentPasswordVerification() throws Exception {
        createMember();
        MvcResult login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"password123\"}"))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        String oldSessionId = session.getId();

        mvc.perform(patch("/api/members/me/password").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"wrong-password\",\"newPassword\":\"changed123\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/members/me/password").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("currentPassword", "password123", "newPassword", "가".repeat(25)))))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/members/me/password").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"password123\",\"newPassword\":\"changed123\"}"))
                .andExpect(status().isNoContent());
        assertThat(session.getId()).isNotEqualTo(oldSessionId);
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"password123\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"changed123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void memberUploadsAndDeletesProfileImage() throws Exception {
        createMember();
        MvcResult login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"password123\"}"))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        MockMultipartFile image = new MockMultipartFile(
                "image", "profile.png", "image/png", new byte[]{1, 2, 3});
        when(mediaStorage.uploadProfileImage(any())).thenReturn(new StoredMedia(
                "profiles/member-1", "https://cdn.example.com/profile.png", com.climbers.hub.post.domain.MediaType.IMAGE,
                "profile.png", "image/png", 3));

        mvc.perform(multipart("/api/members/me/profile-image").file(image).session(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl").value("https://cdn.example.com/profile.png"));
        assertThat(members.findByLoginId("climber95").orElseThrow().getProfileImagePublicId())
                .isEqualTo("profiles/member-1");

        mvc.perform(delete("/api/members/me/profile-image").session(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileImageUrl").isEmpty());
        assertThat(members.findByLoginId("climber95").orElseThrow().getProfileImagePublicId()).isNull();
    }

    @Test
    void memberCannotUploadVideoAsProfileImage() throws Exception {
        createMember();
        MvcResult login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"loginId\":\"climber95\",\"password\":\"password123\"}"))
                .andExpect(status().isOk()).andReturn();
        MockMultipartFile video = new MockMultipartFile(
                "image", "profile.mp4", "video/mp4", new byte[]{1, 2, 3});

        mvc.perform(multipart("/api/members/me/profile-image").file(video)
                        .session((MockHttpSession) login.getRequest().getSession(false)).with(csrf()))
                .andExpect(status().isBadRequest());
    }
}
