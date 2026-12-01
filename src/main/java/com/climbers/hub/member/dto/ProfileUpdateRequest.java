package com.climbers.hub.member.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record ProfileUpdateRequest(
        @NotBlank @Size(max = 50) String name,
        @Email @Size(max = 255) String email,
        @Pattern(regexp = "^(?:|01[016789]-?[0-9]{3,4}-?[0-9]{4})$") String phone,
        @Pattern(regexp = "^(?:|[0-9]{5})$") String postalCode,
        @Size(max = 255) String roadAddress,
        @Size(max = 255) String detailAddress) {
}
