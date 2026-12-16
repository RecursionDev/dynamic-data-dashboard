package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.dto.request.DatasetRecordRequest;
import com.recursiondev.dashboard.dto.response.DatasetRecordResponse;
import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import com.recursiondev.dashboard.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatasetServiceTest {

    private static final String EMAIL = "owner@example.com";

    @Mock
    private DatasetRecordRepository recordRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DatasetService datasetService;

    private User owner() {
        return new User(1L, "Owner", "owner", EMAIL, "encoded-password", null);
    }

    @Test
    @DisplayName("createRecord assigns authenticated user as owner")
    void testCreateRecord() {
        User owner = owner();
        DatasetRecordRequest request =
                new DatasetRecordRequest("ds-1", "Books", "revenue", 50.0);
        DatasetRecord savedEntity =
                new DatasetRecord(1L, "ds-1", "Books", "revenue", 50.0, null, null);

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(recordRepository.save(any(DatasetRecord.class))).thenReturn(savedEntity);

        DatasetRecordResponse response = datasetService.createRecord(request, EMAIL);

        ArgumentCaptor<DatasetRecord> captor = ArgumentCaptor.forClass(DatasetRecord.class);
        verify(recordRepository).save(captor.capture());

        assertSame(owner, captor.getValue().getOwner());
        assertEquals(1L, response.getId());
        assertEquals("ds-1", response.getDatasetId());
        assertEquals("Books", response.getDimension());
        assertEquals(50.0, response.getMetricValue());
    }

    @Test
    @DisplayName("createRecord rejects an unknown authenticated user")
    void testCreateRecordUnknownUser() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () ->
                datasetService.createRecord(
                        new DatasetRecordRequest("ds-1", "Books", "revenue", 50.0),
                        EMAIL));

        verify(recordRepository, never()).save(any());
    }

    @Test
    @DisplayName("createRecordsBulk assigns the same owner to every record")
    void testCreateRecordsBulk() {
        User owner = owner();
        List<DatasetRecordRequest> requests = List.of(
                new DatasetRecordRequest("ds-1", "A", "val", 10.0),
                new DatasetRecordRequest("ds-1", "B", "val", 20.0)
        );

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(recordRepository.saveAll(anyList())).thenAnswer(invocation ->
                invocation.getArgument(0));

        List<DatasetRecordResponse> responses =
                datasetService.createRecordsBulk(requests, EMAIL);

        ArgumentCaptor<List<DatasetRecord>> captor = ArgumentCaptor.forClass(List.class);
        verify(recordRepository).saveAll(captor.capture());

        assertEquals(2, responses.size());
        assertEquals(2, captor.getValue().size());
        assertTrue(captor.getValue().stream().allMatch(record -> record.getOwner() == owner));
    }

    @Test
    @DisplayName("getRecordsByDatasetId uses owner-scoped repository query")
    void testGetRecordsByDatasetId() {
        when(recordRepository.findByDatasetIdAndOwner_Email("ds-1", EMAIL))
                .thenReturn(List.of(
                        new DatasetRecord(1L, "ds-1", "A", "val", 10.0, null, null)
                ));

        List<DatasetRecordResponse> responses =
                datasetService.getRecordsByDatasetId("ds-1", EMAIL);

        assertEquals(1, responses.size());
        assertEquals("ds-1", responses.get(0).getDatasetId());
        verify(recordRepository).findByDatasetIdAndOwner_Email("ds-1", EMAIL);
    }

    @Test
    @DisplayName("countRecords uses owner-scoped repository query")
    void testCountRecords() {
        when(recordRepository.countByDatasetIdAndOwner_Email("ds-1", EMAIL))
                .thenReturn(42L);

        assertEquals(42L, datasetService.countRecords("ds-1", EMAIL));
    }

    @Test
    @DisplayName("deleteDataset deletes only records owned by authenticated user")
    void testDeleteDataset() {
        datasetService.deleteDataset("ds-1", EMAIL);

        verify(recordRepository).deleteByDatasetIdAndOwner_Email("ds-1", EMAIL);
    }

    @Test
    @DisplayName("ownsDataset checks both dataset ID and owner")
    void testOwnsDataset() {
        when(recordRepository.existsByDatasetIdAndOwner_Email("ds-1", EMAIL))
                .thenReturn(true);

        assertTrue(datasetService.ownsDataset("ds-1", EMAIL));
    }
}
