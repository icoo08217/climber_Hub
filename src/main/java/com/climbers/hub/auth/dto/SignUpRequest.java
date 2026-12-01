package com.climbers.hub.auth.dto;
import jakarta.validation.constraints.*;

public record SignUpRequest(
        @NotBlank @Pattern(regexp = "[a-z0-9_]{4,50}") String loginId,
        @NotBlank @Size(max = 50) String name,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @Pattern(regexp = "^(?:|01[016789]-?[0-9]{3,4}-?[0-9]{4})$") String phone,
        @Pattern(regexp = "^(?:|[0-9]{5})$") String postalCode,
        @Size(max = 255) String roadAddress,
        @Size(max = 255) String detailAddress) {
    public SignUpRequest(String loginId, String name, String email, String password) {
        this(loginId, name, email, password, null, null, null, null);
    }
}
