package com.avee.baskt.inventory;

import com.avee.baskt.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stores/{storeId}/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PutMapping("/{productId}")
    @PreAuthorize("hasRole('STORE_OWNER')")
    public InventoryResponse setItem(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable Long storeId,
                                     @PathVariable Long productId,
                                     @Valid @RequestBody InventoryRequest request) {
        return inventoryService.setItem(Long.valueOf(jwt.getSubject()), storeId, productId, request);
    }

    @GetMapping
    public PageResponse<InventoryResponse> list(@PathVariable Long storeId,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return inventoryService.list(storeId, page, size);
    }
}