package com.avee.baskt.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class InquiryConsumer {

    private static final Logger log = LoggerFactory.getLogger(InquiryConsumer.class);
    private final InquiryRepository inquiryRepository;

    public InquiryConsumer(InquiryRepository inquiryRepository) {
        this.inquiryRepository = inquiryRepository;
    }

    @RabbitListener(queues = RabbitConfig.INQUIRY_QUEUE)
    public void handle(InquiryCreatedEvent event) {
        Inquiry inquiry = inquiryRepository.findById(event.inquiryId())
                .orElseThrow(() -> new IllegalStateException("Inquiry not found: " + event.inquiryId()));

        // Idempotency: if already NOTIFIED, acknowledge and skip
        if ("NOTIFIED".equals(inquiry.status())) {
            log.info("Inquiry {} already notified, skipping", inquiry.id());
            return;
        }

        // Session 3 will send the email here. For now, log and mark notified.
        log.info("Processing inquiry {} for store {}", inquiry.id(), inquiry.storeId());

        inquiryRepository.markNotified(inquiry.id());
    }
}