package com.platform.engine.ast;

import java.util.Objects;

public class BinaryExpr extends Expression {
    public enum Op { PLUS, MINUS, STAR, SLASH, EQ, NEQ, GT, LT, GTE, LTE, LIKE, AND, OR }

    private Expression left;
    private Op operator;
    private Expression right;

    public BinaryExpr(Expression left, Op operator, Expression right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    @Override
    public Object evaluate(EvaluationContext context) {
        Object lv = left.evaluate(context);
        Object rv = right.evaluate(context);

        switch (operator) {
            case AND: return toBool(lv) && toBool(rv);
            case OR:  return toBool(lv) || toBool(rv);
            case PLUS:
            case MINUS:
            case STAR:
            case SLASH:
                return evalArith(lv, rv);
            case EQ:   return Objects.equals(lv, rv) || (lv != null && lv.toString().equals(Objects.toString(rv, "")));
            case NEQ:  return !(Objects.equals(lv, rv) || (lv != null && lv.toString().equals(Objects.toString(rv, ""))));
            case GT:   return compare(lv, rv) > 0;
            case LT:   return compare(lv, rv) < 0;
            case GTE:  return compare(lv, rv) >= 0;
            case LTE:  return compare(lv, rv) <= 0;
            case LIKE: return like(lv, rv);
            default: throw new RuntimeException("Unknown operator: " + operator);
        }
    }

    private boolean toBool(Object v) {
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).doubleValue() != 0;
        if (v instanceof String) return !((String) v).isEmpty();
        return v != null;
    }

    private double toNum(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v instanceof String) {
            try { return Double.parseDouble((String) v); } catch (NumberFormatException e) { return 0; }
        }
        return v == null ? 0 : Double.parseDouble(v.toString());
    }

    private Object evalArith(Object lv, Object rv) {
        double l = toNum(lv);
        double r = toNum(rv);
        switch (operator) {
            case PLUS:  return l + r;
            case MINUS: return l - r;
            case STAR:  return l * r;
            case SLASH: return r == 0 ? 0 : l / r;
            default: return 0d;
        }
    }

    private int compare(Object lv, Object rv) {
        if (lv instanceof Number && rv instanceof Number) {
            return Double.compare(((Number) lv).doubleValue(), ((Number) rv).doubleValue());
        }
        return String.valueOf(lv).compareTo(String.valueOf(rv));
    }

    private boolean like(Object lv, Object rv) {
        if (lv == null || rv == null) return false;
        String val = lv.toString().toLowerCase();
        String pattern = rv.toString().toLowerCase();
        if (pattern.startsWith("%") && pattern.endsWith("%")) {
            return val.contains(pattern.substring(1, pattern.length() - 1));
        } else if (pattern.startsWith("%")) {
            return val.endsWith(pattern.substring(1));
        } else if (pattern.endsWith("%")) {
            return val.startsWith(pattern.substring(0, pattern.length() - 1));
        }
        return val.equals(pattern);
    }

    public Expression getLeft() { return left; }
    public Op getOperator() { return operator; }
    public Expression getRight() { return right; }
}
