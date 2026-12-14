package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatasetServiceTest {

    @Mock
    private DatasetRecordRepository recordRepository;

    @Mock
    private AccessService accessService;

    @InjectMocks
    private DatasetService datasetService;

    private DatasetRecord record;

    @BeforeEach
    void setUp() {

        record = new DatasetRecord();

        record.setId(1L);
        record.setDatasetId("sales2026");
        record.setDimension("North");
        record.setMetricName("Revenue");
        record.setMetricValue(50000.0);
    }

    // Test 1: Retrieve dataset records

    @Test
    void testGetDatasetRecords() {

        when(recordRepository
                .findByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(List.of(record));

        var results = datasetService.getRecordsByDatasetId(
                "sales2026",
                1L
        );

        assertEquals(1, results.size());

        verify(accessService)
                .verifyWorkspaceAccess(1L);
    }

    // Test 2: Empty dataset

    @Test
    void testEmptyDataset() {

        when(recordRepository
                .findByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(List.of());

        var results = datasetService.getRecordsByDatasetId(
                "sales2026",
                1L
        );

        assertTrue(results.isEmpty());
    }

    // Test 3: Count records

    @Test
    void testCountRecords() {

        when(recordRepository
                .countByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(3L);

        long count = datasetService.countRecords(
                "sales2026",
                1L
        );

        assertEquals(3L, count);
    }

    // Test 4: Dataset exists

    @Test
    void testDatasetExists() {

        when(recordRepository
                .existsByDatasetIdAndWorkspaceId(
                        "sales2026", 1L))
                .thenReturn(true);

        assertTrue(
                datasetService.datasetExists(
                        "sales2026",
                        1L
                )
        );
    }

    // Test 5: Dataset does not exist

    @Test
    void testDatasetDoesNotExist() {

        when(recordRepository
                .existsByDatasetIdAndWorkspaceId(
                        "unknown", 1L))
                .thenReturn(false);

        assertFalse(
                datasetService.datasetExists(
                        "unknown",
                        1L
                )
        );
    }

    // Test 6: Unauthorized dataset access

    @Test
    void testUnauthorizedDatasetAccess() {

        doThrow(
                new AccessDeniedException("Access denied")
        ).when(accessService)
                .verifyWorkspaceAccess(2L);

        assertThrows(
                AccessDeniedException.class,
                () -> datasetService.getRecordsByDatasetId(
                        "sales2026",
                        2L
                )
        );

        verifyNoInteractions(recordRepository);
    }

    // Test 7: Unauthorized dataset deletion

    @Test
    void testUnauthorizedDatasetDeletion() {

        doThrow(
                new AccessDeniedException("Access denied")
        ).when(accessService)
                .verifyWorkspaceAccess(2L);

        assertThrows(
                AccessDeniedException.class,
                () -> datasetService.deleteDataset(
                        "sales2026",
                        2L
                )
        );

        verifyNoInteractions(recordRepository);
    }
}