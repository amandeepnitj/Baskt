package com.avee.baskt.catalog;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/products/{id}")
public class ProductImageController {

    private final ProductImageService imageService;

    public ProductImageController(ProductImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping("/image-url")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductImageService.ImageUrlResponse> uploadUrl(
            @PathVariable long id,
            @RequestParam String contentType) {
        var response = imageService.createUploadUrl(id, contentType);
        return ResponseEntity.accepted().body(response);
    }

    @PatchMapping("/image")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse attach(@PathVariable long id, @RequestBody AttachImageRequest req) {
        return imageService.attachImage(id, req.imageKey());
    }

    public record AttachImageRequest(String imageKey) {}
}