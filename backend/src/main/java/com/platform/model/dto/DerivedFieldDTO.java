package com.platform.model.dto;

import javax.validation.constraints.NotBlank;

public class DerivedFieldDTO {
    private Long id;
    @NotBlank(message = "衍生字段名称不能为空")
    private String name;
    private String alias;
    private String refTableAlias;
    @NotBlank(message = "计算公式不能为空")
    private String formula;
    private String description;
    private Integer sortOrder;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public String getRefTableAlias() { return refTableAlias; }
    public void setRefTableAlias(String refTableAlias) { this.refTableAlias = refTableAlias; }
    public String getFormula() { return formula; }
    public void setFormula(String formula) { this.formula = formula; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
