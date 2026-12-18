
package com.recursiondev.dashboard.repository;

import com.recursiondev.dashboard.entity.UploadedDataset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UploadedDatasetRepository
        extends JpaRepository<UploadedDataset, String> {

    List<UploadedDataset>
    findByWorkspace_IdOrderByUploadedAtDesc(
            Long workspaceId
    );

    Optional<UploadedDataset> findByIdAndWorkspace_Id(
            String id,
            Long workspaceId
    );
}
