package com.mivorashop.controller;

import com.mivorashop.config.AuthContext;
import com.mivorashop.dto.Dtos.ApiMessage;
import com.mivorashop.dto.Dtos.NotificationView;
import com.mivorashop.entity.User;
import com.mivorashop.service.NotificationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final AuthContext authContext;
    private final NotificationService notificationService;

    public NotificationController(AuthContext authContext, NotificationService notificationService) {
        this.authContext = authContext;
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationView> list(HttpSession session) {
        User user = authContext.requireUser(session);
        return notificationService.listForUser(user.getId());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(HttpSession session) {
        User user = authContext.requireUser(session);
        return Map.of("unread", notificationService.unreadCount(user.getId()));
    }

    @PostMapping("/{id}/read")
    public ApiMessage markRead(@PathVariable Long id, HttpSession session) {
        User user = authContext.requireUser(session);
        notificationService.markRead(id, user.getId());
        return new ApiMessage("Notification marked as read.");
    }

    @PostMapping("/read-all")
    public ApiMessage markAllRead(HttpSession session) {
        User user = authContext.requireUser(session);
        notificationService.markAllRead(user.getId());
        return new ApiMessage("All notifications marked as read.");
    }
}
