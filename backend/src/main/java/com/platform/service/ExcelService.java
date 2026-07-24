package com.platform.service;

import com.platform.model.entity.DsFieldDef;
import com.platform.model.entity.DsTableDef;
import com.platform.repository.DsFieldDefMapper;
import com.platform.repository.DsTableDefMapper;
import com.platform.repository.DsDataRowMapper;
import com.platform.model.entity.DsDataRow;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.*;

@Service
public class ExcelService {

    @Autowired
    private DsTableDefMapper dsTableDefMapper;
    @Autowired
    private DsFieldDefMapper dsFieldDefMapper;
    @Autowired
    private DsDataRowMapper dsDataRowMapper;

    @Transactional
    public Map<String, Object> importExcel(MultipartFile file, String tableAlias, String tableName) {
        Map<String, Object> result = new HashMap<>();

        try (InputStream is = file.getInputStream()) {
            Workbook workbook;
            String fileName = file.getOriginalFilename();
            if (fileName != null && fileName.endsWith(".xlsx")) {
                workbook = new XSSFWorkbook(is);
            } else {
                workbook = new HSSFWorkbook(is);
            }

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() == 0) {
                throw new RuntimeException("Excel文件为空");
            }

            // Parse header row
            Row headerRow = sheet.getRow(0);
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                Cell cell = headerRow.getCell(i);
                headers.add(getCellValueAsString(cell));
            }

            // Create or update table definition
            DsTableDef tableDef = dsTableDefMapper.findByAlias(tableAlias);
            boolean isNew = false;
            if (tableDef == null) {
                tableDef = new DsTableDef();
                tableDef.setName(tableName != null ? tableName : file.getOriginalFilename());
                tableDef.setAlias(tableAlias);
                dsTableDefMapper.insert(tableDef);
                isNew = true;
            } else {
                if (tableName != null) {
                    tableDef.setName(tableName);
                    dsTableDefMapper.updateById(tableDef);
                }
                // Clear old data
                dsDataRowMapper.deleteByTableDefId(tableDef.getId());
                dsFieldDefMapper.deleteByTableDefId(tableDef.getId());
            }

            // Save field definitions
            for (int i = 0; i < headers.size(); i++) {
                DsFieldDef fieldDef = new DsFieldDef();
                fieldDef.setTableDefId(tableDef.getId());
                fieldDef.setFieldName(headers.get(i));
                fieldDef.setSortOrder(i);
                fieldDef.setFieldType("STRING");
                dsFieldDefMapper.insert(fieldDef);
            }

            // Parse and save data rows
            String batchId = UUID.randomUUID().toString().replace("-", "");
            int rowCount = 0;
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Map<String, Object> rowMap = new LinkedHashMap<>();
                boolean hasData = false;

                for (int j = 0; j < headers.size(); j++) {
                    Cell cell = row.getCell(j);
                    String value = getCellValueAsString(cell);
                    rowMap.put(headers.get(j), value);
                    if (value != null && !value.trim().isEmpty()) {
                        hasData = true;
                    }
                }

                if (hasData) {
                    DsDataRow dataRow = new DsDataRow();
                    dataRow.setTableDefId(tableDef.getId());
                    dataRow.setRowData(toJson(rowMap));
                    dataRow.setImportBatchId(batchId);
                    dsDataRowMapper.insert(dataRow);
                    rowCount++;
                }
            }

            workbook.close();

            result.put("tableDefId", tableDef.getId());
            result.put("alias", tableDef.getAlias());
            result.put("fields", headers);
            result.put("rowCount", rowCount);
            return result;

        } catch (Exception e) {
            throw new RuntimeException("Excel导入失败: " + e.getMessage(), e);
        }
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue().trim();
            case NUMERIC:
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val) && !Double.isInfinite(val)) {
                    return String.valueOf((long) val);
                }
                return String.valueOf(val);
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try {
                    return String.valueOf(cell.getNumericCellValue());
                } catch (Exception e) {
                    return cell.getStringCellValue();
                }
            default: return "";
        }
    }

    private String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (!first) sb.append(", ");
            first = false;
            sb.append("\"").append(escapeJson(entry.getKey())).append("\": \"")
              .append(escapeJson(Objects.toString(entry.getValue(), ""))).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}
