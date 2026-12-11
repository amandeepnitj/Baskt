package com.avee.baskt.store;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stores/{storeId}/whatsapp-link")
public class WhatsAppLinkController {

    private final WhatsAppLinkService whatsAppLinkService;

    public WhatsAppLinkController(WhatsAppLinkService whatsAppLinkService) {
        this.whatsAppLinkService = whatsAppLinkService;
    }

    @GetMapping
    public WhatsAppLinkResponse getLink(@PathVariable long storeId) {
        return whatsAppLinkService.createLink(storeId);
    }
}