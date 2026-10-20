package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.ReceivedNotificationDto;
import mx.udg.cucei.proyectosmodulares.dto.SentNotificationDto;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.Notification;

public class NotificationMapper {
    public static SentNotificationDto notificationToSentNotificationDto(Notification notification, int receiversCount) {
        return new SentNotificationDto(
                notification.getId(),
                notification.getTitle(),
                notification.getContent(),
                notification.getCreatedAt(),
                fullName(notification.getSender()),
                receiversCount
        );
    }

    public static ReceivedNotificationDto notificationToReceivedNotificationDto(Notification notification) {
        return new ReceivedNotificationDto(
                notification.getId(),
                notification.getTitle(),
                notification.getContent(),
                notification.getCreatedAt(),
                fullName(notification.getSender())
        );
    }

    // System notifications have no sender
    private static final String SYSTEM_SENDER_NAME = "Proyectos Modulares CUCEI";

    private static String fullName(Account account) {
        if (account == null) return SYSTEM_SENDER_NAME;
        String lastname = account.getLastname() == null ? "" : " " + account.getLastname();
        return (account.getName() == null ? "" : account.getName()) + lastname;
    }
}
