-- =====================================================
-- 数据库初始化脚本
-- 数据库名: excel_formula_platform
-- =====================================================

CREATE DATABASE IF NOT EXISTS excel_formula_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE excel_formula_platform;

-- 数据源表定义
CREATE TABLE IF NOT EXISTS ds_table_def (
  id BIGINT(20) NOT NULL AUTO_INCREMENT,
  name VARCHAR(255) NOT NULL COMMENT '表名称（如A表、B表）',
  alias VARCHAR(50) NOT NULL COMMENT '别名（如a、b、c），用于公式引用',
  description VARCHAR(500) DEFAULT NULL COMMENT '描述',
  created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_alias (alias)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据源表定义';

-- 数据源字段定义
CREATE TABLE IF NOT EXISTS ds_field_def (
  id BIGINT(20) NOT NULL AUTO_INCREMENT,
  table_def_id BIGINT(20) NOT NULL COMMENT '所属表定义ID',
  field_name VARCHAR(255) NOT NULL COMMENT '字段名称（Excel列头）',
  field_alias VARCHAR(255) DEFAULT NULL COMMENT '字段别名',
  field_type VARCHAR(50) NOT NULL DEFAULT 'STRING' COMMENT '字段类型：STRING, NUMBER, DATE',
  sort_order INT(11) NOT NULL DEFAULT 0 COMMENT '排序号',
  created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_table_def_id (table_def_id),
  CONSTRAINT fk_field_table_def FOREIGN KEY (table_def_id) REFERENCES ds_table_def(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据源字段定义';

-- 数据源数据行（使用JSON存储，兼容MySQL 5.7+）
CREATE TABLE IF NOT EXISTS ds_data_row (
  id BIGINT(20) NOT NULL AUTO_INCREMENT,
  table_def_id BIGINT(20) NOT NULL COMMENT '所属表定义ID',
  row_data TEXT NOT NULL COMMENT '行数据（字段名-值映射）',
  import_batch_id VARCHAR(50) DEFAULT NULL COMMENT '导入批次号',
  created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_table_def_id (table_def_id),
  KEY idx_import_batch (import_batch_id),
  CONSTRAINT fk_row_table_def FOREIGN KEY (table_def_id) REFERENCES ds_table_def(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据源数据行';

-- 衍生字段定义
CREATE TABLE IF NOT EXISTS derived_field_def (
  id BIGINT(20) NOT NULL AUTO_INCREMENT,
  name VARCHAR(255) NOT NULL COMMENT '衍生字段名称',
  alias VARCHAR(255) DEFAULT NULL COMMENT '显示别名',
  ref_table_alias VARCHAR(50) DEFAULT NULL COMMENT '所属表别名（扩展至哪个表）',
  formula TEXT NOT NULL COMMENT '计算公式',
  description VARCHAR(500) DEFAULT NULL COMMENT '描述',
  sort_order INT(11) NOT NULL DEFAULT 0,
  created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_ref_table (ref_table_alias)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='衍生字段定义';

-- 统计表定义
CREATE TABLE IF NOT EXISTS stat_table_def (
  id BIGINT(20) NOT NULL AUTO_INCREMENT,
  name VARCHAR(255) NOT NULL COMMENT '统计表名称',
  description VARCHAR(500) DEFAULT NULL COMMENT '描述',
  group_by_field VARCHAR(255) DEFAULT NULL COMMENT '全局分组字段(如 a.机构)',
  created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统计表定义';

-- 统计表字段定义
CREATE TABLE IF NOT EXISTS stat_table_field_def (
  id BIGINT(20) NOT NULL AUTO_INCREMENT,
  stat_table_def_id BIGINT(20) NOT NULL COMMENT '所属统计表定义ID',
  field_name VARCHAR(255) NOT NULL COMMENT '字段名（列名）',
  field_label VARCHAR(255) DEFAULT NULL COMMENT '显示标签',
  expression TEXT NOT NULL COMMENT '计算表达式',
  sort_order INT(11) NOT NULL DEFAULT 0,
  created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_stat_table_def_id (stat_table_def_id),
  CONSTRAINT fk_stat_field_def FOREIGN KEY (stat_table_def_id) REFERENCES stat_table_def(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统计表字段定义';

-- 统计表计算结果缓存
CREATE TABLE IF NOT EXISTS stat_table_result (
  id BIGINT(20) NOT NULL AUTO_INCREMENT,
  stat_table_def_id BIGINT(20) NOT NULL COMMENT '统计表定义ID',
  group_key VARCHAR(500) DEFAULT NULL COMMENT '分组键',
  row_data TEXT NOT NULL COMMENT '行数据',
  created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_stat_table_def_id (stat_table_def_id),
  CONSTRAINT fk_stat_result_def FOREIGN KEY (stat_table_def_id) REFERENCES stat_table_def(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统计表计算结果';
