package com.avee.baskt.store;

import com.avee.baskt.common.ForbiddenException;
import com.avee.baskt.common.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StoreService {

    private final StoreRepository stores;

    public StoreService(StoreRepository stores) {
        this.stores = stores;
    }

    public StoreResponse create(long ownerId, StoreRequest req) {
        long id = stores.create(ownerId, req);
        return get(id);
    }

    public StoreResponse update(long storeId, long callerId, StoreRequest req) {
        assertOwnership(callerId, storeId);
        stores.update(storeId, req);
        return get(storeId);
    }

    /**
     * Throws NotFoundException (404) if the store doesn't exist,
     * ForbiddenException (403) if the caller isn't its owner.
     */
    public void assertOwnership(long callerId, long storeId) {
        StoreResponse existing = get(storeId);
        if (existing.ownerId() != callerId) {
            throw new ForbiddenException("You do not own this store");
        }
    }

    public StoreResponse get(long id) {
        return stores.findById(id).orElseThrow(() -> new NotFoundException("Store not found"));
    }

    public List<StoreResponse> mine(long ownerId) {
        return stores.findByOwner(ownerId);
    }

    public void verify(long id) {
        if (stores.markVerified(id) == 0) {
            throw new NotFoundException("Store not found");
        }
    }
}