package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateNotificationDto;
import mx.udg.cucei.proyectosmodulares.dto.ReceivedNotificationDto;
import mx.udg.cucei.proyectosmodulares.dto.SentNotificationDto;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotAvailableException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.integration.push.ExpoPushService;
import mx.udg.cucei.proyectosmodulares.mapper.NotificationMapper;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.Notification;
import mx.udg.cucei.proyectosmodulares.model.NotificationReceiver;
import mx.udg.cucei.proyectosmodulares.model.Project;
import mx.udg.cucei.proyectosmodulares.model.ProjectMember;
import mx.udg.cucei.proyectosmodulares.model.PushToken;
import mx.udg.cucei.proyectosmodulares.repository.AccountRepository;
import mx.udg.cucei.proyectosmodulares.repository.NotificationReceiverRepository;
import mx.udg.cucei.proyectosmodulares.repository.NotificationRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectRepository;
import mx.udg.cucei.proyectosmodulares.repository.PushTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;

@Service
@RequiredArgsConstructor
public class NotificationService {
    // notifications.content is VARCHAR(500)
    private static final int MAX_CONTENT_LENGTH = 500;

    private final NotificationRepository notificationRepository;
    private final NotificationReceiverRepository notificationReceiverRepository;
    private final AccountRepository accountRepository;
    private final PushTokenRepository pushTokenRepository;
    private final ProjectRepository projectRepository;
    private final ExpoPushService expoPushService;

    // ADMIN-only: every notification sent (only ADMINs can send), newest first
    @Transactional(readOnly = true)
    public List<SentNotificationDto> getSentNotifications() {
        return notificationRepository.findBySenderIsNotNullOrderByCreatedAtDesc().stream()
                .map(notification -> NotificationMapper.notificationToSentNotificationDto(
                        notification,
                        notification.getReceivers() == null ? 0 : notification.getReceivers().size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReceivedNotificationDto> getReceivedNotifications(String accountId) {
        return notificationReceiverRepository.findByReceiverIdOrderByNotificationCreatedAtDesc(accountId).stream()
                .map(receiver -> NotificationMapper.notificationToReceivedNotificationDto(receiver.getNotification()))
                .toList();
    }

    /**
     * ADMIN-only. Receivers are every account with one of the roles, the given accounts, and the
     * members and advisor of the given projects, each once; ADMINs can't be receivers (they see
     * every sent notification; a project's ADMIN advisor is skipped) and the sender never
     * receives their own. The push goes out once the notification is committed.
     */
    @Transactional
    public SentNotificationDto sendNotification(CreateNotificationDto notificationDto, String senderId) {
        Account sender = accountRepository.findById(senderId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + senderId + " not found"));

        List<String> roles = notificationDto.roles() == null ? List.of() : notificationDto.roles();
        Set<String> receiverIds = notificationDto.receiverIds() == null ? Set.of() : new HashSet<>(notificationDto.receiverIds());
        Set<Integer> projectIds = notificationDto.projectIds() == null ? Set.of() : new HashSet<>(notificationDto.projectIds());
        if (roles.isEmpty() && receiverIds.isEmpty() && projectIds.isEmpty()) {
            throw new BadRequestException("Select at least one role, account or project");
        }

        Map<String, Account> receivers = new LinkedHashMap<>();
        if (!roles.isEmpty()) {
            accountRepository.findByRoleIn(roles).forEach(account -> receivers.put(account.getId(), account));
        }
        if (!receiverIds.isEmpty()) {
            List<Account> accounts = new ArrayList<>();
            accountRepository.findAllById(receiverIds).forEach(accounts::add);
            if (accounts.size() != receiverIds.size()) {
                throw new ResourceNotFoundException("One or more receiver accounts weren't found");
            }
            if (accounts.stream().anyMatch(account -> "ADMIN".equals(account.getRole()))) {
                throw new BadRequestException("ADMIN accounts can't receive notifications");
            }
            accounts.forEach(account -> receivers.put(account.getId(), account));
        }
        if (!projectIds.isEmpty()) {
            List<Project> projects = new ArrayList<>();
            projectRepository.findAllById(projectIds).forEach(projects::add);
            if (projects.size() != projectIds.size()) {
                throw new ResourceNotFoundException("One or more projects weren't found");
            }
            for (Project project : projects) {
                if (project.getMembers() != null) {
                    project.getMembers().stream()
                            .map(ProjectMember::getMember)
                            .forEach(member -> receivers.put(member.getId(), member));
                }
                Account advisor = project.getAdvisor();
                if (advisor != null && !"ADMIN".equals(advisor.getRole())) {
                    receivers.put(advisor.getId(), advisor);
                }
            }
        }
        receivers.remove(senderId);

        if (receivers.isEmpty()) {
            throw new ResourceNotAvailableException("There are no accounts to notify");
        }

        Notification notification = createAndPush(sender, notificationDto.title().trim(), notificationDto.content().trim(), receivers.values());
        return NotificationMapper.notificationToSentNotificationDto(notification, receivers.size());
    }

    /**
     * A system notification (no sender) about a project or account event, sent to each account
     * once. Joins the caller's transaction, so the push only goes out if the event is committed.
     */
    @Transactional
    public void notifyAccounts(Collection<Account> accounts, String title, String content) {
        Map<String, Account> receivers = new LinkedHashMap<>();
        accounts.stream()
                .filter(Objects::nonNull)
                .forEach(account -> receivers.put(account.getId(), account));
        if (receivers.isEmpty()) return;

        String trimmedContent = content.length() > MAX_CONTENT_LENGTH ? content.substring(0, MAX_CONTENT_LENGTH) : content;
        createAndPush(null, title, trimmedContent, receivers.values());
    }

    // Saves the notification and its receiver rows, and pushes it to their devices after the commit
    private Notification createAndPush(Account sender, String title, String content, Collection<Account> receivers) {
        Notification notification = new Notification();
        notification.setTitle(title);
        notification.setContent(content);
        notification.setSender(sender);
        notificationRepository.save(notification);

        List<NotificationReceiver> receiverRows = receivers.stream().map(account -> {
            NotificationReceiver receiver = new NotificationReceiver();
            receiver.setNotification(notification);
            receiver.setReceiver(account);
            return receiver;
        }).toList();
        notificationReceiverRepository.saveAll(receiverRows);

        List<String> receiverIds = receivers.stream().map(Account::getId).toList();
        List<String> tokens = pushTokenRepository.findByAccountIdIn(receiverIds).stream()
                .map(PushToken::getToken)
                .toList();
        // After the commit, so a rollback never pushes a notification that doesn't exist
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                expoPushService.send(tokens, notification.getTitle(), notification.getContent(),
                        Map.of("notificationId", notification.getId()));
            }
        });

        return notification;
    }
}
