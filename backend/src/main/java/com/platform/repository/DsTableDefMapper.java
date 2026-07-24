package com.platform.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.platform.model.entity.DsTableDef;
import org.apache.ibatis.annotations.Select;

public interface DsTableDefMapper extends BaseMapper<DsTableDef> {
    @Select("SELECT * FROM ds_table_def WHERE alias = #{alias}")
    DsTableDef findByAlias(String alias);
}
