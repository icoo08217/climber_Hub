package com.climbers.hub.timeslot.controller;

import com.climbers.hub.auth.MemberPrincipal;
import com.climbers.hub.timeslot.dto.OwnerDashboardDto;
import com.climbers.hub.timeslot.service.OwnerDashboardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/owner")
public class OwnerDashboardController {
    private final OwnerDashboardService ownerDashboardService;

    @GetMapping("/dashboard")
    public OwnerDashboardDto.DashboardResponse getDashboard(Authentication authentication) {
        return ownerDashboardService.getDashboard(requirePrincipal(authentication).getMemberId());
    }

    @PostMapping("/gyms/{gymId}/timeslots")
    public ResponseEntity<OwnerDashboardDto.TimeSlotResponse> create(
            Authentication authentication, @PathVariable Long gymId,
            @Valid @RequestBody OwnerDashboardDto.TimeSlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ownerDashboardService.create(requirePrincipal(authentication).getMemberId(), gymId, request));
    }

    @PatchMapping("/gyms/{gymId}/timeslots/{timeslotId}")
    public OwnerDashboardDto.TimeSlotResponse update(
            Authentication authentication, @PathVariable Long gymId, @PathVariable Long timeslotId,
            @Valid @RequestBody OwnerDashboardDto.TimeSlotRequest request) {
        return ownerDashboardService.update(requirePrincipal(authentication).getMemberId(), gymId, timeslotId, request);
    }

    @DeleteMapping("/gyms/{gymId}/timeslots/{timeslotId}")
    public ResponseEntity<Void> delete(
            Authentication authentication, @PathVariable Long gymId, @PathVariable Long timeslotId) {
        ownerDashboardService.delete(requirePrincipal(authentication).getMemberId(), gymId, timeslotId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/gyms/{gymId}/reservations/{reservationId}/status")
    public OwnerDashboardDto.ReservationResponse processReservation(
            Authentication authentication, @PathVariable Long gymId, @PathVariable Long reservationId,
            @Valid @RequestBody OwnerDashboardDto.ReservationStatusRequest request) {
        return ownerDashboardService.processReservation(
                requirePrincipal(authentication).getMemberId(), gymId, reservationId, request);
    }

    private MemberPrincipal requirePrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof MemberPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "다시 로그인해주세요.");
        }
        return principal;
    }
}
