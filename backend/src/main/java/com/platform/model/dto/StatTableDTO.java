package com.platform.model.dto;

import javax.validation.constraints.NotBlank;
import java.util.List;

public class StatTableDTO {
    private Long id;
    @NotBlank(message = "统计表名称不能为空")
    private String name;
    private String description;
    private String groupByField;
    private List<StatTableFieldDTO> fields;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getGroupByField() { return groupByField; }
    public void setGroupByField(String groupByField) { this.groupByField = groupByField; }
    public List<StatTableFieldDTO> getFields() { return fields; }
    public void setFields(List<StatTableFieldDTO> fields) { this.fields = fields; }
}
