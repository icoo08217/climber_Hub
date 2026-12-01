package com.climbers.hub.notification.repository;

import com.climbers.hub.notification.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    @Query("select notification from Notification notification "
            + "join fetch notification.reservation reservation "
            + "join fetch reservation.timeSlot slot join fetch slot.gym "
            + "where notification.member.memberId = :memberId "
            + "order by notification.createdAt desc, notification.notificationId desc")
    List<Notification> findAllForMember(@Param("memberId") Long memberId);

    long countByMember_MemberIdAndReadAtIsNull(Long memberId);

    Optional<Notification> findByNotificationIdAndMember_MemberId(Long notificationId, Long memberId);

    List<Notification> findAllByMember_MemberIdAndReadAtIsNull(Long memberId);
}
