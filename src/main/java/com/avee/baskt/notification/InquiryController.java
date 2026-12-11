package com.avee.baskt.notification;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/inquiries")
public class InquiryController {

    private final InquiryService inquiryService;

    public InquiryController(InquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    @PostMapping
    public ResponseEntity<Inquiry> create(@AuthenticationPrincipal Jwt jwt,
                                          @RequestBody InquiryService.CreateInquiryRequest request) {
        Inquiry inquiry = inquiryService.create(Long.valueOf(jwt.getSubject()), request);
        return ResponseEntity.created(URI.create("/api/inquiries/" + inquiry.id())).body(inquiry);
    }
}