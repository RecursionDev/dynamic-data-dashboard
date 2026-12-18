
package com.recursiondev.dashboard.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "uploaded_datasets")
public class UploadedDataset {

    @Id
    @Column(length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workspace_id", nullable = false)
    private Workspace workspace;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false)
    private long size;

    @Column(nullable = false)
    private Instant uploadedAt;

    @Column(
            name = "headers_json",
            nullable = false,
            columnDefinition = "text"
    )
    private String headersJson;

    @ElementCollection
    @CollectionTable(
            name = "uploaded_dataset_rows",
            joinColumns = @JoinColumn(name = "dataset_id")
    )
    @OrderColumn(name = "row_index")
    @Column(
            name = "row_json",
            nullable = false,
            columnDefinition = "text"
    )
    private List<String> rowsJson = new ArrayList<>();

    protected UploadedDataset() {
    }

    public UploadedDataset(
            Workspace workspace,
            String name,
            long size,
            String headersJson,
            List<String> rowsJson
    ) {
        this.id = UUID.randomUUID().toString();
        this.workspace = workspace;
        this.name = name;
        this.size = size;
        this.uploadedAt = Instant.now();
        this.headersJson = headersJson;
        this.rowsJson.addAll(rowsJson);
    }

    public String getId() {
        return id;
    }

    public Workspace getWorkspace() {
        return workspace;
    }

    public String getName() {
        return name;
    }

    public long getSize() {
        return size;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public String getHeadersJson() {
        return headersJson;
    }

    public List<String> getRowsJson() {
        return rowsJson;
    }
}
