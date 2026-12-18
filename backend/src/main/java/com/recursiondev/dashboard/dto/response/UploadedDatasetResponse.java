
package com.recursiondev.dashboard.dto.response;

import java.time.Instant;
import java.util.List;

public record UploadedDatasetResponse(

        String id,

        Long workspaceId,

        String name,

        long size,

        Instant uploadedAt,

        List<String> headers,

        List<List<String>> rows

) {
}
