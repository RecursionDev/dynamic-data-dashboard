
package com.recursiondev.dashboard.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.recursiondev.dashboard.dto.response.UploadedDatasetResponse;
import com.recursiondev.dashboard.entity.UploadedDataset;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.exception.ResourceNotFoundException;
import com.recursiondev.dashboard.repository.UploadedDatasetRepository;
import com.recursiondev.dashboard.util.CsvTableParser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.util.List;

@Service
@Transactional
public class UploadedDatasetService {

    private static final long MAX_BYTES =
            10L * 1024 * 1024;

    private static final TypeReference<List<String>>
            STRING_LIST = new TypeReference<>() {};

    private final UploadedDatasetRepository repository;
    private final AccessService accessService;
    private final ObjectMapper mapper;

    public UploadedDatasetService(
            UploadedDatasetRepository repository,
            AccessService accessService,
            ObjectMapper mapper
    ) {
        this.repository = repository;
        this.accessService = accessService;
        this.mapper = mapper;
    }

    public UploadedDatasetResponse upload(
            Long workspaceId,
            MultipartFile file
    ) {

        Workspace workspace =
                accessService.verifyWorkspaceAccess(
                        workspaceId
                );

        if (file.isEmpty()
                || file.getSize() > MAX_BYTES) {

            throw new IllegalArgumentException(
                    "Select a CSV file of at most 10 MB"
            );
        }

        String name = file.getOriginalFilename();

        name = name == null
                ? ""
                : name.replace('\\', '/');

        name = name.substring(
                name.lastIndexOf('/') + 1
        );

        if (!name.toLowerCase(java.util.Locale.ROOT)
                .endsWith(".csv")
                || name.length() > 255) {

            throw new IllegalArgumentException(
                    "Select a valid CSV file"
            );
        }

        CsvTableParser.Table parsed;

        try {

            String content = StandardCharsets.UTF_8
                    .newDecoder()
                    .decode(ByteBuffer.wrap(file.getBytes()))
                    .toString();

            parsed = CsvTableParser.parse(content);

        } catch (CharacterCodingException ex) {

            throw new IllegalArgumentException(
                    "CSV must use UTF-8 encoding"
            );

        } catch (IOException ex) {

            throw new IllegalArgumentException(
                    "Unable to read CSV file"
            );
        }

        UploadedDataset dataset = new UploadedDataset(
                workspace,
                name,
                file.getSize(),
                json(parsed.headers()),
                parsed.rows()
                        .stream()
                        .map(this::json)
                        .toList()
        );

        return response(
                repository.saveAndFlush(dataset)
        );
    }

    @Transactional(readOnly = true)
    public List<UploadedDatasetResponse> list(
            Long workspaceId
    ) {

        accessService.verifyWorkspaceAccess(workspaceId);

        return repository
                .findByWorkspace_IdOrderByUploadedAtDesc(
                        workspaceId
                )
                .stream()
                .map(this::response)
                .toList();
    }

    @Transactional(readOnly = true)
    public UploadedDatasetResponse get(
            Long workspaceId,
            String id
    ) {
        return response(find(workspaceId, id));
    }

    public void delete(
            Long workspaceId,
            String id
    ) {

        repository.delete(find(workspaceId, id));
        repository.flush();
    }

    private UploadedDataset find(
            Long workspaceId,
            String id
    ) {

        accessService.verifyWorkspaceAccess(workspaceId);

        return repository
                .findByIdAndWorkspace_Id(id, workspaceId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Uploaded dataset not found"
                        )
                );
    }

    private UploadedDatasetResponse response(
            UploadedDataset dataset
    ) {

        return new UploadedDatasetResponse(
                dataset.getId(),
                dataset.getWorkspace().getId(),
                dataset.getName(),
                dataset.getSize(),
                dataset.getUploadedAt(),
                strings(dataset.getHeadersJson()),
                dataset.getRowsJson()
                        .stream()
                        .map(this::strings)
                        .toList()
        );
    }

    private String json(List<String> values) {

        try {
            return mapper.writeValueAsString(values);

        } catch (JsonProcessingException ex) {

            throw new IllegalStateException(
                    "Unable to encode CSV row", ex
            );
        }
    }

    private List<String> strings(String value) {

        try {
            return mapper.readValue(value, STRING_LIST);

        } catch (JsonProcessingException ex) {

            throw new IllegalStateException(
                    "Unable to decode stored CSV row", ex
            );
        }
    }
}
