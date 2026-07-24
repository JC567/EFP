package com.platform.engine.ast;

public class FieldRefExpr extends Expression {
    private String tableAlias;
    private String fieldName;

    public FieldRefExpr(String tableAlias, String fieldName) {
        this.tableAlias = tableAlias;
        this.fieldName = fieldName;
    }

    @Override
    public Object evaluate(EvaluationContext context) {
        return context.getFieldValue(tableAlias, fieldName);
    }

    public String getTableAlias() { return tableAlias; }
    public String getFieldName() { return fieldName; }
}
