package com.avee.baskt.notification;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

@Configuration
public class RabbitConfig {

    public static final String INQUIRY_EXCHANGE = "baskt.inquiry.exchange";
    public static final String INQUIRY_QUEUE = "baskt.inquiry.queue";
    public static final String INQUIRY_ROUTING_KEY = "inquiry.created";
    public static final String INQUIRY_DLX = "baskt.inquiry.dlx";
    public static final String INQUIRY_DLQ = "baskt.inquiry.dlq";

    @Bean
    public DirectExchange inquiryExchange() {
        return new DirectExchange(INQUIRY_EXCHANGE);
    }

    @Bean
    public Queue inquiryQueue() {
        return QueueBuilder.durable(INQUIRY_QUEUE)
                .deadLetterExchange(INQUIRY_DLX)
                .deadLetterRoutingKey(INQUIRY_DLQ)
                .build();
    }
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public Binding inquiryBinding() {
        return BindingBuilder.bind(inquiryQueue()).to(inquiryExchange()).with(INQUIRY_ROUTING_KEY);
    }

    @Bean
    public DirectExchange inquiryDlx() {
        return new DirectExchange(INQUIRY_DLX);
    }

    @Bean
    public Queue inquiryDlq() {
        return QueueBuilder.durable(INQUIRY_DLQ).build();
    }

    @Bean
    public Binding inquiryDlqBinding() {
        return BindingBuilder.bind(inquiryDlq()).to(inquiryDlx()).with(INQUIRY_DLQ);
    }
}