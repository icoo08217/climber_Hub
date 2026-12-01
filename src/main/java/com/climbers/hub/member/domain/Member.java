package com.climbers.hub.member.domain;

import com.climbers.hub.domain.BaseEntity;
import com.climbers.hub.member.constant.Role;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;

@Entity @Getter
@Table(name = "members")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // DB 에 primary_key 를 위임한다.
    private Long memberId;

    @Column(name = "login_id", unique = true, length = 50)
    private String loginId;

    @Column(nullable = false)
    private String name;

    @Column(unique = true)
    private String email;

    @Column
    private String password;

    @Column(name = "profile_image_url", length = 1000)
    private String profileImageUrl;

    @Column(name = "profile_image_public_id", length = 255)
    private String profileImagePublicId;

    @Column(length = 20)
    private String phone;

    @Column(name = "postal_code", length = 5)
    private String postalCode;

    @Column(name = "road_address", length = 255)
    private String roadAddress;

    @Column(name = "detail_address", length = 255)
    private String detailAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Builder
    public Member(String loginId, String name, String email, String password, String phone,
                  String postalCode, String roadAddress, String detailAddress) {
        this.loginId = loginId;
        this.name = name;
        this.email = email;
        this.password = password;
        this.phone = phone;
        this.postalCode = postalCode;
        this.roadAddress = roadAddress;
        this.detailAddress = detailAddress;
        this.role = Role.USER; // 기본 값은 USER 로 설정.
    }

    // password encoder
    public void encodePassword(PasswordEncoder passwordEncoder) {
        this.password = passwordEncoder.encode(this.password);
    }

    public void updateProfile(String name, String password, PasswordEncoder encoder) {
        if (name != null && !name.isBlank()) this.name = name;
        if (password != null && !password.isBlank()) this.password = encoder.encode(password);
    }

    public void updateOwnProfile(String name, String email, String phone,
                                 String postalCode, String roadAddress, String detailAddress) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.postalCode = postalCode;
        this.roadAddress = roadAddress;
        this.detailAddress = detailAddress;
    }

    public void changePassword(String password, PasswordEncoder encoder) {
        this.password = encoder.encode(password);
    }

    public void updateProfileImage(String profileImageUrl, String profileImagePublicId) {
        this.profileImageUrl = profileImageUrl;
        this.profileImagePublicId = profileImagePublicId;
    }

    public void clearProfileImage() {
        this.profileImageUrl = null;
        this.profileImagePublicId = null;
    }
}


