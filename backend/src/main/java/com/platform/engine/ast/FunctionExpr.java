package com.platform.engine.ast;

import java.util.*;
import java.util.stream.Collectors;

public class FunctionExpr extends Expression {
    private String functionName;
    private List<Expression> arguments;

    public FunctionExpr(String functionName, List<Expression> arguments) {
        this.functionName = functionName.toUpperCase();
        this.arguments = arguments;
    }

    @Override
    public Object evaluate(EvaluationContext context) {
        switch (functionName) {
            case "SUBSTRING": return substring(context);
            case "SUBSTRING_AFTER": return substringAfter(context);
            case "CONCAT": return concat(context);
            case "IF": return ifFunc(context);
            case "LENGTH": return length(context);
            case "TRIM": return trim(context);
            case "REPLACE": return replace(context);
            case "UPPER": return upper(context);
            case "LOWER": return lower(context);
            case "TOSTRING": return toString(context);
            case "TONUMBER": return toNumber(context);
            case "VLOOKUP": return vlookup(context);
            case "COALESCE": return coalesce(context);
            default: throw new RuntimeException("Unknown function: " + functionName);
        }
    }

    private String safeStr(Object v) { return v == null ? "" : v.toString(); }

    private String substring(EvaluationContext context) {
        String str = safeStr(arguments.get(0).evaluate(context));
        int start = toInt(arguments.get(1).evaluate(context));
        if (arguments.size() > 2) {
            int len = toInt(arguments.get(2).evaluate(context));
            int end = Math.min(start + len, str.length());
            return str.substring(Math.min(start, str.length()), end);
        }
        return str.substring(Math.min(start, str.length()));
    }

    private String substringAfter(EvaluationContext context) {
        String str = safeStr(arguments.get(0).evaluate(context));
        String delim = safeStr(arguments.get(1).evaluate(context));
        int idx = str.lastIndexOf(delim);
        return idx >= 0 ? str.substring(idx + delim.length()) : str;
    }

    private String concat(EvaluationContext context) {
        StringBuilder sb = new StringBuilder();
        for (Expression arg : arguments) {
            sb.append(safeStr(arg.evaluate(context)));
        }
        return sb.toString();
    }

    private Object ifFunc(EvaluationContext context) {
        boolean cond = toBool(arguments.get(0).evaluate(context));
        return cond ? arguments.get(1).evaluate(context) : arguments.get(2).evaluate(context);
    }

    private int length(EvaluationContext context) {
        return safeStr(arguments.get(0).evaluate(context)).length();
    }

    private String trim(EvaluationContext context) {
        return safeStr(arguments.get(0).evaluate(context)).trim();
    }

    private String replace(EvaluationContext context) {
        String str = safeStr(arguments.get(0).evaluate(context));
        String oldStr = safeStr(arguments.get(1).evaluate(context));
        String newStr = safeStr(arguments.get(2).evaluate(context));
        return str.replace(oldStr, newStr);
    }

    private String upper(EvaluationContext context) {
        return safeStr(arguments.get(0).evaluate(context)).toUpperCase();
    }

    private String lower(EvaluationContext context) {
        return safeStr(arguments.get(0).evaluate(context)).toLowerCase();
    }

    private String toString(EvaluationContext context) {
        return safeStr(arguments.get(0).evaluate(context));
    }

    private Double toNumber(EvaluationContext context) {
        Object v = arguments.get(0).evaluate(context);
        if (v instanceof Number) return ((Number) v).doubleValue();
        try { return Double.parseDouble(safeStr(v).replace(",", "")); } catch (Exception e) { return 0d; }
    }

    // COALESCE(val1, val2, ...) - returns the first non-null value
    private Object coalesce(EvaluationContext context) {
        for (Expression arg : arguments) {
            Object val = arg.evaluate(context);
            if (val != null && !val.toString().trim().isEmpty()) {
                return val;
            }
        }
        return null;
    }

    // VLOOKUP(returnField, lookupTableAlias, matchField, matchValue)
    // Looks up in the cross-table data for a row where matchField = matchValue and returns returnField
    private Object vlookup(EvaluationContext context) {
        if (arguments.size() < 4) {
            throw new RuntimeException("VLOOKUP requires 4 arguments: VLOOKUP(returnField, lookupTableAlias, matchField, matchValue)");
        }
        String returnField = safeStr(arguments.get(0).evaluate(context));
        String lookupTableAlias = safeStr(arguments.get(1).evaluate(context));
        String matchField = safeStr(arguments.get(2).evaluate(context));
        String matchValue = safeStr(arguments.get(3).evaluate(context));

        Map<String, List<Map<String, Object>>> crossData = context.getCrossTableData();
        if (crossData == null) return null;

        List<Map<String, Object>> tableRows = crossData.get(lookupTableAlias);
        if (tableRows == null) return null;

        for (Map<String, Object> row : tableRows) {
            Object rowMatchVal = row.get(matchField);
            if (rowMatchVal == null) rowMatchVal = row.get(lookupTableAlias + "." + matchField);
            if (rowMatchVal != null && rowMatchVal.toString().equals(matchValue)) {
                Object retVal = row.get(returnField);
                if (retVal == null) retVal = row.get(lookupTableAlias + "." + returnField);
                return retVal;
            }
        }
        return null;
    }

    private boolean toBool(Object v) {
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).doubleValue() != 0;
        return v != null;
    }

    private int toInt(Object v) {
        if (v instanceof Number) return ((Number) v).intValue();
        try { return Integer.parseInt(safeStr(v)); } catch (Exception e) { return 0; }
    }

    public String getFunctionName() { return functionName; }
    public List<Expression> getArguments() { return arguments; }
}
