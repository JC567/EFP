package com.platform.model.dto;

import javax.validation.constraints.NotBlank;

public class ExcelImportDTO {
    @NotBlank(message = "表别名不能为空")
    private String tableAlias;
    private String tableName;

    public String getTableAlias() { return tableAlias; }
    public void setTableAlias(String tableAlias) { this.tableAlias = tableAlias; }
    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }
}
