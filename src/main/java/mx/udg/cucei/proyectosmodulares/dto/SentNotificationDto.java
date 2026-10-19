package mx.udg.cucei.proyectosmodulares.dto;

import java.time.Instant;

public record SentNotificationDto(
        int id,
        String title,
        String content,
        Instant createdAt,
        String senderName,
        int receiversCount
) {}
