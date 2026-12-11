package com.avee.baskt.notification;

import com.avee.baskt.common.BadRequestException;
import com.avee.baskt.common.ConflictException;
import com.avee.baskt.store.StoreService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InquiryService {

    private final InquiryRepository inquiryRepository;
    private final StoreService storeService;
    private final ApplicationEventPublisher eventPublisher;

    public InquiryService(InquiryRepository inquiryRepository, StoreService storeService,
                          ApplicationEventPublisher eventPublisher) {
        this.inquiryRepository = inquiryRepository;
        this.storeService = storeService;
        this.eventPublisher = eventPublisher;
    }

    public record CreateInquiryRequest(long storeId, String items, String idempotencyKey) {}

    @Transactional
    public Inquiry create(long customerId, CreateInquiryRequest request) {
        if (request.items() == null || request.items().isBlank()) {
            throw new BadRequestException("items is required");
        }
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw new BadRequestException("idempotencyKey is required");
        }

        // 404 if store doesn't exist
        storeService.get(request.storeId());

        // Idempotency: return the existing inquiry if the key was already used
        var existing = inquiryRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            throw new ConflictException("Inquiry already submitted with this idempotency key");
        }

        long id = inquiryRepository.create(customerId, request.storeId(), request.items(), request.idempotencyKey());
        Inquiry inquiry = inquiryRepository.findById(id).orElseThrow();

        // Published to RabbitMQ only after the transaction commits
        eventPublisher.publishEvent(new InquiryCreatedEvent(id));
        return inquiry;
    }
}