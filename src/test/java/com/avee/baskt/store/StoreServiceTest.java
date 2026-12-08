package com.avee.baskt.store;

import com.avee.baskt.common.ForbiddenException;
import com.avee.baskt.common.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreServiceTest {

    @Mock StoreRepository stores;
    @InjectMocks StoreService service;

    private static final StoreRequest REQUEST = new StoreRequest(
            "Sharma Kirana", "+91 98765 43210", "12 Market Road",
            new BigDecimal("28.6139"), new BigDecimal("77.2090"));

    private static StoreResponse storeOwnedBy(long ownerId) {
        return new StoreResponse(1L, ownerId, "Sharma Kirana", "+91 98765 43210",
                "12 Market Road", 28.6139, 77.2090, false);
    }

    @Test
    void update_byNonOwner_throwsForbiddenAndWritesNothing() {
        when(stores.findById(1L)).thenReturn(Optional.of(storeOwnedBy(10L)));

        assertThatThrownBy(() -> service.update(1L, 99L, REQUEST))
                .isInstanceOf(ForbiddenException.class);

        verify(stores, never()).update(anyLong(), any());
    }

    @Test
    void update_byOwner_updatesAndReturnsStore() {
        when(stores.findById(1L)).thenReturn(Optional.of(storeOwnedBy(10L)));

        StoreResponse result = service.update(1L, 10L, REQUEST);

        verify(stores).update(1L, REQUEST);
        assertThat(result.ownerId()).isEqualTo(10L);
    }

    @Test
    void get_missingStore_throwsNotFound() {
        when(stores.findById(9999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(9999L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void verify_missingStore_throwsNotFound() {
        when(stores.markVerified(9999L)).thenReturn(0);

        assertThatThrownBy(() -> service.verify(9999L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void create_usesCallerAsOwner() {
        when(stores.create(10L, REQUEST)).thenReturn(1L);
        when(stores.findById(1L)).thenReturn(Optional.of(storeOwnedBy(10L)));

        StoreResponse result = service.create(10L, REQUEST);

        assertThat(result.ownerId()).isEqualTo(10L);
        assertThat(result.verified()).isFalse();
    }
}