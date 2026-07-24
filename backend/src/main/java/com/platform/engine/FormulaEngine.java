package com.platform.engine;

import com.platform.engine.ast.Expression;
import com.platform.engine.ast.LiteralExpr;
import com.platform.engine.ast.FieldRefExpr;
import com.platform.engine.ast.BinaryExpr;
import com.platform.engine.ast.FunctionExpr;
import com.platform.engine.parser.Lexer;
import com.platform.engine.parser.Parser;
import com.platform.engine.parser.Token;

import java.util.*;
import java.util.stream.Collectors;

public class FormulaEngine {

    /**
     * Parse a formula string into AST
     */
    public static Expression parse(String formula) {
        Lexer lexer = new Lexer(formula);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        return parser.parse();
    }

    /**
     * Evaluate an expression for a single row context
     */
    public static Object evaluate(Expression expr,
                                   Map<String, Map<String, Object>> tableRowData,
                                   Map<String, Object> derivedFields) {
        Expression.EvaluationContext ctx =
                new Expression.EvaluationContext(tableRowData, derivedFields);
        return expr.evaluate(ctx);
    }

    /**
     * Calculate derived fields for a set of rows with cross-table lookup support
     */
    public static List<Map<String, Object>> calculateDerivedFields(
            List<Map<String, Object>> rows,
            List<DerivedFieldDef> derivedFieldDefs,
            Map<String, List<Map<String, Object>>> crossTableData) {

        for (Map<String, Object> row : rows) {
            Map<String, Object> derivedValues = new HashMap<>();
            for (DerivedFieldDef def : derivedFieldDefs) {
                try {
                    Expression expr = parse(def.getFormula());
                    Map<String, Map<String, Object>> rowData = new HashMap<>();
                    if (def.getRefTableAlias() != null) {
                        rowData.put(def.getRefTableAlias(), row);
                    }
                    Expression.EvaluationContext ctx =
                            new Expression.EvaluationContext(rowData, derivedValues, crossTableData);
                    Object result = expr.evaluate(ctx);
                    derivedValues.put(def.getName(), result);
                    row.put(def.getName(), result);
                } catch (Exception e) {
                    row.put(def.getName(), null);
                }
            }
        }
        return rows;
    }

    /**
     * Calculate derived fields without cross-table data (backward compatibility)
     */
    public static List<Map<String, Object>> calculateDerivedFields(
            List<Map<String, Object>> rows,
            List<DerivedFieldDef> derivedFieldDefs) {
        return calculateDerivedFields(rows, derivedFieldDefs, null);
    }

    /**
     * Generate stat table results from grouped data.
     *
     * @param allRows all data rows (with table alias prefix, e.g., "a.交易金额")
     * @param groupByField field name to group by (e.g., "机构")
     * @param statFields stat table field definitions (name, expression, isAggregate)
     * @return list of result rows
     */
    public static List<Map<String, Object>> generateStatTable(
            List<Map<String, Object>> allRows,
            String groupByField,
            List<StatFieldDef> statFields) {

        // If no group by, treat all rows as one group
        if (groupByField == null || groupByField.isEmpty()) {
            return Collections.singletonList(
                    evaluateGroup(allRows, statFields, ""));
        }

        // Group by the specified field
        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> row : allRows) {
            Object key = row.get(groupByField);
            String keyStr = key == null ? "" : key.toString();
            groups.computeIfAbsent(keyStr, k -> new ArrayList<>()).add(row);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : groups.entrySet()) {
            result.add(evaluateGroup(entry.getValue(), statFields, entry.getKey()));
        }
        return result;
    }

    private static Map<String, Object> evaluateGroup(
            List<Map<String, Object>> groupRows,
            List<StatFieldDef> statFields,
            String groupKey) {

        Map<String, Object> resultRow = new LinkedHashMap<>();
        resultRow.put("_groupKey", groupKey);

        for (StatFieldDef field : statFields) {
            try {
                Object value = evaluateStatField(field, groupRows, resultRow);
                resultRow.put(field.getName(), value);
            } catch (Exception e) {
                resultRow.put(field.getName(), null);
            }
        }
        return resultRow;
    }

    private static Object evaluateStatField(StatFieldDef field, List<Map<String, Object>> rows,
                                             Map<String, Object> currentResultRow) {
        String exprStr = field.getExpression().trim();

        // Simple field reference (no special characters)
        if (!exprStr.contains(".") && !exprStr.contains("(") &&
            !exprStr.contains("+") && !exprStr.contains("-") &&
            !exprStr.contains("*") && !exprStr.contains("/")) {
            if (currentResultRow.containsKey(exprStr)) {
                return currentResultRow.get(exprStr);
            }
            for (Map<String, Object> row : rows) {
                Object val = row.get(exprStr);
                if (val != null) return val;
            }
            return null;
        }

        // Arithmetic combination (may reference previous stat fields or aggregates)
        if (exprStr.contains("+") || exprStr.contains("-") || exprStr.contains("*") || exprStr.contains("/")) {
            return evalArithExpr(exprStr, rows, currentResultRow);
        }

        // Aggregate function (SUM, MAX, MIN, AVG, COUNT)
        String upper = exprStr.toUpperCase();
        if (upper.startsWith("SUM(") || upper.startsWith("MAX(") ||
            upper.startsWith("MIN(") || upper.startsWith("AVG(") ||
            upper.startsWith("COUNT(")) {
            return evalSingleAggregate(exprStr, rows);
        }

        // COALESCE function: return first non-null field value from rows
        if (upper.startsWith("COALESCE(") && exprStr.endsWith(")")) {
            String inner = exprStr.substring(9, exprStr.length() - 1).trim();
            String[] fieldRefs = inner.split(",");
            for (String ref : fieldRefs) {
                ref = ref.trim();
                for (Map<String, Object> row : rows) {
                    Object val = row.get(ref);
                    if (val != null) return val;
                }
            }
            return null;
        }

        // General expression with functions - evaluate per-row
        try {
            Expression compiled = FormulaEngine.parse(exprStr);
            for (Map<String, Object> row : rows) {
                Map<String, Map<String, Object>> rowData = new HashMap<>();
                for (Map.Entry<String, Object> e : row.entrySet()) {
                    String key = e.getKey();
                    if (key.contains(".")) {
                        String[] kp = key.split("\\.", 2);
                        rowData.computeIfAbsent(kp[0], k -> new HashMap<>()).put(kp[1], e.getValue());
                    }
                }
                Expression.EvaluationContext ctx =
                        new Expression.EvaluationContext(rowData, row);
                Object val = compiled.evaluate(ctx);
                if (val != null) return val;
            }
        } catch (Exception e) {
            // Fallback
        }
        return null;
    }

    private static Object evalArithExpr(String expr, List<Map<String, Object>> rows,
                                          Map<String, Object> currentResultRow) {
        String[] parts;
        char op;

        if (expr.contains("+")) {
            parts = splitTopLevel(expr, '+');
            op = '+';
        } else if (expr.contains("-")) {
            parts = splitTopLevel(expr, '-');
            op = '-';
        } else if (expr.contains("*")) {
            parts = splitTopLevel(expr, '*');
            op = '*';
        } else if (expr.contains("/")) {
            parts = splitTopLevel(expr, '/');
            op = '/';
        } else {
            return resolveArithPart(expr.trim(), rows, currentResultRow);
        }

        double left = toDouble(resolveArithPart(parts[0].trim(), rows, currentResultRow));
        double right = toDouble(resolveArithPart(parts[1].trim(), rows, currentResultRow));

        switch (op) {
            case '+': return left + right;
            case '-': return left - right;
            case '*': return left * right;
            case '/': return right == 0 ? 0 : left / right;
            default: return 0d;
        }
    }

    private static String[] splitTopLevel(String expr, char op) {
        int depth = 0;
        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            if (c == '(') depth++;
            if (c == ')') depth--;
            if (c == op && depth == 0) {
                return new String[]{expr.substring(0, i), expr.substring(i + 1)};
            }
        }
        return new String[]{expr, "0"};
    }

    private static Object resolveArithPart(String part, List<Map<String, Object>> rows,
                                           Map<String, Object> currentResultRow) {
        part = part.trim();
        String upper = part.toUpperCase();

        // Aggregate function
        if (upper.startsWith("SUM(") || upper.startsWith("MAX(") ||
            upper.startsWith("MIN(") || upper.startsWith("AVG(") ||
            upper.startsWith("COUNT(")) {
            return evalSingleAggregate(part, rows);
        }

        // Reference to previously computed stat field
        if (currentResultRow.containsKey(part)) {
            return currentResultRow.get(part);
        }

        // Simple field reference from raw data
        for (Map<String, Object> row : rows) {
            Object val = row.get(part);
            if (val != null) return val;
        }
        return null;
    }

    private static Object evalSingleAggregate(String expr, List<Map<String, Object>> rows) {
        String upper = expr.toUpperCase();

        if (upper.startsWith("SUM(") || upper.startsWith("MAX(") ||
            upper.startsWith("MIN(") || upper.startsWith("AVG(") ||
            upper.startsWith("COUNT(")) {

            // Extract content between function name and parentheses
            int parenStart = expr.indexOf('(');
            int parenEnd = findMatchingParen(expr, parenStart);
            String funcName = expr.substring(0, parenStart).toUpperCase();
            String content = expr.substring(parenStart + 1, parenEnd).trim();

            // Check for WHERE clause
            String fieldRef;
            Expression filterExpr = null;
            int whereIdx = content.toUpperCase().indexOf(" WHERE ");
            if (whereIdx >= 0) {
                fieldRef = content.substring(0, whereIdx).trim();
                String filterStr = content.substring(whereIdx + 7).trim();
                filterExpr = parse(filterStr);
            } else {
                fieldRef = content;
            }

            // Check if there are remaining args after the WHERE (like GROUP BY)
            String groupByField = null;
            int groupByIdx = fieldRef.toUpperCase().indexOf(" GROUP BY ");
            if (groupByIdx >= 0) {
                groupByField = fieldRef.substring(groupByIdx + 10).trim();
                fieldRef = fieldRef.substring(0, groupByIdx).trim();
            }

            // Extract table alias and field name
            String tableAlias = null;
            String fieldName = fieldRef;
            if (fieldRef.contains(".")) {
                String[] refParts = fieldRef.split("\\.", 2);
                tableAlias = refParts[0].trim();
                fieldName = refParts[1].trim();
            }

            // Collect values, applying filter
            List<Double> values = new ArrayList<>();
            int count = 0;
            for (Map<String, Object> row : rows) {
                boolean pass = true;
                if (filterExpr != null) {
                    Map<String, Map<String, Object>> ctxData = new HashMap<>();
                    Map<String, Object> flatRow = new HashMap<>();
                    for (Map.Entry<String, Object> e : row.entrySet()) {
                        String key = e.getKey();
                        if (key.contains(".")) {
                            String[] kp = key.split("\\.", 2);
                            ctxData.computeIfAbsent(kp[0], k -> new HashMap<>()).put(kp[1], e.getValue());
                        }
                        flatRow.put(key, e.getValue());
                    }
                    if (tableAlias != null && !ctxData.containsKey(tableAlias)) {
                        ctxData.put(tableAlias, flatRow);
                    }
                    Expression.EvaluationContext ctx =
                            new Expression.EvaluationContext(ctxData, flatRow);
                    Object result = filterExpr.evaluate(ctx);
                    pass = result instanceof Boolean ? (Boolean) result : false;
                }

                if (pass) {
                    Object val = row.get(fieldRef);
                    if (val == null && tableAlias != null) {
                        val = row.get(tableAlias + "." + fieldName);
                    }
                    if (val == null) val = row.get(fieldName);
                    if (val != null) {
                        double numVal = toDouble(val);
                        if (!Double.isNaN(numVal)) {
                            values.add(numVal);
                        }
                    }
                    count++;
                }
            }

            switch (funcName) {
                case "SUM":
                    return values.stream().mapToDouble(Double::doubleValue).sum();
                case "MAX":
                    return values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                case "MIN":
                    return values.stream().mapToDouble(Double::doubleValue).min().orElse(0);
                case "AVG":
                    return values.isEmpty() ? 0 : values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                case "COUNT":
                    return (double) count;
                default:
                    return 0d;
            }
        }

        // If it's just a field reference in stat context (first non-null value)
        if (expr.contains(".")) {
            String[] parts = expr.split("\\.", 2);
            for (Map<String, Object> row : rows) {
                Object val = row.get(parts[0] + "." + parts[1]);
                if (val == null) val = row.get(parts[1]);
                if (val != null) return val;
            }
        }
        return null;
    }

    private static int findMatchingParen(String expr, int start) {
        int depth = 1;
        for (int i = start + 1; i < expr.length(); i++) {
            if (expr.charAt(i) == '(') depth++;
            if (expr.charAt(i) == ')') {
                depth--;
                if (depth == 0) return i;
            }
        }
        throw new RuntimeException("Mismatched parentheses in: " + expr);
    }

    private static double toDouble(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v instanceof String) {
            try {
                return Double.parseDouble(((String) v).replace(",", "").replace(" ", ""));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    // Helper data classes
    public static class DerivedFieldDef {
        private String name;
        private String formula;
        private String refTableAlias;

        public DerivedFieldDef(String name, String formula, String refTableAlias) {
            this.name = name;
            this.formula = formula;
            this.refTableAlias = refTableAlias;
        }

        public String getName() { return name; }
        public String getFormula() { return formula; }
        public String getRefTableAlias() { return refTableAlias; }
    }

    public static class StatFieldDef {
        private String name;
        private String expression;

        public StatFieldDef(String name, String expression) {
            this.name = name;
            this.expression = expression;
        }

        public String getName() { return name; }
        public String getExpression() { return expression; }
    }
}
