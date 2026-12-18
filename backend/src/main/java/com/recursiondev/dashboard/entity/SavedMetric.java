package com.recursiondev.dashboard.entity;

import com.recursiondev.dashboard.enums.AggregationType;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "saved_metrics",
        indexes = @Index(
                name = "idx_saved_metric_dataset",
                columnList = "dataset_id"
        ))
public class SavedMetric {

    @Id
    @Column(length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dataset_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UploadedDataset dataset;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(
            name = "column_name",
            nullable = false,
            columnDefinition = "text"
    )
    private String column;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AggregationType operation;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected SavedMetric() {
    }

    public SavedMetric(
            UploadedDataset dataset,
            String name,
            String column,
            AggregationType operation
    ) {
        this.id = UUID.randomUUID().toString();
        this.createdAt = Instant.now();

        update(dataset, name, column, operation);
    }

    public void update(
            UploadedDataset dataset,
            String name,
            String column,
            AggregationType operation
    ) {
        this.dataset = dataset;
        this.name = name;
        this.column = column;
        this.operation = operation;
        this.updatedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public UploadedDataset getDataset() {
        return dataset;
    }

    public String getName() {
        return name;
    }

    public String getColumn() {
        return column;
    }

    public AggregationType getOperation() {
        return operation;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}