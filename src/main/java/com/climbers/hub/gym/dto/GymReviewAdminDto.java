package com.climbers.hub.gym.dto;

import com.climbers.hub.gym.constant.GymVerificationStatus;
import com.climbers.hub.gym.domain.Gym;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class GymReviewAdminDto {
    private GymReviewAdminDto() {
    }

    public record GymResponse(Long gymId, String name, String description, String address,
                              String phone, Double latitude, Double longitude, String openHours,
                              String pricingInfo, String externalSource, String externalId,
                              GymVerificationStatus verificationStatus, boolean active,
                              LocalDateTime verifiedAt) {
        public static GymResponse from(Gym gym) {
            return new GymResponse(gym.getGymId(), gym.getName(), gym.getDescription(), gym.getAddress(),
                    gym.getPhone(), gym.getLatitude(), gym.getLongitude(), gym.getOpenHours(),
                    gym.getPricingInfo(), gym.getExternalSource().name(), gym.getExternalId(),
                    gym.getVerificationStatus(), gym.isActive(), gym.getVerifiedAt());
        }
    }

    public record ReviewListResponse(List<GymResponse> gyms, long pendingCount,
                                     long verifiedCount, long rejectedCount) {
    }

    public record UpdateRequest(
            @NotBlank @Size(max = 255) String name,
            @Size(max = 10000) String description,
            @NotBlank @Size(max = 255) String address,
            @Size(max = 255) String phone,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @Size(max = 255) String openHours,
            @Size(max = 10000) String pricingInfo) {
    }

    public record ReviewRequest(@NotNull GymVerificationStatus status) {
    }
}
