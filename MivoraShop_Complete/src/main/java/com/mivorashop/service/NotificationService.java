package com.mivorashop.service;

import com.mivorashop.dto.Dtos.NotificationView;
import com.mivorashop.entity.Notification;
import com.mivorashop.entity.User;
import com.mivorashop.exception.ApiException;
import com.mivorashop.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional
    public void notify(User user, String title, String message, String type, Long relatedEntityId) {
        notifications.save(new Notification(user, title, message, type, relatedEntityId));
    }

    @Transactional(readOnly = true)
    public List<NotificationView> listForUser(Long userId) {
        return notifications.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> new NotificationView(n.getId(), n.getTitle(), n.getMessage(),
                        n.getType(), n.getIsRead(), n.getRelatedEntityId(), n.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByUserIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markRead(Long notificationId, Long userId) {
        Notification n = notifications.findById(notificationId)
                .orElseThrow(() -> ApiException.notFound("Notification not found."));
        if (!n.getUser().getId().equals(userId)) {
            throw ApiException.forbidden("Access denied.");
        }
        n.setIsRead(true);
        notifications.save(n);
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<Notification> list = notifications.findByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : list) {
            if (!Boolean.TRUE.equals(n.getIsRead())) {
                n.setIsRead(true);
            }
        }
        notifications.saveAll(list);
    }
}
