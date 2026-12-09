package com.avee.baskt.catalog;

import com.avee.baskt.common.BadRequestException;
import com.avee.baskt.common.NotFoundException;
import com.avee.baskt.storage.StorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class ProductImageService {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/png", "image/webp");

    private final ProductRepository productRepository;
    private final StorageService storageService;

    public ProductImageService(ProductRepository productRepository, StorageService storageService) {
        this.productRepository = productRepository;
        this.storageService = storageService;
    }

    public record ImageUrlResponse(String uploadUrl, String imageKey, int expiresInSeconds) {}

    @Transactional(readOnly = true)
    public ImageUrlResponse createUploadUrl(long productId, String contentType) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found"));
        if (contentType == null || !ALLOWED.contains(contentType)) {
            throw new BadRequestException("contentType must be one of: image/jpeg, image/png, image/webp");
        }
        StorageService.PresignedUpload up = storageService.presignPut("products/" + productId, contentType);
        return new ImageUrlResponse(up.uploadUrl(), up.objectKey(), 300);
    }

    @Transactional
    public ProductResponse attachImage(long productId, String imageKey) {
        if (imageKey == null || imageKey.isBlank()) {
            throw new BadRequestException("imageKey is required");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found"));
        String old = product.getImageKey();
        product.setImageKey(imageKey);
        // Optionally delete the old object; best-effort, don't fail the request
        if (old != null && !old.equals(imageKey)) {
            try { storageService.delete(old); } catch (RuntimeException ignored) { }
        }
        return ProductResponse.from(product);
    }
}