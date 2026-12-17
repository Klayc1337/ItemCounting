package org.example.itemcounting.jms;

import lombok.extern.slf4j.Slf4j;
import org.example.itemcounting.entity.OutboxEvent;
import org.example.itemcounting.repository.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
@Slf4j
@Component
@ConditionalOnProperty(name = "replenishment.jms.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxScheduler {

    private final OutboxEventRepository outboxEventRepository;
    private final JmsTemplate jmsTemplate;

    public OutboxScheduler(OutboxEventRepository outboxEventRepository, JmsTemplate jmsTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.jmsTemplate = jmsTemplate;
    }

    @Value("${replenishment.request-queue}")
    private String requestQueue;

    @Scheduled(fixedDelayString = "${replenishment.request-time}")
    public void processOutbox() {
        List<OutboxEvent> events = outboxEventRepository.findBySentAtIsNullOrderByCreatedAtAsc();

        for (OutboxEvent event : events) {
            try {
                jmsTemplate.convertAndSend(requestQueue, event.getJsonEvent());
                event.setSentAt(LocalDateTime.now());
                outboxEventRepository.save(event);
                log.info("сохранено в БД и отправлено");
            } catch (Exception e) {
                log.error("ошибка отправки outbox-события id={}: {}", event.getId(), e.getMessage());
            }
        }
    }
}
