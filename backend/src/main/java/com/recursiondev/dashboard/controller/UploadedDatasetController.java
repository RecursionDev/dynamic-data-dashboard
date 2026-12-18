
package com.recursiondev.dashboard.controller;

import com.recursiondev.dashboard.dto.response.UploadedDatasetResponse;
import com.recursiondev.dashboard.service.UploadedDatasetService;

import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/workspaces/{workspaceId}/uploads")
@PreAuthorize("hasAnyRole('USER','ADMIN')")
public class UploadedDatasetController {

    private final UploadedDatasetService service;

    public UploadedDatasetController(
            UploadedDatasetService service
    ) {
        this.service = service;
    }

    @PostMapping(
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public UploadedDatasetResponse upload(
            @PathVariable @Positive Long workspaceId,
            @RequestParam("file") MultipartFile file
    ) {

        return service.upload(workspaceId, file);
    }

    @GetMapping
    public List<UploadedDatasetResponse> list(
            @PathVariable @Positive Long workspaceId
    ) {

        return service.list(workspaceId);
    }

    @GetMapping("/{id}")
    public UploadedDatasetResponse get(
            @PathVariable @Positive Long workspaceId,
            @PathVariable String id
    ) {

        return service.get(workspaceId, id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable @Positive Long workspaceId,
            @PathVariable String id
    ) {

        service.delete(workspaceId, id);
    }
}
