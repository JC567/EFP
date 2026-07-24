package com.platform.engine.ast;

public class LiteralExpr extends Expression {
    private Object value;

    public LiteralExpr(Object value) {
        this.value = value;
    }

    @Override
    public Object evaluate(EvaluationContext context) {
        return value;
    }

    public Object getValue() { return value; }
}
