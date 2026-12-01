package com.climbers.hub.gym.controller;

import com.climbers.hub.gym.dto.GymReviewAdminDto;
import com.climbers.hub.gym.service.GymReviewAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
public class GymReviewAdminController {
    private final GymReviewAdminService gymReviewAdminService;

    @GetMapping("/gym-reviews")
    public GymReviewAdminDto.ReviewListResponse getGyms() {
        return gymReviewAdminService.getGyms();
    }

    @PatchMapping("/gyms/{gymId}/details")
    public GymReviewAdminDto.GymResponse update(
            @PathVariable Long gymId, @Valid @RequestBody GymReviewAdminDto.UpdateRequest request) {
        return gymReviewAdminService.update(gymId, request);
    }

    @PatchMapping("/gyms/{gymId}/verification")
    public GymReviewAdminDto.GymResponse review(
            @PathVariable Long gymId, @Valid @RequestBody GymReviewAdminDto.ReviewRequest request) {
        return gymReviewAdminService.review(gymId, request);
    }
}
