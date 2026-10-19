package mx.udg.cucei.proyectosmodulares.dto;

import java.time.Instant;

public record ReceivedNotificationDto(
        int id,
        String title,
        String content,
        Instant createdAt,
        String senderName
) {}
