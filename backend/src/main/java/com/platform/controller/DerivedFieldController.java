package com.platform.controller;

import com.platform.model.dto.DerivedFieldDTO;
import com.platform.model.entity.DerivedFieldDef;
import com.platform.model.vo.ApiResponse;
import com.platform.service.DerivedFieldService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/derived-field")
public class DerivedFieldController {

    @Autowired
    private DerivedFieldService derivedFieldService;

    @GetMapping("/list")
    public ApiResponse<List<DerivedFieldDef>> list() {
        return ApiResponse.success(derivedFieldService.getAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<DerivedFieldDef> get(@PathVariable Long id) {
        return ApiResponse.success(derivedFieldService.getById(id));
    }

    @PostMapping("/save")
    public ApiResponse<DerivedFieldDef> save(@Valid @RequestBody DerivedFieldDTO dto) {
        try {
            return ApiResponse.success(derivedFieldService.save(dto));
        } catch (Exception e) {
            return ApiResponse.error(500, e.getMessage());
        }
    }

    @PostMapping("/delete/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        derivedFieldService.delete(id);
        return ApiResponse.success();
    }

    @PostMapping("/test-formula")
    public ApiResponse<Object> testFormula(@RequestParam String formula) {
        try {
            Object result = derivedFieldService.testFormula(formula);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "公式解析失败: " + e.getMessage());
        }
    }
}
