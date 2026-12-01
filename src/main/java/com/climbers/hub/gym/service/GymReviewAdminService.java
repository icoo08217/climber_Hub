package com.climbers.hub.gym.service;

import com.climbers.hub.gym.constant.GymVerificationStatus;
import com.climbers.hub.gym.domain.Gym;
import com.climbers.hub.gym.dto.GymReviewAdminDto;
import com.climbers.hub.gym.repository.GymRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GymReviewAdminService {
    private final GymRepository gymRepository;

    @Transactional(readOnly = true)
    public GymReviewAdminDto.ReviewListResponse getGyms() {
        List<GymReviewAdminDto.GymResponse> gyms = gymRepository.findAll().stream()
                .sorted(Comparator.comparing(Gym::getVerificationStatus)
                        .thenComparing(Gym::getName).thenComparing(Gym::getGymId))
                .map(GymReviewAdminDto.GymResponse::from)
                .toList();
        return new GymReviewAdminDto.ReviewListResponse(
                gyms,
                count(gyms, GymVerificationStatus.PENDING),
                count(gyms, GymVerificationStatus.VERIFIED),
                count(gyms, GymVerificationStatus.REJECTED));
    }

    @Transactional
    public GymReviewAdminDto.GymResponse update(Long gymId, GymReviewAdminDto.UpdateRequest request) {
        Gym gym = requireGym(gymId);
        gym.updateDetails(request.name().trim(), trimToNull(request.description()), request.address().trim(),
                trimToNull(request.phone()), request.latitude(), request.longitude(),
                trimToNull(request.openHours()), trimToNull(request.pricingInfo()));
        return GymReviewAdminDto.GymResponse.from(gym);
    }

    @Transactional
    public GymReviewAdminDto.GymResponse review(Long gymId, GymReviewAdminDto.ReviewRequest request) {
        if (request.status() == GymVerificationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "검수 결과는 VERIFIED 또는 REJECTED만 선택할 수 있습니다.");
        }
        Gym gym = requireGym(gymId);
        if (request.status() == GymVerificationStatus.VERIFIED
                && (gym.getLatitude() == null || gym.getLongitude() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "검수 완료 전에 위도와 경도를 입력해주세요.");
        }
        gym.review(request.status());
        return GymReviewAdminDto.GymResponse.from(gym);
    }

    private Gym requireGym(Long gymId) {
        return gymRepository.findById(gymId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "암장을 찾을 수 없습니다."));
    }

    private long count(List<GymReviewAdminDto.GymResponse> gyms, GymVerificationStatus status) {
        return gyms.stream().filter(gym -> gym.verificationStatus() == status).count();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
