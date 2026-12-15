package com.nexusgrid.notification.api;

import com.nexusgrid.notification.application.NotificationRecord;
import com.nexusgrid.notification.application.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public List<NotificationRecord> list(@RequestParam(defaultValue = "50") int limit) {
        var all = notificationService.recentNotifications();
        return all.size() > limit ? all.subList(0, limit) : all;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public Map<String, Object> stats() {
        return Map.of(
            "service", "notification-service",
            "status",  "UP",
            "totalSent", notificationService.totalSent()
        );
    }

    @GetMapping("/health-summary")
    public Map<String, String> healthSummary() {
        return Map.of("service", "notification-service", "status", "READY");
    }
}
