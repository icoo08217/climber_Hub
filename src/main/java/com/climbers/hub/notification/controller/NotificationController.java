package com.climbers.hub.notification.controller;

import com.climbers.hub.auth.MemberPrincipal;
import com.climbers.hub.notification.dto.NotificationDto;
import com.climbers.hub.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    public NotificationDto.NotificationListResponse getMine(Authentication authentication) {
        return notificationService.getMine(requirePrincipal(authentication).getMemberId());
    }

    @GetMapping("/unread-count")
    public NotificationDto.UnreadCountResponse getUnreadCount(Authentication authentication) {
        return notificationService.getUnreadCount(requirePrincipal(authentication).getMemberId());
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationDto.NotificationResponse markRead(
            Authentication authentication, @PathVariable Long notificationId) {
        return notificationService.markRead(requirePrincipal(authentication).getMemberId(), notificationId);
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllRead(Authentication authentication) {
        notificationService.markAllRead(requirePrincipal(authentication).getMemberId());
        return ResponseEntity.noContent().build();
    }

    private MemberPrincipal requirePrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof MemberPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "다시 로그인해주세요.");
        }
        return principal;
    }
}
