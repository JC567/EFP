package com.platform.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.platform.model.entity.DsDataRow;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface DsDataRowMapper extends BaseMapper<DsDataRow> {
    @Select("SELECT * FROM ds_data_row WHERE table_def_id = #{tableDefId}")
    List<DsDataRow> findByTableDefId(Long tableDefId);

    @Delete("DELETE FROM ds_data_row WHERE table_def_id = #{tableDefId}")
    void deleteByTableDefId(Long tableDefId);
}
