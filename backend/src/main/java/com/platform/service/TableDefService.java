package com.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.platform.model.entity.DsFieldDef;
import com.platform.model.entity.DsTableDef;
import com.platform.model.entity.DsDataRow;
import com.platform.repository.DsFieldDefMapper;
import com.platform.repository.DsTableDefMapper;
import com.platform.repository.DsDataRowMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class TableDefService {

    @Autowired
    private DsTableDefMapper dsTableDefMapper;
    @Autowired
    private DsFieldDefMapper dsFieldDefMapper;
    @Autowired
    private DsDataRowMapper dsDataRowMapper;

    public List<DsTableDef> getAllTables() {
        return dsTableDefMapper.selectList(new QueryWrapper<DsTableDef>().orderByAsc("id"));
    }

    public List<Map<String, Object>> getAllTablesWithRowCounts() {
        List<DsTableDef> tables = getAllTables();
        List<Map<String, Object>> result = new ArrayList<>();
        for (DsTableDef t : tables) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", t.getId());
            item.put("name", t.getName());
            item.put("alias", t.getAlias());
            item.put("description", t.getDescription());
            item.put("rowCount", getTableDataCount(t.getId()));
            item.put("createdTime", t.getCreatedTime());
            result.add(item);
        }
        return result;
    }

    public DsTableDef getById(Long id) {
        return dsTableDefMapper.selectById(id);
    }

    public DsTableDef getByAlias(String alias) {
        return dsTableDefMapper.findByAlias(alias);
    }

    public void deleteTableDef(Long id) {
        dsDataRowMapper.deleteByTableDefId(id);
        dsFieldDefMapper.deleteByTableDefId(id);
        dsTableDefMapper.deleteById(id);
    }

    public List<DsFieldDef> getFields(Long tableDefId) {
        return dsFieldDefMapper.findByTableDefId(tableDefId);
    }

    public List<Map<String, Object>> getTableData(Long tableDefId) {
        return getTableData(tableDefId, 0, 0);
    }

    public List<Map<String, Object>> getTableData(Long tableDefId, int page, int size) {
        DsTableDef tableDef = dsTableDefMapper.selectById(tableDefId);
        if (tableDef == null) return Collections.emptyList();

        List<DsFieldDef> fields = dsFieldDefMapper.findByTableDefId(tableDefId);
        List<String> fieldNames = fields.stream().map(DsFieldDef::getFieldName).collect(Collectors.toList());

        List<DsDataRow> rows = dsDataRowMapper.findByTableDefId(tableDefId);
        List<Map<String, Object>> result = new ArrayList<>();

        int start = page > 0 && size > 0 ? (page - 1) * size : 0;
        int end = size > 0 ? Math.min(start + size, rows.size()) : rows.size();

        for (int i = start; i < end; i++) {
            DsDataRow row = rows.get(i);
            Map<String, Object> rowData = parseJson(row.getRowData());
            Map<String, Object> flatRow = new LinkedHashMap<>();
            for (String fn : fieldNames) {
                flatRow.put(tableDef.getAlias() + "." + fn, rowData.get(fn));
                flatRow.put(fn, rowData.get(fn));
            }
            result.add(flatRow);
        }
        return result;
    }

    public int getTableDataCount(Long tableDefId) {
        List<DsDataRow> rows = dsDataRowMapper.findByTableDefId(tableDefId);
        return rows.size();
    }

    public List<Map<String, Object>> getAllTableDataGrouped() {
        List<DsTableDef> tables = getAllTables();
        List<Map<String, Object>> allData = new ArrayList<>();
        for (DsTableDef table : tables) {
            allData.addAll(getTableData(table.getId()));
        }
        return allData;
    }

    public Map<String, List<Map<String, Object>>> getTableDataByAlias() {
        List<DsTableDef> tables = getAllTables();
        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>();
        for (DsTableDef table : tables) {
            result.put(table.getAlias(), getTableData(table.getId()));
        }
        return result;
    }

    private Map<String, Object> parseJson(String json) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (json == null || json.trim().isEmpty()) return map;
        json = json.trim();
        if (!json.startsWith("{") || !json.endsWith("}")) return map;

        String content = json.substring(1, json.length() - 1);
        int depth = 0;
        StringBuilder key = new StringBuilder();
        StringBuilder value = new StringBuilder();
        boolean inKey = true;
        boolean inString = false;
        char stringChar = 0;

        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inString) {
                if (c == '\\' && i + 1 < content.length()) {
                    if (inKey) key.append(content.charAt(++i));
                    else value.append(content.charAt(++i));
                } else if (c == stringChar) {
                    inString = false;
                } else {
                    if (inKey) key.append(c);
                    else value.append(c);
                }
            } else {
                if (c == '"' || c == '\'') {
                    inString = true;
                    stringChar = c;
                } else if (c == ':' && inKey) {
                    inKey = false;
                } else if ((c == ',' || c == ';') && !inKey) {
                    map.put(key.toString().trim(), value.toString().trim());
                    key = new StringBuilder();
                    value = new StringBuilder();
                    inKey = true;
                } else if (!Character.isWhitespace(c)) {
                    if (inKey) key.append(c);
                    else value.append(c);
                }
            }
        }
        if (!inKey) {
            map.put(key.toString().trim(), value.toString().trim());
        }
        return map;
    }
}
