package dev.lumenmp.backend.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private static final String CHANNEL_PREFIX = "events:";

    private static final Duration TIMEOUT = Duration.ofSeconds(1);

    private final ReactiveStringRedisTemplate redis;

    public Mono<Void> publish(final EventType type, final String subject) {
        return this.redis
                .convertAndSend(CHANNEL_PREFIX + type.getValue(), subject)
                .timeout(TIMEOUT)
                .onErrorResume(exception -> {
                    log.warn("Could not publish {} for {}", type.getValue(), subject, exception);
                    return Mono.empty();
                })
                .then();
    }
}
