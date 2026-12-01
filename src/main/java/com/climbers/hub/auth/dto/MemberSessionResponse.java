package com.climbers.hub.auth.dto;
import com.climbers.hub.member.domain.Member;
import java.util.List;

public record MemberSessionResponse(Long memberId, String loginId, String name, String email, String phone,
                                    String postalCode, String roadAddress, String detailAddress,
                                    String profileImageUrl, String role,
                                    boolean localLoginEnabled, boolean gymOwner, List<String> linkedProviders) {
    public static MemberSessionResponse from(Member member) {
        return new MemberSessionResponse(member.getMemberId(), member.getLoginId(), member.getName(),
                member.getEmail(), member.getPhone(), member.getPostalCode(), member.getRoadAddress(),
                member.getDetailAddress(), member.getProfileImageUrl(), member.getRole().name(), member.getPassword() != null,
                false, List.of());
    }
}
