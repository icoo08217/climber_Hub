package com.climbers.hub.auth.service;

import com.climbers.hub.auth.dto.MemberSessionResponse;
import com.climbers.hub.auth.MemberPrincipal;
import com.climbers.hub.social.repository.SocialAccountRepository;
import com.climbers.hub.auth.dto.SignUpRequest;
import com.climbers.hub.member.domain.Member;
import com.climbers.hub.member.repository.MemberRepository;
import com.climbers.hub.gym.constant.GymStaffRole;
import com.climbers.hub.gym.repository.GymStaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final SocialAccountRepository socialAccounts;
    private final GymStaffRepository gymStaffRepository;

    @Transactional
    public Long signUp(SignUpRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호는 UTF-8 기준 72바이트 이하여야 합니다.");
        }
        if (memberRepository.existsByLoginId(request.loginId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 ID입니다.");
        }
        if (memberRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다.");
        }
        Member member = Member.builder().loginId(request.loginId()).name(request.name())
                .email(request.email()).password(request.password())
                .phone(normalizePhone(request.phone()))
                .postalCode(blankToNull(request.postalCode()))
                .roadAddress(blankToNull(request.roadAddress()))
                .detailAddress(blankToNull(request.detailAddress())).build();
        validateAddress(member.getPostalCode(), member.getRoadAddress(), member.getDetailAddress());
        member.encodePassword(passwordEncoder);
        return memberRepository.saveAndFlush(member).getMemberId();
    }

    @Transactional(readOnly = true)
    public MemberSessionResponse currentMember(MemberPrincipal principal) {
        Member member = memberRepository.findById(principal.getMemberId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "다시 로그인해주세요."));
        return new MemberSessionResponse(member.getMemberId(), member.getLoginId(), member.getName(), member.getEmail(),
                member.getPhone(), member.getPostalCode(), member.getRoadAddress(), member.getDetailAddress(),
                member.getProfileImageUrl(), member.getRole().name(), member.getPassword() != null,
                gymStaffRepository.existsByMember_MemberIdAndGymRole(member.getMemberId(), GymStaffRole.OWNER),
                socialAccounts.findByMember_MemberId(member.getMemberId()).stream().map(account -> account.getProvider().name()).sorted().toList());
    }

    private String normalizePhone(String value) {
        String digits = value == null ? "" : value.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return null;
        return digits.length() == 10
                ? digits.replaceFirst("(\\d{3})(\\d{3})(\\d{4})", "$1-$2-$3")
                : digits.replaceFirst("(\\d{3})(\\d{4})(\\d{4})", "$1-$2-$3");
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validateAddress(String postalCode, String roadAddress, String detailAddress) {
        if ((postalCode == null) != (roadAddress == null) || (detailAddress != null && roadAddress == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "우편번호와 기본 주소를 함께 입력해주세요.");
        }
    }
}
