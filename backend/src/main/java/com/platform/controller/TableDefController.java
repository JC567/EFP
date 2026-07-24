package com.platform.controller;

import com.platform.model.entity.DsFieldDef;
import com.platform.model.entity.DsTableDef;
import com.platform.model.vo.ApiResponse;
import com.platform.service.TableDefService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/table-def")
public class TableDefController {

    @Autowired
    private TableDefService tableDefService;

    @GetMapping("/list")
    public ApiResponse<List<DsTableDef>> list() {
        return ApiResponse.success(tableDefService.getAllTables());
    }

    @GetMapping("/list-with-counts")
    public ApiResponse<List<Map<String, Object>>> listWithCounts() {
        return ApiResponse.success(tableDefService.getAllTablesWithRowCounts());
    }

    @GetMapping("/{id}")
    public ApiResponse<DsTableDef> get(@PathVariable Long id) {
        return ApiResponse.success(tableDefService.getById(id));
    }

    @GetMapping("/{id}/fields")
    public ApiResponse<List<DsFieldDef>> getFields(@PathVariable Long id) {
        return ApiResponse.success(tableDefService.getFields(id));
    }

    @GetMapping("/{id}/data")
    public ApiResponse<List<Map<String, Object>>> getData(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "0") int size) {
        if (page > 0 && size > 0) {
            return ApiResponse.success(tableDefService.getTableData(id, page, size));
        }
        return ApiResponse.success(tableDefService.getTableData(id));
    }

    @GetMapping("/{id}/data/count")
    public ApiResponse<Integer> getDataCount(@PathVariable Long id) {
        return ApiResponse.success(tableDefService.getTableDataCount(id));
    }

    @PostMapping("/delete/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        tableDefService.deleteTableDef(id);
        return ApiResponse.success();
    }

    @GetMapping("/all-data")
    public ApiResponse<List<Map<String, Object>>> getAllData() {
        return ApiResponse.success(tableDefService.getAllTableDataGrouped());
    }
}
