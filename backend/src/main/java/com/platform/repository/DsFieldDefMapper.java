package com.platform.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.platform.model.entity.DsFieldDef;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface DsFieldDefMapper extends BaseMapper<DsFieldDef> {
    @Select("SELECT * FROM ds_field_def WHERE table_def_id = #{tableDefId} ORDER BY sort_order")
    List<DsFieldDef> findByTableDefId(Long tableDefId);

    @Delete("DELETE FROM ds_field_def WHERE table_def_id = #{tableDefId}")
    void deleteByTableDefId(Long tableDefId);
}
