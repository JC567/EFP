package com.platform.controller;

import com.platform.model.vo.ApiResponse;
import com.platform.service.ExcelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/excel")
public class ExcelController {

    @Autowired
    private ExcelService excelService;

    @PostMapping("/import")
    public ApiResponse<Map<String, Object>> importExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam("tableAlias") String tableAlias,
            @RequestParam(value = "tableName", required = false) String tableName) {
        try {
            Map<String, Object> result = excelService.importExcel(file, tableAlias, tableName);
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.error(500, "导入失败: " + e.getMessage());
        }
    }
}
