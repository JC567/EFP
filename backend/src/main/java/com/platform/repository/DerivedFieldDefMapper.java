package com.platform.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.platform.model.entity.DerivedFieldDef;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface DerivedFieldDefMapper extends BaseMapper<DerivedFieldDef> {
    @Select("SELECT * FROM derived_field_def ORDER BY sort_order")
    List<DerivedFieldDef> findAllOrdered();

    @Select("SELECT * FROM derived_field_def WHERE ref_table_alias = #{tableAlias} ORDER BY sort_order")
    List<DerivedFieldDef> findByRefTableAlias(String tableAlias);
}
