-- 第二轮 TodoList · 建表脚本
-- 用途：空数据库一键初始化（幂等，可重复执行）
-- 执行：mysql -uroot -p < schema.sql    或   在 mysql 客户端里 source schema.sql

CREATE DATABASE IF NOT EXISTS todo_dev
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE todo_dev;

-- 用户表：登录、个人信息、密码哈希
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username      VARCHAR(32)     NOT NULL                COMMENT '登录名，唯一',
    password_hash VARCHAR(255)    NOT NULL                COMMENT 'BCrypt 哈希，禁止存明文',
    nickname      VARCHAR(32)     NULL                    COMMENT '昵称（个人信息）',
    email         VARCHAR(128)    NULL                    COMMENT '邮箱（个人信息）',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_email (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户';

-- 待办表：一条待办只属于一个用户
CREATE TABLE IF NOT EXISTS todos (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id    BIGINT UNSIGNED NOT NULL                   COMMENT '归属用户，鉴权靠它',
    title      VARCHAR(100)    NOT NULL                   COMMENT '标题',
    content    VARCHAR(1000)   NULL                       COMMENT '内容',
    completed  TINYINT         NOT NULL DEFAULT 0         COMMENT '0 未完成 / 1 已完成',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    CONSTRAINT fk_todos_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='待办';
