package com.platform.engine.ast;

import java.util.List;
import java.util.Map;

public abstract class Expression {
    public abstract Object evaluate(EvaluationContext context);

    public static class EvaluationContext {
        private Map<String, Map<String, Object>> tableRowData;
        private Map<String, Object> derivedFields;
        private Map<String, List<Map<String, Object>>> crossTableData;

        public EvaluationContext(Map<String, Map<String, Object>> tableRowData,
                                 Map<String, Object> derivedFields) {
            this.tableRowData = tableRowData;
            this.derivedFields = derivedFields;
        }

        public EvaluationContext(Map<String, Map<String, Object>> tableRowData,
                                 Map<String, Object> derivedFields,
                                 Map<String, List<Map<String, Object>>> crossTableData) {
            this.tableRowData = tableRowData;
            this.derivedFields = derivedFields;
            this.crossTableData = crossTableData;
        }

        public Object getFieldValue(String tableAlias, String fieldName) {
            if (derivedFields != null && derivedFields.containsKey(fieldName)) {
                return derivedFields.get(fieldName);
            }
            Map<String, Object> row = tableRowData.get(tableAlias);
            if (row == null) return null;
            Object val = row.get(fieldName);
            if (val == null) {
                val = row.get(tableAlias + "." + fieldName);
            }
            return val;
        }

        public Map<String, List<Map<String, Object>>> getCrossTableData() { return crossTableData; }
        public Map<String, Map<String, Object>> getTableRowData() { return tableRowData; }
        public Map<String, Object> getDerivedFields() { return derivedFields; }
    }
}
