package mx.udg.cucei.proyectosmodulares.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateNotificationDto;
import mx.udg.cucei.proyectosmodulares.dto.ReceivedNotificationDto;
import mx.udg.cucei.proyectosmodulares.dto.SentNotificationDto;
import mx.udg.cucei.proyectosmodulares.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<SentNotificationDto> getSentNotifications() {
        return notificationService.getSentNotifications();
    }

    @GetMapping("received")
    public List<ReceivedNotificationDto> getReceivedNotifications(@AuthenticationPrincipal Jwt jwt) {
        return notificationService.getReceivedNotifications(jwt.getSubject());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SentNotificationDto sendNotification(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateNotificationDto notificationDto) {
        return notificationService.sendNotification(notificationDto, jwt.getSubject());
    }
}
