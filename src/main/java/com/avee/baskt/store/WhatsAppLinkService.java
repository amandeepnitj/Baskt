package com.avee.baskt.store;

import com.avee.baskt.common.BadRequestException;
import com.avee.baskt.common.NotFoundException;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class WhatsAppLinkService {

    private final StoreService storeService;

    public WhatsAppLinkService(StoreService storeService) {
        this.storeService = storeService;
    }

    public WhatsAppLinkResponse createLink(long storeId) {
        StoreResponse store = storeService.get(storeId);

        String phone = store.phone();
        if (phone == null || phone.isBlank()) {
            throw new BadRequestException("Store has no phone number configured");
        }

        // wa.me requires digits only, no +, spaces, or dashes
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() < 8 || digits.length() > 15) {
            throw new BadRequestException("Store phone number is not valid for WhatsApp");
        }

        String message = "Hi " + store.name()
                + ", I'm interested in items from your store on Baskt.";
        String encoded = URLEncoder.encode(message, StandardCharsets.UTF_8);

        String url = "https://wa.me/" + digits + "?text=" + encoded;
        return new WhatsAppLinkResponse(storeId, store.name(), url);
    }
}