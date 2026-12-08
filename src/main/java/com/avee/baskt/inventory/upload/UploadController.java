package com.avee.baskt.inventory.upload;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;

@RestController
@RequestMapping("/api")
public class UploadController {

    private final UploadService uploadService;

    public UploadController(UploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping("/stores/{storeId}/inventory/upload")
    @PreAuthorize("hasRole('STORE_OWNER')")
    public ResponseEntity<UploadJob> upload(@AuthenticationPrincipal Jwt jwt,
                                            @PathVariable long storeId,
                                            @RequestParam("file") MultipartFile file) {
        UploadJob job = uploadService.process(Long.valueOf(jwt.getSubject()), storeId, file);
        return ResponseEntity.created(URI.create("/api/uploads/" + job.id())).body(job);
    }

    @GetMapping("/uploads/{id}")
    public UploadJob get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return uploadService.getJob(Long.valueOf(jwt.getSubject()), id);
    }
}