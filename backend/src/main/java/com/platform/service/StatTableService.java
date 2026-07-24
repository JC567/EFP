package com.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.platform.engine.FormulaEngine;
import com.platform.engine.ast.Expression;
import com.platform.model.dto.StatTableDTO;
import com.platform.model.dto.StatTableFieldDTO;
import com.platform.model.entity.*;
import com.platform.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatTableService {

    @Autowired
    private StatTableDefMapper statTableDefMapper;
    @Autowired
    private StatTableFieldDefMapper statTableFieldDefMapper;
    @Autowired
    private DerivedFieldDefMapper derivedFieldDefMapper;
    @Autowired
    private TableDefService tableDefService;

    public List<StatTableDef> getAll() {
        return statTableDefMapper.selectList(new QueryWrapper<StatTableDef>().orderByAsc("id"));
    }

    public StatTableDef getById(Long id) {
        return statTableDefMapper.selectById(id);
    }

    public List<StatTableFieldDef> getFields(Long statTableDefId) {
        return statTableFieldDefMapper.findByStatTableDefId(statTableDefId);
    }

    @Transactional
    public StatTableDef save(StatTableDTO dto) {
        StatTableDef def;
        if (dto.getId() != null) {
            def = statTableDefMapper.selectById(dto.getId());
            if (def == null) throw new RuntimeException("统计表不存在");
        } else {
            def = new StatTableDef();
        }

        def.setName(dto.getName());
        def.setDescription(dto.getDescription());
        def.setGroupByField(dto.getGroupByField());

        if (dto.getId() != null) {
            statTableDefMapper.updateById(def);
            statTableFieldDefMapper.deleteByStatTableDefId(def.getId());
        } else {
            statTableDefMapper.insert(def);
        }

        if (dto.getFields() != null) {
            int sort = 0;
            for (StatTableFieldDTO fieldDTO : dto.getFields()) {
                StatTableFieldDef fieldDef = new StatTableFieldDef();
                fieldDef.setStatTableDefId(def.getId());
                fieldDef.setFieldName(fieldDTO.getFieldName());
                fieldDef.setFieldLabel(fieldDTO.getFieldLabel());
                fieldDef.setExpression(fieldDTO.getExpression());
                fieldDef.setSortOrder(sort++);
                statTableFieldDefMapper.insert(fieldDef);
            }
        }
        return def;
    }

    @Transactional
    public void delete(Long id) {
        statTableFieldDefMapper.deleteByStatTableDefId(id);
        statTableDefMapper.deleteById(id);
    }

    public List<Map<String, Object>> calculate(Long statTableDefId) {
        StatTableDef def = statTableDefMapper.selectById(statTableDefId);
        if (def == null) throw new RuntimeException("统计表不存在");

        List<StatTableFieldDef> fields = statTableFieldDefMapper.findByStatTableDefId(statTableDefId);
        if (fields.isEmpty()) throw new RuntimeException("统计表未定义字段");

        Map<String, List<Map<String, Object>>> tableDataByAlias = tableDefService.getTableDataByAlias();

        List<Map<String, Object>> allRows = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : tableDataByAlias.entrySet()) {
            for (Map<String, Object> row : entry.getValue()) {
                allRows.add(new LinkedHashMap<>(row));
            }
        }

        // Build cross-table lookup data (all tables' data for VLOOKUP)
        Map<String, List<Map<String, Object>>> crossTableData = new HashMap<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : tableDataByAlias.entrySet()) {
            crossTableData.put(entry.getKey(), entry.getValue());
        }

        List<DerivedFieldDef> derivedFieldDefs = derivedFieldDefMapper.findAllOrdered();
        if (!derivedFieldDefs.isEmpty()) {
            for (Map<String, Object> row : allRows) {
                Map<String, Object> derivedValues = new HashMap<>();
                for (DerivedFieldDef df : derivedFieldDefs) {
                    try {
                        Expression expr = FormulaEngine.parse(df.getFormula());
                        Map<String, Map<String, Object>> ctxData = new HashMap<>();
                        if (df.getRefTableAlias() != null) {
                            ctxData.put(df.getRefTableAlias(), row);
                        }
                        Expression.EvaluationContext ctx =
                                new Expression.EvaluationContext(ctxData, derivedValues, crossTableData);
                        Object result = expr.evaluate(ctx);
                        derivedValues.put(df.getName(), result);
                        row.put(df.getName(), result);
                    } catch (Exception e) {
                        row.put(df.getName(), null);
                    }
                }
            }
        }

        // Auto-combine a机构/b机构 into "机构" for grouping support
        // Users reference this via COALESCE(a机构, b机构) in stat table expressions
        for (Map<String, Object> row : allRows) {
            Object inst = row.get("a机构");
            if (inst == null) inst = row.get("b机构");
            if (inst != null) row.put("机构", inst);
        }

        String groupByField = def.getGroupByField();
        String resolvedGroupBy = resolveGroupByField(groupByField, allRows);

        List<FormulaEngine.StatFieldDef> statFieldDefs = fields.stream()
                .map(f -> new FormulaEngine.StatFieldDef(f.getFieldName(), f.getExpression()))
                .collect(Collectors.toList());

        return FormulaEngine.generateStatTable(allRows, resolvedGroupBy, statFieldDefs);
    }

    private String resolveGroupByField(String fieldRef, List<Map<String, Object>> allRows) {
        if (fieldRef == null || fieldRef.isEmpty()) return null;
        if (fieldRef.contains(".")) return fieldRef;
        if (!allRows.isEmpty() && allRows.get(0).containsKey(fieldRef)) return fieldRef;
        return fieldRef;
    }
}
