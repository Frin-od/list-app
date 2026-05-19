-- CRM系统数据库初始化脚本（完整版）
-- 使用方法: mysql -u root -p < sql/init.sql

CREATE DATABASE IF NOT EXISTS crm_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE crm_db;

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    username VARCHAR(50) NOT NULL COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码',
    real_name VARCHAR(50) COMMENT '真实姓名',
    phone VARCHAR(20) COMMENT '手机号',
    email VARCHAR(100) COMMENT '邮箱',
    avatar VARCHAR(255) COMMENT '头像',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    role VARCHAR(20) DEFAULT 'specialist' COMMENT '角色：admin-管理员，manager-主管，specialist-专员',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    create_by BIGINT COMMENT '创建人',
    update_by BIGINT COMMENT '更新人',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除，1-已删除',
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 客户表
CREATE TABLE IF NOT EXISTS customer (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '客户姓名',
    phone VARCHAR(20) COMMENT '手机号',
    email VARCHAR(100) COMMENT '邮箱',
    source VARCHAR(50) COMMENT '客户来源',
    status TINYINT DEFAULT 1 COMMENT '状态：0-无效，1-有效',
    owner_id BIGINT COMMENT '归属人ID',
    remark TEXT COMMENT '备注',
    customer_profile TEXT COMMENT '客户画像（AI分析预留）',
    wechat_id VARCHAR(255) COMMENT '微信唯一ID',
    wechat_nickname VARCHAR(100) COMMENT '微信昵称',
    union_id VARCHAR(100) COMMENT '企业微信union_id',
    avatar_url VARCHAR(255) COMMENT '头像URL',
    last_contact_time DATETIME COMMENT '最后互动时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    create_by BIGINT COMMENT '创建人',
    update_by BIGINT COMMENT '更新人',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除，1-已删除',
    UNIQUE KEY uk_wechat_id (wechat_id),
    UNIQUE KEY uk_union_id (union_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户表';

-- 标签表
CREATE TABLE IF NOT EXISTS tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    name VARCHAR(50) NOT NULL COMMENT '标签名称',
    color VARCHAR(20) DEFAULT '#409EFF' COMMENT '标签颜色',
    description VARCHAR(255) COMMENT '标签描述',
    group_id BIGINT COMMENT '分组ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    create_by BIGINT COMMENT '创建人',
    update_by BIGINT COMMENT '更新人',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除，1-已删除',
    owner_id BIGINT COMMENT '所有者ID：NULL=公共标签，非NULL=私有标签',
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签表';

-- 客户标签关联表
CREATE TABLE IF NOT EXISTS customer_tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    customer_id BIGINT NOT NULL COMMENT '客户ID',
    tag_id BIGINT NOT NULL COMMENT '标签ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by BIGINT COMMENT '创建人',
    UNIQUE KEY uk_customer_tag (customer_id, tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户标签关联表';

-- 聊天记录表
CREATE TABLE IF NOT EXISTS chat_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    wechat_id VARCHAR(255) COMMENT '微信唯一ID',
    content TEXT COMMENT '聊天内容',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除，1-已删除',
    KEY idx_wechat_id (wechat_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天记录表';

-- AI处理记录表
CREATE TABLE IF NOT EXISTS ai_process_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    input_data TEXT COMMENT '输入内容',
    result_data TEXT COMMENT 'AI输出结果',
    status VARCHAR(20) COMMENT '状态：SUCCESS/FAIL',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除，1-已删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI处理记录表';

-- 插入初始用户（密码：123456，BCrypt加密）
INSERT INTO sys_user (username, password, real_name, phone, email, role, status) VALUES
('admin', '$2a$10$SIUmt9tDzZfXug.y5fFEh.oTccMxU3H7xvGTL6Mt5GDnLH5tS9dua', '系统管理员', '13800138000', 'admin@example.com', 'admin', 1),
('manager', '$2a$10$SIUmt9tDzZfXug.y5fFEh.oTccMxU3H7xvGTL6Mt5GDnLH5tS9dua', '业务主管', '13800138001', 'manager@example.com', 'manager', 1),
('specialist', '$2a$10$SIUmt9tDzZfXug.y5fFEh.oTccMxU3H7xvGTL6Mt5GDnLH5tS9dua', '业务专员', '13800138002', 'specialist@example.com', 'specialist', 1);

-- 插入初始标签
INSERT INTO tag (name, color, description, sort) VALUES
('VIP客户', '#F56C6C', '高价值客户', 1),
('潜在客户', '#E6A23C', '有成交意向的客户', 2),
('新客户', '#67C23A', '最近新增的客户', 3),
('待跟进', '#909399', '需要跟进的客户', 4),
('已成交', '#409EFF', '已完成交易的客户', 5);

-- 插入示例客户
INSERT INTO customer (name, phone, email, source, status, owner_id) VALUES
('张三', '13900139001', 'zhangsan@example.com', '网络', 1, 3),
('李四', '13900139002', 'lisi@example.com', '转介绍', 1, 3),
('王五', '13900139003', 'wangwu@example.com', '电话', 1, 3);

-- 给客户打标签
INSERT INTO customer_tag (customer_id, tag_id, create_by) VALUES
(1, 1, 1),
(1, 5, 1),
(2, 2, 1),
(3, 3, 1);
