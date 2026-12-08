package com.avee.baskt.inventory.upload;

import com.avee.baskt.common.BadRequestException;
import com.avee.baskt.common.NotFoundException;
import com.avee.baskt.inventory.InventoryRepository;
import com.avee.baskt.store.StoreService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UploadService {

    private final CsvParser parser;
    private final UploadJobRepository jobRepository;
    private final InventoryRepository inventoryRepository;
    private final StoreService storeService;

    public UploadService(CsvParser parser, UploadJobRepository jobRepository,
                         InventoryRepository inventoryRepository, StoreService storeService) {
        this.parser = parser;
        this.jobRepository = jobRepository;
        this.inventoryRepository = inventoryRepository;
        this.storeService = storeService;
    }

    @Transactional
    public UploadJob process(long callerId, long storeId, MultipartFile file) {
        storeService.assertOwnership(callerId, storeId);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("CSV file is required");
        }

        List<CsvRow> rows;
        try {
            rows = parser.parse(file.getInputStream());
        } catch (IOException e) {
            throw new BadRequestException("Could not read uploaded file");
        }

        long jobId = jobRepository.create(storeId, callerId, rows.size());

        try {
            // Verify every productId exists before writing anything (all-or-nothing)
            Set<Long> ids = rows.stream().map(CsvRow::productId).collect(Collectors.toSet());
            Set<Long> found = inventoryRepository.findExistingProductIds(ids);
            List<Long> missing = ids.stream().filter(id -> !found.contains(id)).toList();
            if (!missing.isEmpty()) {
                String report = "Unknown productId(s): " + missing;
                jobRepository.markCompleted(jobId, 0, rows.size(), report);
                throw new BadRequestException(report);
            }

            inventoryRepository.upsertBulk(storeId, rows);
            jobRepository.markCompleted(jobId, rows.size(), 0, null);
            return jobRepository.findById(jobId).orElseThrow();
        } catch (BadRequestException e) {
            throw e; // already recorded on the job
        } catch (RuntimeException e) {
            jobRepository.markCompleted(jobId, 0, rows.size(), "Upload failed: " + e.getMessage());
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public UploadJob getJob(long callerId, long jobId) {
        UploadJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new NotFoundException("Upload job not found"));
        if (job.uploaderId() != callerId) {
            throw new com.avee.baskt.common.ForbiddenException("You did not upload this file");
        }
        return job;
    }
}