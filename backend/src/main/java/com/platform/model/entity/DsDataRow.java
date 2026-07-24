package com.platform.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.LocalDateTime;

@TableName("ds_data_row")
public class DsDataRow {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tableDefId;
    private String rowData;
    private String importBatchId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTableDefId() { return tableDefId; }
    public void setTableDefId(Long tableDefId) { this.tableDefId = tableDefId; }
    public String getRowData() { return rowData; }
    public void setRowData(String rowData) { this.rowData = rowData; }
    public String getImportBatchId() { return importBatchId; }
    public void setImportBatchId(String importBatchId) { this.importBatchId = importBatchId; }
    public LocalDateTime getCreatedTime() { return createdTime; }
    public void setCreatedTime(LocalDateTime createdTime) { this.createdTime = createdTime; }
}
