package com.climbers.hub.reservation.controller;

import com.climbers.hub.auth.MemberPrincipal;
import com.climbers.hub.reservation.dto.ReservationDto;
import com.climbers.hub.reservation.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ReservationController {
    private final ReservationService reservationService;

    @GetMapping("/gyms/{gymId}/availability")
    public List<ReservationDto.AvailabilityResponse> getAvailability(
            Authentication authentication, @PathVariable Long gymId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reservationService.getAvailability(requirePrincipal(authentication).getMemberId(), gymId, date);
    }

    @PostMapping("/reservations")
    public ResponseEntity<ReservationDto.ReservationResponse> create(
            Authentication authentication, @Valid @RequestBody ReservationDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.create(requirePrincipal(authentication).getMemberId(), request.timeslotId()));
    }

    @GetMapping("/reservations/me")
    public List<ReservationDto.ReservationResponse> getMine(Authentication authentication) {
        return reservationService.getMine(requirePrincipal(authentication).getMemberId());
    }

    @PatchMapping("/reservations/{reservationId}/cancel")
    public ReservationDto.ReservationResponse cancel(
            Authentication authentication, @PathVariable Long reservationId) {
        return reservationService.cancel(requirePrincipal(authentication).getMemberId(), reservationId);
    }

    private MemberPrincipal requirePrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof MemberPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "다시 로그인해주세요.");
        }
        return principal;
    }
}
