package com.avee.baskt.notification;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class InquiryProducer {

    private final RabbitTemplate rabbitTemplate;

    public InquiryProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onInquiryCreated(InquiryCreatedEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.INQUIRY_EXCHANGE,
                RabbitConfig.INQUIRY_ROUTING_KEY,
                event);
    }
}