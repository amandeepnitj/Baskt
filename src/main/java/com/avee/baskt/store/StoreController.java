package com.avee.baskt.store;

import com.avee.baskt.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
public class StoreController {

    private final StoreService service;

    public StoreController(StoreService service) {
        this.service = service;
    }

    @PostMapping("/api/stores")
    @PreAuthorize("hasRole('STORE_OWNER')")
    public ResponseEntity<StoreResponse> create(@AuthenticationPrincipal Jwt jwt,
                                                @Valid @RequestBody StoreRequest req) {
        StoreResponse store = service.create(userId(jwt), req);
        return ResponseEntity.created(URI.create("/api/stores/" + store.id())).body(store);
    }

    @PutMapping("/api/stores/{id}")
    @PreAuthorize("hasRole('STORE_OWNER')")
    public StoreResponse update(@AuthenticationPrincipal Jwt jwt,
                                @PathVariable long id,
                                @Valid @RequestBody StoreRequest req) {
        return service.update(id, userId(jwt), req);
    }

    @GetMapping("/api/stores/{id}")
    public StoreResponse get(@PathVariable long id) {
        return service.get(id);
    }

    @GetMapping("/api/stores/mine")
    @PreAuthorize("hasRole('STORE_OWNER')")
    public List<StoreResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return service.mine(userId(jwt));
    }

    @PatchMapping("/api/admin/stores/{id}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> verify(@PathVariable long id) {
        service.verify(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/stores")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<StoreResponse> unverifiedStores(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.unverified(page, size);
    }

    private long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}