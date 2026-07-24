package com.platform.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.platform.model.entity.StatTableFieldDef;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface StatTableFieldDefMapper extends BaseMapper<StatTableFieldDef> {
    @Select("SELECT * FROM stat_table_field_def WHERE stat_table_def_id = #{statTableDefId} ORDER BY sort_order")
    List<StatTableFieldDef> findByStatTableDefId(Long statTableDefId);

    @Delete("DELETE FROM stat_table_field_def WHERE stat_table_def_id = #{statTableDefId}")
    void deleteByStatTableDefId(Long statTableDefId);
}
