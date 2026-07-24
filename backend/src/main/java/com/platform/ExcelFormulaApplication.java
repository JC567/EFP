package com.platform;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.platform.repository")
public class ExcelFormulaApplication {
    public static void main(String[] args) {
        SpringApplication.run(ExcelFormulaApplication.class, args);
    }
}
