package mx.udg.cucei.proyectosmodulares.integration.push;

import lombok.extern.slf4j.Slf4j;
import mx.udg.cucei.proyectosmodulares.repository.PushTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sends push notifications through Expo's push service, which forwards them to FCM (Android) and
 * APNs (iOS) with the credentials uploaded to EAS, so the backend holds no Firebase/Apple keys.
 */
@Service
@Slf4j
public class ExpoPushService {
    private static final String SEND_URL = "https://exp.host/--/api/v2/push/send";
    // Expo accepts up to 100 messages per request
    private static final int BATCH_SIZE = 100;
    // Matches "defaultChannel" in the app's expo-notifications config
    private static final String ANDROID_CHANNEL_ID = "default";

    private final RestClient restClient;
    private final PushTokenRepository pushTokenRepository;

    public ExpoPushService(
            PushTokenRepository pushTokenRepository,
            // Only needed once "Enhanced push security" is turned on for the Expo project
            @Value("${app.expo.access-token:}") String accessToken
    ) {
        this.pushTokenRepository = pushTokenRepository;
        this.restClient = RestClient.builder()
                .defaultHeaders(headers -> {
                    headers.setAccept(List.of(MediaType.APPLICATION_JSON));
                    if (!accessToken.isBlank()) {
                        headers.set(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
                    }
                })
                .build();
    }

    /**
     * Best-effort and asynchronous: failures are only logged. Tokens Expo reports as
     * DeviceNotRegistered (app uninstalled, data cleared...) are deleted.
     */
    @Async
    public void send(List<String> tokens, String title, String body, Map<String, Object> data) {
        if (tokens.isEmpty()) return;

        List<String> deadTokens = new ArrayList<>();
        for (int start = 0; start < tokens.size(); start += BATCH_SIZE) {
            List<String> batch = tokens.subList(start, Math.min(start + BATCH_SIZE, tokens.size()));
            List<ExpoMessage> messages = batch.stream()
                    .map(token -> new ExpoMessage(token, title, body, "default", ANDROID_CHANNEL_ID, data))
                    .toList();

            try {
                ExpoSendResponse response = restClient.post()
                        .uri(SEND_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(messages)
                        .retrieve()
                        .body(ExpoSendResponse.class);

                if (response == null || response.data() == null) continue;

                // Tickets come back in the same order as the messages
                for (int i = 0; i < response.data().size() && i < batch.size(); i++) {
                    ExpoTicket ticket = response.data().get(i);
                    if (!"error".equals(ticket.status())) continue;

                    String error = ticket.details() == null ? null : ticket.details().error();
                    if ("DeviceNotRegistered".equals(error)) {
                        deadTokens.add(batch.get(i));
                    }
                    else {
                        log.warn("Expo push failed for a token: {} ({})", ticket.message(), error);
                    }
                }
            }
            catch (RestClientException e) {
                log.error("Sending {} push notifications through Expo failed", batch.size(), e);
            }
        }

        if (!deadTokens.isEmpty()) {
            pushTokenRepository.deleteByTokenIn(deadTokens);
        }
    }

    record ExpoMessage(String to, String title, String body, String sound, String channelId, Map<String, Object> data) {}

    record ExpoSendResponse(List<ExpoTicket> data) {}

    record ExpoTicket(String status, String id, String message, ExpoTicketDetails details) {}

    record ExpoTicketDetails(String error) {}
}
