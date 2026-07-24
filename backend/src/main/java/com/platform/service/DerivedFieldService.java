package com.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.platform.engine.FormulaEngine;
import com.platform.model.dto.DerivedFieldDTO;
import com.platform.model.entity.DerivedFieldDef;
import com.platform.repository.DerivedFieldDefMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DerivedFieldService {

    @Autowired
    private DerivedFieldDefMapper derivedFieldDefMapper;

    public List<DerivedFieldDef> getAll() {
        return derivedFieldDefMapper.findAllOrdered();
    }

    public List<DerivedFieldDef> getByTableAlias(String tableAlias) {
        return derivedFieldDefMapper.findByRefTableAlias(tableAlias);
    }

    public DerivedFieldDef getById(Long id) {
        return derivedFieldDefMapper.selectById(id);
    }

    @Transactional
    public DerivedFieldDef save(DerivedFieldDTO dto) {
        // Validate formula by parsing it
        try {
            FormulaEngine.parse(dto.getFormula());
        } catch (Exception e) {
            throw new RuntimeException("公式语法错误: " + e.getMessage());
        }

        DerivedFieldDef def = new DerivedFieldDef();
        if (dto.getId() != null) {
            def = derivedFieldDefMapper.selectById(dto.getId());
            if (def == null) {
                throw new RuntimeException("衍生字段不存在: " + dto.getId());
            }
        }
        def.setName(dto.getName());
        def.setAlias(dto.getAlias());
        def.setRefTableAlias(dto.getRefTableAlias());
        def.setFormula(dto.getFormula());
        def.setDescription(dto.getDescription());
        def.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);

        if (dto.getId() != null) {
            derivedFieldDefMapper.updateById(def);
        } else {
            derivedFieldDefMapper.insert(def);
        }
        return def;
    }

    @Transactional
    public void delete(Long id) {
        derivedFieldDefMapper.deleteById(id);
    }

    /**
     * Test evaluate a formula with sample data
     */
    public Object testFormula(String formula) {
        try {
            return FormulaEngine.parse(formula);
        } catch (Exception e) {
            throw new RuntimeException("公式解析失败: " + e.getMessage());
        }
    }
}
