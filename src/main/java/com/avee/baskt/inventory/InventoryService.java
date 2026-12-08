package com.avee.baskt.inventory;

import com.avee.baskt.common.ConflictException;
import com.avee.baskt.common.NotFoundException;
import com.avee.baskt.common.PageResponse;
import com.avee.baskt.store.StoreService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StoreService storeService;

    public InventoryService(InventoryRepository inventoryRepository, StoreService storeService) {
        this.inventoryRepository = inventoryRepository;
        this.storeService = storeService;
    }

    /**
     * @param callerId the authenticated user's id (from the JWT subject)
     */
    @Transactional
    public InventoryResponse setItem(Long callerId, Long storeId, Long productId, InventoryRequest request) {
        storeService.assertOwnership(callerId, storeId);

        if (request.version() == null) {
            // "No version" means first insert only. If the row already exists,
            // the client must send the version it read, or the update is ambiguous.
            if (inventoryRepository.exists(storeId, productId)) {
                throw new ConflictException("This item already exists; include its current version to update it.");
            }
            inventoryRepository.insertIfAbsent(storeId, productId, request.price(), request.inStock());
            return inventoryRepository.findOne(storeId, productId)
                    .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
        }

        int updated = inventoryRepository.updateWithVersion(
                storeId, productId, request.price(), request.inStock(), request.version());

        if (updated == 0) {
            if (!inventoryRepository.exists(storeId, productId)) {
                throw new NotFoundException("Inventory row not found for product " + productId);
            }
            throw new ConflictException("Version conflict: the item was changed by someone else. Reload and retry.");
        }

        return inventoryRepository.findOne(storeId, productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> list(Long storeId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        int safePage = Math.max(page, 0);
        List<InventoryResponse> content = inventoryRepository.findPage(storeId, safeSize, safePage * safeSize);
        long total = inventoryRepository.countByStore(storeId);
        int totalPages = (int) Math.ceil((double) total / safeSize);
        return new PageResponse<>(content, safePage, safeSize, total, totalPages);
    }
}