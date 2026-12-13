
package com.recursiondev.dashboard.service;

import com.recursiondev.dashboard.entity.DatasetRecord;
import com.recursiondev.dashboard.repository.DatasetRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ExportService {

    private final DatasetRecordRepository recordRepository;

    public ExportService(DatasetRecordRepository recordRepository) {
        this.recordRepository = recordRepository;
    }

    @Transactional(readOnly = true)
    public byte[] exportDatasetCsv(String datasetId) {

        List<DatasetRecord> records =
                recordRepository.findByDatasetId(datasetId);

        StringBuilder csv = new StringBuilder();

        // UTF-8 BOM helps Excel recognize UTF-8 CSV files.
        csv.append('\uFEFF');

        csv.append("ID,Dataset ID,Dimension,Metric Name,Metric Value,")
                .append("Secondary Dimension,Record Date,Created At\n");

        for (DatasetRecord record : records) {

            csv.append(csvValue(record.getId(), false)).append(",");
            csv.append(csvValue(record.getDatasetId(), true)).append(",");
            csv.append(csvValue(record.getDimension(), true)).append(",");
            csv.append(csvValue(record.getMetricName(), true)).append(",");
            csv.append(csvValue(record.getMetricValue(), false)).append(",");
            csv.append(csvValue(record.getSecondaryDimension(), true)).append(",");
            csv.append(csvValue(record.getRecordDate(), true)).append(",");
            csv.append(csvValue(record.getCreatedAt(), true)).append("\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvValue(Object value, boolean protectFormula) {

        if (value == null) {
            return "";
        }

        String text = String.valueOf(value);

        // Prevent spreadsheet formula execution from text fields.
        if (protectFormula && !text.isEmpty()
                && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }

        // Escape quotation marks and wrap CSV fields.
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
