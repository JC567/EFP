package com.platform.controller;

import com.platform.model.dto.StatTableDTO;
import com.platform.model.entity.StatTableDef;
import com.platform.model.entity.StatTableFieldDef;
import com.platform.model.vo.ApiResponse;
import com.platform.service.StatTableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/stat-table")
public class StatTableController {

    @Autowired
    private StatTableService statTableService;

    @GetMapping("/list")
    public ApiResponse<List<StatTableDef>> list() {
        return ApiResponse.success(statTableService.getAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<StatTableDef> get(@PathVariable Long id) {
        return ApiResponse.success(statTableService.getById(id));
    }

    @GetMapping("/{id}/fields")
    public ApiResponse<List<StatTableFieldDef>> getFields(@PathVariable Long id) {
        return ApiResponse.success(statTableService.getFields(id));
    }

    @PostMapping("/save")
    public ApiResponse<StatTableDef> save(@Valid @RequestBody StatTableDTO dto) {
        try {
            return ApiResponse.success(statTableService.save(dto));
        } catch (Exception e) {
            return ApiResponse.error(500, e.getMessage());
        }
    }

    @PostMapping("/delete/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        statTableService.delete(id);
        return ApiResponse.success();
    }

    @GetMapping("/calculate/{id}")
    public ApiResponse<List<Map<String, Object>>> calculate(@PathVariable Long id) {
        try {
            List<Map<String, Object>> result = statTableService.calculate(id);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "计算失败: " + e.getMessage());
        }
    }
}
