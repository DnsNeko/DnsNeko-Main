-- ========================================
-- DnsNeko 二级域名分发系统数据库初始化脚本
-- ========================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS `dns_neko` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `dns_neko`;

-- ========================================
-- 前台用户相关表
-- ========================================

-- 前台用户表
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    `id` BIGINT NOT NULL COMMENT '用户ID',
    `uid` VARCHAR(32) NOT NULL COMMENT '用户唯一标识符，注册后自动生成',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `email` VARCHAR(100) NOT NULL COMMENT '邮箱',
    `password` VARCHAR(255) NOT NULL COMMENT '密码（加密存储）',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '账号状态：0-正常, 1-冻结, 2-封禁',
    `ban_reason` VARCHAR(500) NULL COMMENT '封禁/冻结原因',
    `two_factor_enabled` TINYINT NOT NULL DEFAULT 0 COMMENT '是否启用2FA：0-未启用, 1-已启用',
    `two_factor_secret` VARCHAR(255) NULL COMMENT '2FA密钥（加密存储）',
    `last_login_time` DATETIME NULL COMMENT '最后登录时间',
    `last_login_ip` VARCHAR(50) NULL COMMENT '最后登录IP',
    `last_login_location` VARCHAR(100) NULL COMMENT '最后登录IP属地',
    `register_ip` VARCHAR(50) NULL COMMENT '注册IP',
    `domain_limit` INT NOT NULL DEFAULT 20 COMMENT '账号域名数量上限',
    `stars` INT NOT NULL DEFAULT 0 COMMENT 'Stars余额',
    `stars_spent` INT NOT NULL DEFAULT 0 COMMENT 'Stars累计花费',
    `self_service_verification_unlocked` TINYINT NOT NULL DEFAULT 0 COMMENT '自助验证功能解锁：0-未解锁, 1-已解锁',
    `register_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    `last_email_change_time` DATETIME NULL COMMENT '最后修改邮箱时间',
    `avatar` VARCHAR(255) DEFAULT 'default.webp' COMMENT '用户头像文件名',
    `whois_public` TINYINT NOT NULL DEFAULT 0 COMMENT 'Whois公开联系人数据：0-不公开, 1-公开',
    `whois_contact_name` VARCHAR(100) NULL COMMENT 'Whois联系人/主体名称',
    `whois_contact_country` VARCHAR(100) NULL COMMENT 'Whois所在国家',
    `whois_contact_email` VARCHAR(100) NULL COMMENT 'Whois联系人邮箱',
    `whois_contact_links` TEXT NULL COMMENT 'Whois Links/其他',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除, 1-已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_uid` (`uid`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_email` (`email`),
    KEY `idx_status` (`status`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='前台用户表';

-- 用户功能限制表
DROP TABLE IF EXISTS `user_restriction`;
CREATE TABLE `user_restriction` (
    `id` BIGINT NOT NULL COMMENT '限制ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `restrict_register_domain` TINYINT NOT NULL DEFAULT 0 COMMENT '禁止注册域名：0-允许, 1-禁止',
    `restrict_transfer_domain` TINYINT NOT NULL DEFAULT 0 COMMENT '禁止转移域名：0-允许, 1-禁止',
    `restrict_submit_ticket` TINYINT NOT NULL DEFAULT 0 COMMENT '禁止提交工单：0-允许, 1-禁止',
    `restrict_modify_dns` TINYINT NOT NULL DEFAULT 0 COMMENT '禁止修改DNS：0-允许, 1-禁止',
    `restrict_add_delete_dns` TINYINT NOT NULL DEFAULT 0 COMMENT '禁止增删DNS：0-允许, 1-禁止',
    `restrict_modify_profile` TINYINT NOT NULL DEFAULT 0 COMMENT '禁止修改个人资料：0-允许, 1-禁止',
    `admin_note` VARCHAR(500) NULL COMMENT '管理员备注',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    CONSTRAINT `fk_user_restriction_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户功能限制表';

-- 用户扩展资料表
DROP TABLE IF EXISTS `user_profile`;
CREATE TABLE `user_profile` (
    `id` BIGINT NOT NULL COMMENT '资料ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `real_name` VARCHAR(100) NULL COMMENT '真实姓名',
    `phone` VARCHAR(20) NULL COMMENT '电话号码',
    `country` VARCHAR(50) NULL COMMENT '国家',
    `occupation` VARCHAR(100) NULL COMMENT '职业/身份',
    `github_username` VARCHAR(100) NULL COMMENT 'GitHub用户名',
    `social_url` VARCHAR(255) NULL COMMENT '社交媒体/项目URL',
    `mail_push_preference` TINYINT NOT NULL DEFAULT 0 COMMENT '邮件推送偏好：0-全部消息, 1-仅重要, 2-禁用',
    `other_info` TEXT NULL COMMENT '其他信息',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    CONSTRAINT `fk_user_profile_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户扩展资料表';

-- 用户DNS API Key表
DROP TABLE IF EXISTS `user_dns_api_key`;
CREATE TABLE `user_dns_api_key` (
    `id` BIGINT NOT NULL COMMENT 'API Key ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `key_prefix` VARCHAR(20) NOT NULL COMMENT 'Key前缀，用于展示识别',
    `key_hash` VARCHAR(64) NOT NULL COMMENT 'API Key哈希',
    `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：0-禁用, 1-启用',
    `last_used_at` DATETIME NULL COMMENT '最后使用时间',
    `last_used_ip` VARCHAR(50) NULL COMMENT '最后使用IP',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    UNIQUE KEY `uk_key_hash` (`key_hash`),
    KEY `idx_enabled` (`enabled`),
    CONSTRAINT `fk_user_dns_api_key_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户DNS API Key表';

-- Stars 交易记录表
DROP TABLE IF EXISTS `star_transaction`;
CREATE TABLE `star_transaction` (
    `id` BIGINT NOT NULL COMMENT '交易ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `transaction_type` TINYINT NOT NULL COMMENT '交易类型：1-增加, 2-扣除, 3-其他(待审核/未通过)',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-待审核, 1-已完成, 2-未通过',
    `amount` INT NOT NULL DEFAULT 0 COMMENT 'Stars数量(已完成时有效)',
    `title` VARCHAR(100) NOT NULL COMMENT '交易标题',
    `description` VARCHAR(500) NULL COMMENT '交易描述',
    `ref_type` VARCHAR(50) NULL COMMENT '关联类型：promotion/purchase/invite',
    `ref_id` BIGINT NULL COMMENT '关联记录ID',
    `reject_reason` VARCHAR(500) NULL COMMENT '拒绝原因',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_transaction_type` (`transaction_type`),
    KEY `idx_created_at` (`created_at`),
    CONSTRAINT `fk_star_transaction_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Stars交易记录表';

-- 推广作品提交表
DROP TABLE IF EXISTS `promotion_submission`;
CREATE TABLE `promotion_submission` (
    `id` BIGINT NOT NULL COMMENT '提交ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `work_url` VARCHAR(500) NOT NULL COMMENT '作品链接',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-待审核, 1-已通过, 2-已拒绝',
    `stars_awarded` INT NULL COMMENT '审核通过后给予的Stars数量',
    `reject_reason` VARCHAR(500) NULL COMMENT '拒绝原因',
    `transaction_id` BIGINT NULL COMMENT '关联交易记录ID',
    `reviewed_by` BIGINT NULL COMMENT '审核管理员ID',
    `reviewed_at` DATETIME NULL COMMENT '审核时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_created_at` (`created_at`),
    CONSTRAINT `fk_promotion_submission_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='推广作品提交表';

-- 邀请记录表
DROP TABLE IF EXISTS `invite_record`;
CREATE TABLE `invite_record` (
    `id` BIGINT NOT NULL COMMENT '记录ID',
    `inviter_id` BIGINT NOT NULL COMMENT '邀请人用户ID',
    `invitee_id` BIGINT NOT NULL COMMENT '被邀请人用户ID',
    `invitee_username` VARCHAR(50) NOT NULL COMMENT '被邀请人用户名(注册时快照)',
    `stars_inviter` INT NOT NULL DEFAULT 0 COMMENT '邀请人获得Stars数量',
    `stars_invitee` INT NOT NULL DEFAULT 0 COMMENT '被邀请人获得Stars数量',
    `inviter_transaction_id` BIGINT NULL COMMENT '邀请人交易记录ID',
    `invitee_transaction_id` BIGINT NULL COMMENT '被邀请人交易记录ID',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '邀请时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_invitee_id` (`invitee_id`),
    KEY `idx_inviter_id` (`inviter_id`),
    KEY `idx_created_at` (`created_at`),
    CONSTRAINT `fk_invite_record_inviter` FOREIGN KEY (`inviter_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_invite_record_invitee` FOREIGN KEY (`invitee_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='邀请记录表';

-- ========================================
-- 后台管理员相关表
-- ========================================

-- 后台管理员表
DROP TABLE IF EXISTS `admin`;
CREATE TABLE `admin` (
    `id` BIGINT NOT NULL COMMENT '管理员ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `email` VARCHAR(100) NOT NULL COMMENT '邮箱',
    `password` VARCHAR(255) NOT NULL COMMENT '密码（加密存储）',
    `role` TINYINT NOT NULL DEFAULT 1 COMMENT '角色：1-管理员, 2-超级管理员',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-正常, 1-禁用',
    `two_factor_enabled` TINYINT NOT NULL DEFAULT 0 COMMENT '是否启用2FA：0-未启用, 1-已启用',
    `two_factor_secret` VARCHAR(255) NULL COMMENT '2FA密钥（加密存储）',
    `last_login_time` DATETIME NULL COMMENT '最后登录时间',
    `last_login_ip` VARCHAR(50) NULL COMMENT '最后登录IP',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_email` (`email`),
    KEY `idx_role` (`role`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='后台管理员表';

-- ========================================
-- DNS服务商账号相关表
-- ========================================

-- DNS服务商账号表
DROP TABLE IF EXISTS `dns_provider_account`;
CREATE TABLE `dns_provider_account` (
    `id` BIGINT NOT NULL COMMENT 'ID',
    `name` VARCHAR(50) NOT NULL COMMENT '账号名称',
    `provider` VARCHAR(20) NOT NULL COMMENT '服务商(aliyun/tencentcloud/powerdns)',
    `access_key` VARCHAR(100) NOT NULL COMMENT 'AccessKey/ID/API_URL',
    `secret_key` VARCHAR(100) NOT NULL COMMENT 'SecretKey/API_Key',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `domain_count` INT DEFAULT 0 COMMENT '域名数量',
    `status` INT DEFAULT 0 COMMENT '状态(0:正常, 1:异常)',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DNS服务商账号表';

-- ========================================
-- 域名相关表
-- ========================================

-- 根域名表
DROP TABLE IF EXISTS `root_domain`;
CREATE TABLE `root_domain` (
    `id` BIGINT NOT NULL COMMENT '根域名ID',
    `domain` VARCHAR(100) NOT NULL COMMENT '根域名（如example.com）',
    `account_id` BIGINT NULL COMMENT '关联账号ID',
    `type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型：1-公开, 2-私有',
    `dns_provider` VARCHAR(50) NOT NULL DEFAULT 'aliyun' COMMENT 'DNS服务商：aliyun-阿里云',
    `api_config` TEXT NULL COMMENT 'API配置（JSON格式）',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-启用, 1-停用',
    `is_hidden` TINYINT NOT NULL DEFAULT 0 COMMENT '是否隐藏：0-显示, 1-隐藏',
    `allow_register` TINYINT NOT NULL DEFAULT 1 COMMENT '允许注册：0-禁止, 1-允许',
    `allow_operation` TINYINT NOT NULL DEFAULT 1 COMMENT '允许操作：0-禁止, 1-允许',
    `allow_transfer` TINYINT NOT NULL DEFAULT 1 COMMENT '允许转移：0-禁止, 1-允许',
    `allow_self_service_verification` TINYINT NOT NULL DEFAULT 1 COMMENT '允许自助验证：0-禁止, 1-允许',
    `display_order` INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
    `introduction` TEXT NULL COMMENT '域名介绍（前台域名申请页面显示）',
    `notice` TEXT NULL COMMENT '前台公告/提示（DNS管理页面显示）',
    `remark` VARCHAR(500) NULL COMMENT '后台备注',
    `provider_plan_code` VARCHAR(100) NULL COMMENT '服务商套餐代码',
    `provider_plan_name` VARCHAR(100) NULL COMMENT '服务商套餐名称',
    `provider_min_ttl` INT NULL COMMENT '服务商最小TTL',
    `provider_max_ttl` INT NULL COMMENT '服务商最大TTL',
    `provider_max_load_balance` INT NULL COMMENT '服务商允许的最大负载均衡条数',
    `provider_max_subdomain_level` INT NULL COMMENT '服务商允许的最大子域级数',
    `provider_default_ttl` INT NULL COMMENT '服务商默认TTL',
    `provider_capability_snapshot` TEXT NULL COMMENT '服务商能力快照(JSON)',
    `transfer_status` TINYINT NOT NULL DEFAULT 0 COMMENT '转移状态：0-无转移, 1-转移待完成',
    `transfer_snapshot` LONGTEXT NULL COMMENT '转移过程快照(JSON)',
    `register_tier` TINYINT NOT NULL DEFAULT 0 COMMENT '注册层级：0-免费, 1-高级',
    `register_duration` INT NOT NULL DEFAULT 1 COMMENT '单次注册时长(年)',
    `renew_days` INT NOT NULL DEFAULT 30 COMMENT '到期前多少天可续期',
    `ns_servers` TEXT NULL COMMENT 'NS服务器，用于Whois查询展示，多条用逗号或换行分隔',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_domain` (`domain`),
    KEY `idx_account_id` (`account_id`),
    KEY `idx_status` (`status`),
    KEY `idx_display_order` (`display_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='根域名表';

-- 子域名表
DROP TABLE IF EXISTS `subdomain`;
CREATE TABLE `subdomain` (
    `id` BIGINT NOT NULL COMMENT '子域名ID',
    `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
    `root_domain_id` BIGINT NOT NULL COMMENT '根域名ID',
    `subdomain` VARCHAR(100) NOT NULL COMMENT '子域名前缀',
    `full_domain` VARCHAR(255) NOT NULL COMMENT '完整域名',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-审核中, 1-正常, 2-禁止操作, 3-冻结, 4-封禁, 6-已注销',
    `apply_reason` VARCHAR(500) NULL COMMENT '申请理由（仅管理员可见）',
    `user_remark` VARCHAR(500) NULL COMMENT '用户备注（用户可见可编辑）',
    `notice` VARCHAR(500) NULL COMMENT '提示信息（冻结/封禁原因等）',
    `expire_time` DATETIME NULL COMMENT '到期时间',
    `last_content_check_result` TINYINT NULL COMMENT '最近内容检查结果：0-正常, 1-可疑, 2-异常, 3-失败',
    `register_time` DATETIME NULL COMMENT '注册通过时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_full_domain` (`full_domain`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_root_domain_id` (`root_domain_id`),
    KEY `idx_status` (`status`),
    KEY `idx_created_at` (`created_at`),
    CONSTRAINT `fk_subdomain_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_subdomain_root_domain` FOREIGN KEY (`root_domain_id`) REFERENCES `root_domain` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='子域名表';

-- DNS记录表
DROP TABLE IF EXISTS `dns_record`;
CREATE TABLE `dns_record` (
    `id` BIGINT NOT NULL COMMENT 'DNS记录ID',
    `subdomain_id` BIGINT NOT NULL COMMENT '子域名ID',
    `record_type` VARCHAR(10) NOT NULL COMMENT '记录类型：A, AAAA, CNAME, MX, TXT, NS, SRV等',
    `record_mode` TINYINT NOT NULL DEFAULT 0 COMMENT '记录模式：0-单记录, 1-记录集',
    `load_balance` VARCHAR(20) NULL COMMENT '负载均衡：default-默认, random-随机轮询, hashed-固定轮询',
    `health_check_enabled` TINYINT NOT NULL DEFAULT 0 COMMENT '健康检查：0-关闭, 1-开启',
    `health_check_port` INT NULL COMMENT '健康检查端口',
    `host_record` VARCHAR(100) NOT NULL COMMENT '主机记录',
    `record_value` VARCHAR(2000) NOT NULL COMMENT '记录值',
    `line` VARCHAR(50) NOT NULL DEFAULT 'default' COMMENT '解析线路',
    `ttl` INT NOT NULL DEFAULT 600 COMMENT 'TTL值（秒）',
    `priority` INT NULL COMMENT '优先级（MX/SRV记录使用）',
    `remark` VARCHAR(255) NULL COMMENT '备注',
    `sync_status` TINYINT NOT NULL DEFAULT 0 COMMENT '同步状态：0-待同步, 1-已同步, 2-同步失败',
    `sync_error` VARCHAR(500) NULL COMMENT '同步错误信息',
    `upstream_record_id` VARCHAR(1000) NULL COMMENT '上游DNS服务商记录ID',
    `status` INT DEFAULT 1 COMMENT '状态：0-禁用, 1-启用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除, 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_subdomain_id` (`subdomain_id`),
    KEY `idx_dns_record_subdomain_deleted_id` (`subdomain_id`, `deleted`, `id`),
    KEY `idx_record_type` (`record_type`),
    KEY `idx_sync_status` (`sync_status`),
    CONSTRAINT `fk_dns_record_subdomain` FOREIGN KEY (`subdomain_id`) REFERENCES `subdomain` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='DNS记录表';

-- 外部域名表（站外接入域名）
DROP TABLE IF EXISTS `external_domain`;
CREATE TABLE `external_domain` (
    `id` BIGINT NOT NULL COMMENT '外部域名ID',
    `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
    `domain` VARCHAR(255) NOT NULL COMMENT '完整域名',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-正常, 2-禁止操作, 3-冻结, 4-封禁',
    `ns_status` TINYINT NOT NULL DEFAULT 0 COMMENT 'NS状态：0-NS异常, 1-NS正常',
    `user_remark` VARCHAR(500) NULL COMMENT '用户备注',
    `notice` VARCHAR(500) NULL COMMENT '提示信息（冻结/封禁原因等）',
    `last_content_check_result` TINYINT NULL COMMENT '最近内容检查结果：0-正常, 1-可疑, 2-异常, 3-失败',
    `ns_ever_valid` TINYINT NOT NULL DEFAULT 0 COMMENT 'NS曾指向过预期：0-否, 1-是',
    `dnssec_enabled` TINYINT NOT NULL DEFAULT 0 COMMENT 'DNSSEC：0-关闭, 1-开启',
    `remind_12h_sent` TINYINT NOT NULL DEFAULT 0 COMMENT '12小时未接入提醒已发送：0-否, 1-是',
    `ns_last_remind_at` DATETIME NULL COMMENT 'NS异常最后提醒时间',
    `verified_at` DATETIME NULL COMMENT 'NS首次验证通过时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_domain` (`domain`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_ns_status` (`ns_status`),
    KEY `idx_created_at` (`created_at`),
    CONSTRAINT `fk_external_domain_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外部域名表';

-- 外部域名DNS记录表
DROP TABLE IF EXISTS `external_dns_record`;
CREATE TABLE `external_dns_record` (
    `id` BIGINT NOT NULL COMMENT 'DNS记录ID',
    `external_domain_id` BIGINT NOT NULL COMMENT '外部域名ID',
    `record_type` VARCHAR(10) NOT NULL COMMENT '记录类型',
    `record_mode` TINYINT NOT NULL DEFAULT 0 COMMENT '记录模式：0-单记录, 1-记录集',
    `load_balance` VARCHAR(20) NULL COMMENT '负载均衡',
    `health_check_enabled` TINYINT NOT NULL DEFAULT 0 COMMENT '健康检查：0-关闭, 1-开启',
    `health_check_port` INT NULL COMMENT '健康检查端口',
    `host_record` VARCHAR(100) NOT NULL COMMENT '主机记录',
    `record_value` VARCHAR(2000) NOT NULL COMMENT '记录值',
    `line` VARCHAR(50) NOT NULL DEFAULT 'default' COMMENT '解析线路',
    `ttl` INT NOT NULL DEFAULT 600 COMMENT 'TTL值（秒）',
    `priority` INT NULL COMMENT '优先级',
    `remark` VARCHAR(255) NULL COMMENT '备注',
    `sync_status` TINYINT NOT NULL DEFAULT 0 COMMENT '同步状态：0-待同步, 1-已同步, 2-同步失败',
    `sync_error` VARCHAR(500) NULL COMMENT '同步错误信息',
    `upstream_record_id` VARCHAR(1000) NULL COMMENT '上游记录ID',
    `status` INT DEFAULT 1 COMMENT '状态：0-禁用, 1-启用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-未删除, 1-已删除',
    PRIMARY KEY (`id`),
    KEY `idx_external_domain_id` (`external_domain_id`),
    KEY `idx_external_dns_record_domain_deleted_id` (`external_domain_id`, `deleted`, `id`),
    KEY `idx_record_type` (`record_type`),
    KEY `idx_sync_status` (`sync_status`),
    CONSTRAINT `fk_external_dns_record_domain` FOREIGN KEY (`external_domain_id`) REFERENCES `external_domain` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='外部域名DNS记录表';

-- E-ALIAS 动态解析更新任务表（PowerDNS LUA + 定时刷新）
DROP TABLE IF EXISTS `e_alias_update_task`;
CREATE TABLE `e_alias_update_task` (
    `id` BIGINT NOT NULL COMMENT '任务ID',
    `domain_type` VARCHAR(16) NOT NULL COMMENT '域名类型：internal / external',
    `dns_record_id` BIGINT NOT NULL COMMENT 'DNS记录ID（dns_record 或 external_dns_record）',
    `zone_name` VARCHAR(255) NOT NULL COMMENT 'PowerDNS zone 名称（根域）',
    `host_record` VARCHAR(100) NOT NULL COMMENT '主机记录',
    `upstream_rr` VARCHAR(512) NOT NULL COMMENT 'PowerDNS rr 参数',
    `full_name` VARCHAR(512) NOT NULL COMMENT '记录 FQDN',
    `target_domain` VARCHAR(255) NOT NULL COMMENT 'E-ALIAS 目标域名',
    `resolved_ipv4` VARCHAR(2000) NULL COMMENT '上次同步的 IPv4 地址（逗号分隔）',
    `resolved_ipv6` VARCHAR(2000) NULL COMMENT '上次同步的 IPv6 地址（逗号分隔）',
    `upstream_account_id` BIGINT NOT NULL COMMENT 'PowerDNS 上游账号ID',
    `upstream_record_id` VARCHAR(1000) NULL COMMENT '上游记录ID',
    `ttl` INT NOT NULL DEFAULT 600 COMMENT 'TTL（秒）',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用, 1-启用',
    `last_update_at` DATETIME NULL COMMENT '上次成功更新时间',
    `last_error` VARCHAR(500) NULL COMMENT '最近一次错误信息',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_e_alias_record` (`domain_type`, `dns_record_id`),
    KEY `idx_e_alias_status` (`status`),
    KEY `idx_e_alias_target` (`target_domain`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='E-ALIAS 动态解析更新任务表';

-- ========================================
-- 审核相关表
-- ========================================

-- 域名审核表
DROP TABLE IF EXISTS `domain_audit`;
CREATE TABLE `domain_audit` (
    `id` BIGINT NOT NULL COMMENT '审核ID',
    `subdomain_id` BIGINT NOT NULL COMMENT '子域名ID',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态：0-待审核, 1-已通过, 2-已拒绝',
    `admin_id` BIGINT NULL COMMENT '审核管理员ID',
    `reject_reason` VARCHAR(500) NULL COMMENT '拒绝理由',
    `admin_note` VARCHAR(500) NULL COMMENT '管理员备注',
    `audit_time` DATETIME NULL COMMENT '审核时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_subdomain_id` (`subdomain_id`),
    KEY `idx_status` (`status`),
    KEY `idx_admin_id` (`admin_id`),
    CONSTRAINT `fk_domain_audit_subdomain` FOREIGN KEY (`subdomain_id`) REFERENCES `subdomain` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_domain_audit_admin` FOREIGN KEY (`admin_id`) REFERENCES `admin` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='域名审核表';

-- 域名转移申请表
DROP TABLE IF EXISTS `domain_transfer`;
CREATE TABLE `domain_transfer` (
    `id` BIGINT NOT NULL COMMENT '转移申请ID',
    `from_user_id` BIGINT NOT NULL COMMENT '转出用户ID',
    `to_user_id` BIGINT NOT NULL COMMENT '接收用户ID',
    `target_keyword` VARCHAR(100) NOT NULL COMMENT '目标账号查询关键词',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-待接受, 1-已转出, 2-已拒绝, 3-已撤销, 4-超时拒绝',
    `domain_count` INT NOT NULL DEFAULT 0 COMMENT '转移域名数量',
    `transfer_token` VARCHAR(64) NOT NULL COMMENT '转移唯一标识',
    `expire_at` DATETIME NOT NULL COMMENT '过期时间',
    `handled_at` DATETIME NULL COMMENT '处理时间',
    `handle_reason` VARCHAR(500) NULL COMMENT '处理原因',
    `cancelled_at` DATETIME NULL COMMENT '撤销时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_transfer_token` (`transfer_token`),
    KEY `idx_from_user_id` (`from_user_id`),
    KEY `idx_to_user_id` (`to_user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_expire_at` (`expire_at`),
    CONSTRAINT `fk_domain_transfer_from_user` FOREIGN KEY (`from_user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_domain_transfer_to_user` FOREIGN KEY (`to_user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='域名转移申请表';

-- 域名转移域名明细表
DROP TABLE IF EXISTS `domain_transfer_item`;
CREATE TABLE `domain_transfer_item` (
    `id` BIGINT NOT NULL COMMENT '明细ID',
    `transfer_id` BIGINT NOT NULL COMMENT '转移申请ID',
    `subdomain_id` BIGINT NOT NULL COMMENT '子域名ID',
    `full_domain` VARCHAR(255) NOT NULL COMMENT '完整域名',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_transfer_id` (`transfer_id`),
    KEY `idx_subdomain_id` (`subdomain_id`),
    CONSTRAINT `fk_domain_transfer_item_transfer` FOREIGN KEY (`transfer_id`) REFERENCES `domain_transfer` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_domain_transfer_item_subdomain` FOREIGN KEY (`subdomain_id`) REFERENCES `subdomain` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='域名转移域名明细表';

-- ========================================
-- 工单相关表
-- ========================================

-- 工单表
DROP TABLE IF EXISTS `ticket`;
CREATE TABLE `ticket` (
    `id` BIGINT NOT NULL COMMENT '工单ID',
    `user_id` BIGINT NOT NULL COMMENT '提交用户ID',
    `category` VARCHAR(50) NOT NULL COMMENT '工单分类',
    `title` VARCHAR(200) NOT NULL COMMENT '标题',
    `content` TEXT NOT NULL COMMENT '内容',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-待处理, 1-处理中, 2-待用户回复, 3-已关闭',
    `priority` TINYINT NOT NULL DEFAULT 0 COMMENT '优先级：0-普通, 1-重要, 2-紧急',
    `last_reply_time` DATETIME NULL COMMENT '最后回复时间',
    `closed_time` DATETIME NULL COMMENT '关闭时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_category` (`category`),
    KEY `idx_created_at` (`created_at`),
    CONSTRAINT `fk_ticket_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单表';

-- 工单回复表
DROP TABLE IF EXISTS `ticket_reply`;
CREATE TABLE `ticket_reply` (
    `id` BIGINT NOT NULL COMMENT '回复ID',
    `ticket_id` BIGINT NOT NULL COMMENT '工单ID',
    `user_id` BIGINT NULL COMMENT '回复用户ID（用户回复时填写）',
    `admin_id` BIGINT NULL COMMENT '回复管理员ID（管理员回复时填写）',
    `content` TEXT NOT NULL COMMENT '回复内容',
    `is_internal` TINYINT NOT NULL DEFAULT 0 COMMENT '是否内部备注：0-否, 1-是',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_ticket_id` (`ticket_id`),
    KEY `idx_created_at` (`created_at`),
    CONSTRAINT `fk_ticket_reply_ticket` FOREIGN KEY (`ticket_id`) REFERENCES `ticket` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单回复表';

-- ========================================
-- 消息相关表
-- ========================================

-- 站内消息表
DROP TABLE IF EXISTS `message`;
CREATE TABLE `message` (
    `id` BIGINT NOT NULL COMMENT '消息ID',
    `title` VARCHAR(200) NOT NULL COMMENT '标题',
    `content` TEXT NOT NULL COMMENT '内容',
    `type` VARCHAR(50) NOT NULL COMMENT '消息类型：announcement-公告, audit-审核结果, ticket-工单回复, system-系统通知, risk-风控提醒',
    `tags` VARCHAR(255) NULL COMMENT '标签（逗号分隔）',
    `target_type` TINYINT NOT NULL DEFAULT 0 COMMENT '目标类型：0-全部用户, 1-指定用户, 2-指定域名用户',
    `send_email` TINYINT NOT NULL DEFAULT 0 COMMENT '是否发送邮件：0-否, 1-是',
    `publish_time` DATETIME NULL COMMENT '发布时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_type` (`type`),
    KEY `idx_publish_time` (`publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内消息表';

-- 用户消息关联表
DROP TABLE IF EXISTS `user_message`;
CREATE TABLE `user_message` (
    `id` BIGINT NOT NULL COMMENT '关联ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `message_id` BIGINT NOT NULL COMMENT '消息ID',
    `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读：0-未读, 1-已读',
    `read_time` DATETIME NULL COMMENT '阅读时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_message_id` (`message_id`),
    KEY `idx_is_read` (`is_read`),
    CONSTRAINT `fk_user_message_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_user_message_message` FOREIGN KEY (`message_id`) REFERENCES `message` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户消息关联表';

-- ========================================
-- 文章相关表
-- ========================================

-- 文章表
DROP TABLE IF EXISTS `article`;
CREATE TABLE `article` (
    `id` BIGINT NOT NULL COMMENT '文章ID',
    `title` VARCHAR(200) NOT NULL COMMENT '文章标题',
    `summary` VARCHAR(500) NULL COMMENT '文章摘要',
    `content` LONGTEXT NOT NULL COMMENT '文章HTML内容',
    `category` VARCHAR(20) NOT NULL COMMENT '分类：公告/活动/技术/其他',
    `visibility` TINYINT NOT NULL DEFAULT 1 COMMENT '可见性：0-隐藏, 1-公开',
    `pinned` TINYINT NOT NULL DEFAULT 0 COMMENT '是否置顶：0-否, 1-是',
    `publish_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category`),
    KEY `idx_visibility` (`visibility`),
    KEY `idx_pinned_publish_time` (`pinned`, `publish_time`),
    KEY `idx_publish_time` (`publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文章表';

-- 内容审查相关表
-- ========================================

-- 内容审查任务表
DROP TABLE IF EXISTS `content_review_task`;
CREATE TABLE `content_review_task` (
    `id` BIGINT NOT NULL COMMENT '任务ID',
    `subdomain_id` BIGINT NOT NULL COMMENT '子域名ID',
    `ns_task` TINYINT NOT NULL DEFAULT 0 COMMENT '是否为NS展开任务：0-否, 1-是',
    `task_status` TINYINT NOT NULL DEFAULT 0 COMMENT '任务状态：0-待扫描, 1-扫描中, 2-已完成, 3-失败, 4-关闭',
    `task_source` TINYINT NOT NULL DEFAULT 0 COMMENT '任务来源：0-手动, 1-DNS操作, 2-循环扫描, 3-随机扫描, 9-后台手动添加',
    `priority` INT NOT NULL DEFAULT 0 COMMENT '优先级',
    `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
    `target_prefixes` VARCHAR(1000) NULL COMMENT '本次扫描目标前缀列表，换行分隔',
    `current_url` VARCHAR(500) NULL COMMENT '当前扫描URL',
    `scanned_pages` INT NOT NULL DEFAULT 0 COMMENT '已扫描页面数',
    `scanned_bytes` BIGINT NOT NULL DEFAULT 0 COMMENT '已扫描流量字节数',
    `queued_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入队时间',
    `started_at` DATETIME NULL COMMENT '开始时间',
    `finished_at` DATETIME NULL COMMENT '完成时间',
    `next_scan_at` DATETIME NULL COMMENT '允许开始扫描时间',
    `last_error` VARCHAR(500) NULL COMMENT '最后错误',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_content_review_task_subdomain` (`subdomain_id`),
    KEY `idx_content_review_task_status` (`task_status`),
    KEY `idx_content_review_task_next_scan` (`next_scan_at`),
    KEY `idx_content_review_task_status_next_queue` (`task_status`, `next_scan_at`, `queued_at`),
    KEY `idx_content_review_task_subdomain_status` (`subdomain_id`, `task_status`),
    CONSTRAINT `fk_content_review_task_subdomain` FOREIGN KEY (`subdomain_id`) REFERENCES `subdomain` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容审查任务表';

-- 内容审查扫描记录表
DROP TABLE IF EXISTS `content_scan_record`;
CREATE TABLE `content_scan_record` (
    `id` BIGINT NOT NULL COMMENT '记录ID',
    `subdomain_id` BIGINT NOT NULL COMMENT '子域名ID',
    `user_id` BIGINT NULL COMMENT '用户ID',
    `full_domain` VARCHAR(255) NOT NULL COMMENT '完整域名',
    `scan_url` VARCHAR(500) NOT NULL COMMENT '扫描URL',
    `http_status` INT NULL COMMENT 'HTTP状态码',
    `scan_result` TINYINT NOT NULL DEFAULT 0 COMMENT '扫描结果：0-通过, 1-可疑, 2-异常, 3-抓取失败, 4-违规命中',
    `keyword_hit_count` INT NOT NULL DEFAULT 0 COMMENT '违规词命中数',
    `page_count` INT NOT NULL DEFAULT 1 COMMENT '页面数',
    `traffic_bytes` BIGINT NOT NULL DEFAULT 0 COMMENT '流量消耗',
    `page_title` VARCHAR(255) NULL COMMENT '页面标题',
    `plain_text_content` MEDIUMTEXT NULL COMMENT '纯文本内容',
    `error_message` VARCHAR(500) NULL COMMENT '错误信息',
    `handled` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已处理',
    `handled_admin_id` BIGINT NULL COMMENT '处理管理员',
    `handled_at` DATETIME NULL COMMENT '处理时间',
    `scan_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '扫描时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_content_scan_record_subdomain` (`subdomain_id`),
    KEY `idx_content_scan_record_user` (`user_id`),
    KEY `idx_content_scan_record_result` (`scan_result`),
    KEY `idx_content_scan_record_handled` (`handled`),
    KEY `idx_content_scan_record_time` (`scan_time`),
    KEY `idx_content_scan_record_subdomain_result_time` (`subdomain_id`, `scan_result`, `scan_time`),
    CONSTRAINT `fk_content_scan_record_subdomain` FOREIGN KEY (`subdomain_id`) REFERENCES `subdomain` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_content_scan_record_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL,
    CONSTRAINT `fk_content_scan_record_admin` FOREIGN KEY (`handled_admin_id`) REFERENCES `admin` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容审查扫描记录表';

-- 内容审查命中片段表
DROP TABLE IF EXISTS `content_scan_hit`;
CREATE TABLE `content_scan_hit` (
    `id` BIGINT NOT NULL COMMENT '命中ID',
    `scan_record_id` BIGINT NOT NULL COMMENT '扫描记录ID',
    `keyword` VARCHAR(100) NOT NULL COMMENT '违规词',
    `snippet_content` TEXT NULL COMMENT '片段内容',
    `extended_content` MEDIUMTEXT NULL COMMENT '扩展片段内容',
    `hit_count` INT NOT NULL DEFAULT 1 COMMENT '命中次数',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_content_scan_hit_record` (`scan_record_id`),
    CONSTRAINT `fk_content_scan_hit_record` FOREIGN KEY (`scan_record_id`) REFERENCES `content_scan_record` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容审查命中片段表';

-- 在线滥用举报表
DROP TABLE IF EXISTS `abuse_report`;
CREATE TABLE `abuse_report` (
    `id` BIGINT NOT NULL COMMENT '举报ID',
    `domains` TEXT NOT NULL COMMENT '举报域名列表，逗号分隔',
    `content` VARCHAR(500) NOT NULL COMMENT '举报内容',
    `reporter_email` VARCHAR(100) NOT NULL COMMENT '举报人邮箱',
    `reporter_ip` VARCHAR(50) NOT NULL COMMENT '举报IP',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '举报时间',
    PRIMARY KEY (`id`),
    KEY `idx_reporter_email` (`reporter_email`),
    KEY `idx_reporter_ip` (`reporter_ip`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='在线滥用举报表';

-- ========================================
-- 日志相关表
-- ========================================

-- 用户登录日志表
DROP TABLE IF EXISTS `login_log`;
CREATE TABLE `login_log` (
    `id` BIGINT NOT NULL COMMENT '日志ID',
    `user_type` TINYINT NOT NULL COMMENT '用户类型：0-前台用户, 1-后台管理员',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `login_result` TINYINT NOT NULL COMMENT '登录结果：0-成功, 1-失败',
    `fail_reason` VARCHAR(255) NULL COMMENT '失败原因',
    `login_ip` VARCHAR(50) NOT NULL COMMENT '登录IP',
    `login_location` VARCHAR(100) NULL COMMENT 'IP属地',
    `user_agent` VARCHAR(500) NULL COMMENT '用户代理',
    `login_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_type_user_id` (`user_type`, `user_id`),
    KEY `idx_login_result` (`login_result`),
    KEY `idx_login_time` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户登录日志表';

-- 操作审计日志表
DROP TABLE IF EXISTS `audit_log`;
CREATE TABLE `audit_log` (
    `id` BIGINT NOT NULL COMMENT '日志ID',
    `operator_type` TINYINT NOT NULL COMMENT '操作者类型：0-前台用户, 1-后台管理员',
    `operator_id` BIGINT NOT NULL COMMENT '操作者ID',
    `operator_name` VARCHAR(50) NOT NULL COMMENT '操作者名称',
    `operation` VARCHAR(100) NOT NULL COMMENT '操作类型',
    `resource_type` VARCHAR(50) NULL COMMENT '资源类型',
    `resource_id` BIGINT NULL COMMENT '资源ID',
    `description` TEXT NULL COMMENT '操作描述',
    `ip_address` VARCHAR(50) NULL COMMENT '操作IP',
    `user_agent` VARCHAR(500) NULL COMMENT '用户代理',
    `operation_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_operator` (`operator_type`, `operator_id`),
    KEY `idx_operation` (`operation`),
    KEY `idx_resource` (`resource_type`, `resource_id`),
    KEY `idx_operation_time` (`operation_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作审计日志表';

-- ========================================
-- GitHub 账号绑定表（高级域名注册）
-- ========================================

DROP TABLE IF EXISTS `user_github_binding`;
CREATE TABLE `user_github_binding` (
    `id` BIGINT NOT NULL COMMENT '绑定ID',
    `user_id` BIGINT NOT NULL COMMENT '站内用户ID',
    `github_id` BIGINT NOT NULL COMMENT 'GitHub用户ID',
    `github_login` VARCHAR(100) NOT NULL COMMENT 'GitHub用户名',
    `github_name` VARCHAR(255) NULL COMMENT 'GitHub显示名称',
    `github_email` VARCHAR(255) NULL COMMENT 'GitHub公开邮箱',
    `github_avatar_url` VARCHAR(500) NULL COMMENT 'GitHub头像URL',
    `github_profile_url` VARCHAR(500) NULL COMMENT 'GitHub主页URL',
    `github_bio` VARCHAR(500) NULL COMMENT 'GitHub简介',
    `github_company` VARCHAR(255) NULL COMMENT 'GitHub公司',
    `github_location` VARCHAR(255) NULL COMMENT 'GitHub位置',
    `github_blog` VARCHAR(500) NULL COMMENT 'GitHub博客',
    `github_node_id` VARCHAR(100) NULL COMMENT 'GitHub Node ID',
    `github_type` VARCHAR(50) NULL COMMENT 'GitHub账号类型',
    `github_public_repos` INT NULL COMMENT 'GitHub公开仓库数',
    `github_followers` INT NULL COMMENT 'GitHub粉丝数',
    `github_following` INT NULL COMMENT 'GitHub关注数',
    `github_created_at` DATETIME NOT NULL COMMENT 'GitHub账号注册时间',
    `raw_profile_json` LONGTEXT NULL COMMENT 'GitHub原始用户信息(JSON)',
    `bound_at` DATETIME NOT NULL COMMENT '绑定时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    UNIQUE KEY `uk_github_id` (`github_id`),
    KEY `idx_github_login` (`github_login`),
    CONSTRAINT `fk_github_binding_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户GitHub账号绑定表';

-- ========================================
-- 系统配置表
-- ========================================

-- 系统配置表
DROP TABLE IF EXISTS `system_config`;
CREATE TABLE `system_config` (
    `id` BIGINT NOT NULL COMMENT '配置ID',
    `config_key` VARCHAR(100) NOT NULL COMMENT '配置键',
    `config_value` TEXT NULL COMMENT '配置值',
    `config_type` VARCHAR(50) NOT NULL COMMENT '配置类型：string, number, boolean, json, text',
    `category` VARCHAR(50) NOT NULL COMMENT '配置分类',
    `description` VARCHAR(255) NULL COMMENT '配置描述',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序顺序，数值越小越靠前',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`),
    KEY `idx_category` (`category`),
    KEY `idx_sort_order` (`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

-- 仪表盘DNS地理统计快照表
DROP TABLE IF EXISTS `dns_location_stat`;
CREATE TABLE `dns_location_stat` (
    `id` BIGINT NOT NULL COMMENT 'ID',
    `task_id` BIGINT NOT NULL COMMENT '所属更新任务ID',
    `location_key` VARCHAR(255) NOT NULL COMMENT '位置唯一键',
    `country` VARCHAR(100) NULL COMMENT '国家',
    `province` VARCHAR(100) NULL COMMENT '省份/州',
    `city` VARCHAR(100) NULL COMMENT '城市',
    `district` VARCHAR(100) NULL COMMENT '区县/区域',
    `isp` VARCHAR(100) NULL COMMENT '运营商',
    `location_label` VARCHAR(255) NOT NULL COMMENT '位置显示文案',
    `longitude` DECIMAL(10,6) NOT NULL COMMENT '经度',
    `latitude` DECIMAL(10,6) NOT NULL COMMENT '纬度',
    `ip_count` INT NOT NULL DEFAULT 0 COMMENT '聚合IP数量',
    `domain_count` INT NOT NULL DEFAULT 0 COMMENT '聚合域名数量',
    `domain_samples` VARCHAR(1000) NULL COMMENT '域名样本，逗号分隔',
    `website_record_count` INT NOT NULL DEFAULT 0 COMMENT '建站类DNS记录数量',
    `mail_record_count` INT NOT NULL DEFAULT 0 COMMENT '邮件类DNS记录数量',
    `txt_record_count` INT NOT NULL DEFAULT 0 COMMENT 'TXT类DNS记录数量',
    `ns_record_count` INT NOT NULL DEFAULT 0 COMMENT 'NS类DNS记录数量',
    `other_record_count` INT NOT NULL DEFAULT 0 COMMENT '其他类DNS记录数量',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_dns_location_stat_task` (`task_id`),
    KEY `idx_dns_location_stat_location_key` (`location_key`),
    KEY `idx_dns_location_stat_ip_count` (`ip_count`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='仪表盘DNS地理统计快照表';

-- 仪表盘DNS地理统计更新任务表
DROP TABLE IF EXISTS `dns_location_refresh_task`;
CREATE TABLE `dns_location_refresh_task` (
    `id` BIGINT NOT NULL COMMENT '任务ID',
    `trigger_type` TINYINT NOT NULL DEFAULT 0 COMMENT '触发方式：0-定时, 1-手动',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-待执行, 1-执行中, 2-成功, 3-失败',
    `started_at` DATETIME NULL COMMENT '开始时间',
    `finished_at` DATETIME NULL COMMENT '结束时间',
    `last_success_at` DATETIME NULL COMMENT '最近成功时间',
    `next_run_at` DATETIME NULL COMMENT '预计下次执行时间',
    `total_records` INT NOT NULL DEFAULT 0 COMMENT '扫描记录数',
    `resolved_ips` INT NOT NULL DEFAULT 0 COMMENT '成功解析出的唯一IP数',
    `location_count` INT NOT NULL DEFAULT 0 COMMENT '落点数量',
    `processed_records` INT NOT NULL DEFAULT 0 COMMENT '已处理记录数',
    `progress_percent` DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '进度百分比',
    `message` VARCHAR(500) NULL COMMENT '状态信息',
    `error_message` VARCHAR(1000) NULL COMMENT '错误信息',
    `log_text` MEDIUMTEXT NULL COMMENT '实时日志文本',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_dns_location_refresh_task_status` (`status`),
    KEY `idx_dns_location_refresh_task_created` (`created_at`),
    KEY `idx_dns_location_refresh_task_success` (`last_success_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='仪表盘DNS地理统计更新任务表';

-- ========================================
-- ========================================

-- 批量部署配置表（单行）
DROP TABLE IF EXISTS `batch_deploy_config`;
CREATE TABLE `batch_deploy_config` (
    `id` BIGINT NOT NULL DEFAULT 1 COMMENT '配置ID（固定为1）',
    `domain_owner_uid` VARCHAR(32) NULL COMMENT '域名存放账号UID',
    `vercel_token` VARCHAR(512) NULL COMMENT 'Vercel Token',
    `task_interval` VARCHAR(64) NULL COMMENT '任务执行间隔，如 10s、30s-2m、1h-2h，空表示无间隔',
    `runner_status` TINYINT NOT NULL DEFAULT 0 COMMENT '运行状态：0-空闲, 1-运行中',
    `current_task_id` BIGINT NULL COMMENT '当前执行的任务ID',
    `stop_requested` TINYINT NOT NULL DEFAULT 0 COMMENT '是否请求停止：0-否, 1-是',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='批量部署配置表';

-- 批量部署任务表
DROP TABLE IF EXISTS `batch_deploy_task`;
CREATE TABLE `batch_deploy_task` (
    `id` BIGINT NOT NULL COMMENT '任务ID',
    `domain` VARCHAR(255) NOT NULL COMMENT '站内域名（完整域名）',
    `zip_file_name` VARCHAR(255) NOT NULL COMMENT '存储的zip文件名',
    `original_zip_name` VARCHAR(255) NULL COMMENT '原始上传文件名',
    `project_name` VARCHAR(128) NOT NULL COMMENT 'Vercel 项目名称（任务配置）',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '执行顺序（越小越优先）',
    `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：0-禁用, 1-启用',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '任务状态：0-禁用, 1-待执行, 2-执行中, 3-成功, 4-失败',
    `vercel_project_id` VARCHAR(64) NULL COMMENT 'Vercel 项目ID',
    `vercel_project_name` VARCHAR(128) NULL COMMENT 'Vercel 项目名称',
    `vercel_deployment_id` VARCHAR(64) NULL COMMENT 'Vercel 部署ID',
    `vercel_deployment_url` VARCHAR(512) NULL COMMENT 'Vercel 部署URL',
    `subdomain_id` BIGINT NULL COMMENT '创建的站内子域名ID',
    `last_error` VARCHAR(1000) NULL COMMENT '最近错误信息',
    `started_at` DATETIME NULL COMMENT '开始执行时间',
    `finished_at` DATETIME NULL COMMENT '完成时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_batch_deploy_task_status` (`enabled`, `status`, `sort_order`),
    KEY `idx_batch_deploy_task_domain` (`domain`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='批量部署任务表';

-- 批量部署日志表
DROP TABLE IF EXISTS `batch_deploy_log`;
CREATE TABLE `batch_deploy_log` (
    `id` BIGINT NOT NULL COMMENT '日志ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `level` VARCHAR(16) NOT NULL DEFAULT 'info' COMMENT '日志级别：info/warn/error',
    `message` TEXT NOT NULL COMMENT '日志内容',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_batch_deploy_log_task` (`task_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='批量部署日志表';

-- 插入默认批量部署配置
INSERT INTO `batch_deploy_config` (`id`, `domain_owner_uid`, `vercel_token`, `runner_status`, `stop_requested`) VALUES
(1, NULL, NULL, 0, 0);

-- ========================================
-- ========================================

DROP TABLE IF EXISTS `batch_add_domain_config`;
CREATE TABLE `batch_add_domain_config` (
    `id` BIGINT NOT NULL DEFAULT 1 COMMENT '配置ID（固定为1）',
    `certd_api_url` VARCHAR(512) NULL COMMENT 'Certd API 地址',
    `certd_key_id` VARCHAR(128) NULL COMMENT 'Certd OpenKey keyId',
    `certd_key_secret` VARCHAR(512) NULL COMMENT 'Certd OpenKey keySecret',
    `certd_ssl_provider` VARCHAR(64) NULL COMMENT '证书颁发机构',
    `certd_acme_account_access_id` BIGINT NULL COMMENT 'Certd ACME 账号授权 ID',
    `cname_verify_interval_seconds` INT NOT NULL DEFAULT 30 COMMENT 'CNAME 生效检测间隔（秒）',
    `cname_verify_max_attempts` INT NOT NULL DEFAULT 20 COMMENT 'CNAME 生效检测最大次数',
    `task_interval` VARCHAR(64) NULL COMMENT '任务执行间隔，如 10s、30s-2m、1h-2h，空表示无间隔',
    `auto_disable_cert_cname` TINYINT NOT NULL DEFAULT 0 COMMENT '自动停用证书CNAME：0-否, 1-是（执行下一条任务时暂停上一条的 _acme-challenge CNAME）',
    `random_use_lets_encrypt` TINYINT NOT NULL DEFAULT 0 COMMENT '随机使用Let''s Encrypt：0-否, 1-是（签发时随机选择原流程或Let''s Encrypt，LE 使用默认 ACME 账号 id=1）',
    `runner_status` TINYINT NOT NULL DEFAULT 0 COMMENT '运行状态：0-空闲, 1-运行中',
    `current_task_id` BIGINT NULL COMMENT '当前执行的任务ID',
    `stop_requested` TINYINT NOT NULL DEFAULT 0 COMMENT '是否请求停止：0-否, 1-是',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='批量添加域名配置表';

DROP TABLE IF EXISTS `batch_add_domain_task`;
CREATE TABLE `batch_add_domain_task` (
    `id` BIGINT NOT NULL COMMENT '任务ID',
    `uid` VARCHAR(32) NOT NULL COMMENT '域名存放账号UID',
    `root_domain_id` BIGINT NOT NULL COMMENT '根域名ID',
    `prefix` VARCHAR(128) NOT NULL COMMENT '域名前缀',
    `full_domain` VARCHAR(255) NOT NULL COMMENT '完整域名',
    `duration_years` INT NOT NULL DEFAULT 1 COMMENT '注册时长（年）',
    `pre_records_json` TEXT NULL COMMENT '预添加DNS记录JSON',
    `auto_apply_ssl` TINYINT NOT NULL DEFAULT 0 COMMENT '是否自动申请SSL：0-否, 1-是',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '执行顺序（越小越优先）',
    `enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：0-禁用, 1-启用',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '任务状态：0-禁用, 1-待执行, 2-执行中, 3-成功, 4-失败, 5-跳过',
    `subdomain_id` BIGINT NULL COMMENT '创建的站内子域名ID',
    `ssl_status` TINYINT NOT NULL DEFAULT 0 COMMENT 'SSL状态：0-无, 1-申请中, 2-成功, 3-失败, 4-跳过',
    `certd_cname_record_id` BIGINT NULL COMMENT 'Certd CNAME 记录ID',
    `certd_cert_id` BIGINT NULL COMMENT 'Certd 证书ID',
    `last_error` VARCHAR(1000) NULL COMMENT '最近错误信息',
    `started_at` DATETIME NULL COMMENT '开始执行时间',
    `finished_at` DATETIME NULL COMMENT '完成时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_batch_add_domain_task_status` (`enabled`, `status`, `sort_order`),
    KEY `idx_batch_add_domain_task_domain` (`full_domain`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='批量添加域名任务表';

DROP TABLE IF EXISTS `batch_add_domain_log`;
CREATE TABLE `batch_add_domain_log` (
    `id` BIGINT NOT NULL COMMENT '日志ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID，0表示全局日志',
    `level` VARCHAR(16) NOT NULL DEFAULT 'info' COMMENT '日志级别：info/warn/error',
    `message` TEXT NOT NULL COMMENT '日志内容',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_batch_add_domain_log_task` (`task_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='批量添加域名日志表';

INSERT INTO `batch_add_domain_config` (`id`, `runner_status`, `stop_requested`, `cname_verify_interval_seconds`, `cname_verify_max_attempts`) VALUES
(1, 0, 0, 30, 20);

-- ========================================
-- 初始数据插入
-- ========================================

-- 插入默认管理员账号
-- 用户名: admin, 密码: 123456 (BCrypt)
INSERT INTO `admin` (`id`, `username`, `email`, `password`, `role`, `status`) VALUES 
(1, 'admin', 'admin@dnsneko.com', '$2a$10$rc3oQ0uvNAtgdNnSnZQbkeguNdsUmf2KkBGk7BcMZR7G8jpb4TdT2', 2, 0);

-- 插入系统配置
INSERT INTO `system_config` (`id`, `config_key`, `config_value`, `config_type`, `category`, `description`, `sort_order`) VALUES
-- 基础配置
(1, 'site_name', 'DnsNeko', 'text', 'basic', '网站名称', 1),
(2, 'site_url', 'https://dnsneko.com', 'text', 'basic', '网站地址', 2),
(3, 'site_description', '免费域名分发', 'text', 'basic', '网站描述', 3),

-- 登陆注册
(10, 'allow_register', 'true', 'boolean', 'register', '开放用户注册', 10),
(14, 'login_verification_enabled', 'false', 'boolean', 'register', '禁用密码登录', 14),
(15, 'allow_user_two_factor', 'false', 'boolean', 'register', '允许用户启用TOTP', 15),
(16, 'admin_login_verification_enabled', 'false', 'boolean', 'admin-account', '后台使用验证码/OTP代码登录', 16),
(17, 'email_change_interval_days', '30', 'number', 'register', '邮箱修改间隔天数', 17),
(11, 'username_blocked_words', 'admin,administrator,root,system,official,fuck,xijinping,maozedong,dengxiaoping,china,taiwan,nmsl,cnm,shit,DnsNeko,123456,456789', 'text', 'register', '用户名屏蔽词(逗号或换行分隔)', 11),
(12, 'allow_all_email_register', 'true', 'boolean', 'register', '允许所有邮箱注册', 12),
(13, 'allowed_email_suffixes', '@qq.com,@163.com,@gmail.com', 'text', 'register', '支持的邮箱后缀(逗号或换行分隔)', 13),
(18, 'register_email_blacklist', '', 'text', 'register', '注册邮箱黑名单(格式：邮箱:原因,逗号或换行分隔)', 18),

-- 域名配置
(20, 'max_domains_per_user', '20', 'number', 'domain', '新注册账号默认域名数量上限', 20),
(21, 'max_daily_applications', '5', 'number', 'domain', '每账号每日最大申请次数', 21),
(22, 'prefix_length_range', '2-63', 'text', 'domain', '域名前缀长度范围', 22),
(23, 'expired_domain_retention_days', '30', 'number', 'domain', '子域名到期保留天数', 23),
(24, 'subdomain_dns_record_limit', '100', 'number', 'domain', '子域名DNS记录数量上限', 24),
(25, 'allow_special_chars', 'false', 'boolean', 'domain', '允许申请特殊字符域名', 25),
(26, 'require_application_reason', 'true', 'boolean', 'domain', '申请必填用途说明', 26),
(27, 'auto_review', 'false', 'boolean', 'domain', '自动审核', 27),
(28, 'auto_review_blocked_words', '*,@,_,admin,root,system,support,edu,inc,nic,gov,register,cctld,vpn,btc,usdt,kefu,hack,91,vip,jp,baidu,aliyun,alicloud,cloudflare,tg,tencentcloud,tencent,chatgpt,openai,github,vercel,google,gmail,outlook,mail,pay,qq,fuck,shit,sb,cnm,nmsl,china,996,中国,台湾,共产党,国民,民主,人民,共产,政务,政府,公安,党,网安,傻逼,弱智,你妈,操你妈,狗日,独立,反对,抗议,革命,改革,官方,帝国,商城,网站,支付,发卡,翻墙,机场,约炮,泑,幼,童,私,色色,瑟,涩,妈逼,死妈,垃圾,操,死,智障,福利,日本,美国,狗,维尼,乳包,dmarc,verification,key,official,_github,_gitlab,_google,_facebook,_apple,_ms,domainkey,challenge,validation,verify,check,<,>,{,},[,],loli', 'text', 'domain', '自动审核屏蔽词(逗号分隔)', 28),
(29, 'black_keywords', '*,@,--,__,admin,root,system,support,www,localhost,co,ac,edu,com,net,cc,ai,top,org,inc,llc,nic,gov,register,cctld,index,home,web,blog,vpn,btc,usdt,kefu,hack,91,vip,xyz,us,jp,uk,eu,baidu,aliyun,alicloud,cloudflare,tg,tencentcloud,tencent,mihoyo,chatgpt,openai,github,vercel,google,gmail,outlook,mail,email,api,cdn,doc,docs,wiki,git,app,manage,status,portal,user,signup,register,login,sso,auth,log,logs,mirror,profile,smtp,abuse,report,reports,whois,rdap,repository,registry,repo,ftp,dashboard,console,pay,qq,fuck,shit,sb,jb,cnm,nmsl,china,996,中国,台湾,共产党,国民党,民主,政务,政府,人民政府,公安,网安,傻逼,弱智,你妈,操你妈,狗日,独立,反对,抗议,革命,改革,商城,网站,支付,翻墙,机场,约炮,泑,幼,童,私密,私人,视频,妈逼,死妈,垃圾,操,智障,福利,日本,美国,it,to,in,go,ci,eu,tw,llc,tt,os,gpt,test,ns,mx,_dmarc,default,_domainkey,_acme-challenge,_caa,_spf,_bimi,_verify,google-site-verification,facebook-domain-verification,_apple,_ms,apple-domain-verification,_dnspodcheck,alidnscheck,check,_atproto,_psl,cdn,verification,cn,zh,ys,kg,de,su,abc,dns,vps,idc,info,wiki,me,my,ice,sh,do,notice,notification,official,public,ice,wm', 'text', 'domain', '域名保留词(逗号分隔)', 29),
(30, 'domain_transfer_timeout_days', '3', 'number', 'domain', '域名转移超时时间(天)', 30),

-- 安全配置 (人机验证)
(40, 'turnstile_enabled', 'false', 'boolean', 'security', '启用人机验证', 40),
(41, 'captcha_provider', 'turnstile', 'text', 'security', '人机验证组件', 41),
(42, 'turnstile_site_key', '', 'text', 'security', 'Site Key', 42),
(43, 'turnstile_secret_key', '', 'text', 'security', 'Secret Key', 43),
(44, 'turnstile_pages', '[]', 'json', 'security', '启用人机验证的页面', 44),

-- 其他配置
(45, 'frontend_abuse_report_enabled', 'false', 'boolean', 'other', '启用前台在线举报', 45),
(46, 'frontend_login_notice_enabled', 'false', 'boolean', 'other', '启用前台登录公告', 46),
(47, 'frontend_login_notice_content', '', 'text', 'other', '前台登录公告内容(支持HTML)', 47),
(48, 'frontend_scroll_notice_enabled', 'false', 'boolean', 'other', '启用前台滚动通知', 48),
(49, 'frontend_scroll_notice_content', '', 'text', 'other', '前台滚动通知内容(支持HTML)', 49),
(95, 'frontend_dns_query_stats_enabled', 'false', 'boolean', 'other', '启用前台DNS查询统计', 46),
(90, 'dns_api_enabled', 'false', 'boolean', 'other', '启用DNS API', 60),
(91, 'dns_api_account_rate_limit', '30', 'number', 'other', 'DNS API账号限速(窗口内请求数)', 61),
(92, 'dns_api_ip_rate_limit', '60', 'number', 'other', 'DNS API IP限速(窗口内请求数)', 62),
(93, 'dns_api_rate_limit_window_seconds', '60', 'number', 'other', 'DNS API限速窗口秒数', 63),
(94, 'self_service_verification_enabled', 'false', 'boolean', 'other', '启用自助验证', 64),

-- 商店配置
(96, 'shop_enabled', 'false', 'boolean', 'shop', '启用商店功能', 1),
(97, 'shop_promotion_enabled', 'false', 'boolean', 'shop', '启用推广功能', 2),
(98, 'shop_promotion_stars_min', '5', 'number', 'shop', '推广给予Stars最小值', 3),
(99, 'shop_promotion_stars_max', '20', 'number', 'shop', '推广给予Stars最大值', 4),
(100, 'shop_price_domain_quota', '50', 'number', 'shop', '提升域名数量单价(Stars/个)', 5),
(101, 'shop_price_domain_renew_year', '30', 'number', 'shop', '域名提前续期单价(Stars/域名/年)', 6),
(102, 'shop_price_self_verification_unlock', '100', 'number', 'shop', '解锁自助验证价格(Stars)', 7),
(103, 'shop_invite_enabled', 'false', 'boolean', 'shop', '启用邀请功能', 8),
(104, 'shop_invite_stars_inviter', '10', 'number', 'shop', '邀请人给予Stars数量', 9),
(105, 'shop_invite_stars_invitee', '5', 'number', 'shop', '被邀请人给予Stars数量', 10),

-- 邮件配置
(50, 'mail_enabled', 'false', 'boolean', 'mail', '启用邮件功能', 50),
(51, 'mail_push_events', 'register_success,login_success,account_status_changed,security_settings_changed,domain_apply,domain_audit_result,domain_forbidden_notice,domain_status_abnormal,domain_status_restore,domain_renew_success,ticket_create,ticket_reply,ticket_closed,dns_api_changed,domain_renewable_reminder,domain_will_expire_reminder,domain_expired_reminder,domain_cancellation_reminder,domain_transfer_notice,domain_transfer_result,content_review_violation_notice,self_service_verification_result,shop_promotion_review_result,external_domain_activated,external_domain_ns_abnormal,external_domain_ns_pending_12h,external_domain_deleted_timeout,external_domain_deleted_ns_timeout,external_domain_recover_success,external_domain_recover_notice,admin_login_success,admin_domain_apply_notice,admin_ticket_create_notice,admin_ticket_user_reply_notice,admin_user_register_notice,admin_content_review_suspicious_notice,admin_content_review_violation_notice,admin_shop_promotion_submit_notice', 'text', 'mail', '邮件推送', 51),
(52, 'smtp_host', 'smtp.example.com', 'text', 'mail', 'SMTP服务器', 52),
(53, 'smtp_port', '465', 'number', 'mail', 'SMTP端口', 53),
(54, 'smtp_username', 'noreply@example.com', 'text', 'mail', 'SMTP账号', 54),
(55, 'smtp_password', '', 'text', 'mail', 'SMTP密码/授权码', 55),
(56, 'smtp_protocol', 'smtp', 'text', 'mail', 'SMTP协议', 56),
(57, 'smtp_ssl_enabled', 'true', 'boolean', 'mail', '启用SSL连接', 57),
(58, 'mail_from_name', 'DnsNeko', 'text', 'mail', '发件人名称', 58),
(59, 'mail_template_subject', '{{title}}', 'text', 'mail', '邮件模板标题', 59),
(60, 'mail_template_content', '<style type=\"text/css\">body,table,td,p,a,div,span{margin:0;padding:0;border:0;font-size:100%;font-family:-apple-system,BlinkMacSystemFont,Roboto,Helvetica,Arial,sans-serif;line-height:1.5}body{background-color:#eef2f5;height:100%;width:100%}.email-wrapper{width:100%;background-color:#eef2f5}.email-container{max-width:500px;width:100%;margin:0 auto;background-color:#ffffff;border-radius:16px;overflow:hidden;box-shadow:0 4px 12px rgba(0,0,0,0.03)}.ExternalClass,.ReadMsgBody{width:100%;background-color:#eef2f5}a{color:#3b82f6;text-decoration:none}</style><body style=\"margin:0; padding:0; background-color:#eef2f5; font-family: -apple-system, BlinkMacSystemFont, Roboto, Helvetica, Arial, sans-serif; -webkit-font-smoothing: antialiased;\"><table width=\"100%\"border=\"0\"cellpadding=\"0\"cellspacing=\"0\"align=\"center\"bgcolor=\"#eef2f5\"style=\"background-color:#eef2f5; width:100%;\"><tr><td align=\"center\"style=\"padding: 28px 10px 32px 10px;\"><table width=\"100%\"border=\"0\"cellpadding=\"0\"cellspacing=\"0\"align=\"center\"style=\"max-width:500px; width:100%; background-color:#ffffff; border-radius:20px; overflow:hidden; box-shadow: 0 8px 20px rgba(0,0,0,0.02);\"><tr><td align=\"left\"bgcolor=\"#ffffff\"style=\"padding: 28px 32px 12px 32px;\"class=\"logo-padding\"><table width=\"100%\"border=\"0\"cellpadding=\"0\"cellspacing=\"0\"><tr><td style=\"display:flex;flex-direction: row;justify-content:center;align-items:center;\"><img src=\"https://dnsneko.com/picture/DnsNekoWB.svg\"width=100px\"></td></tr></table></td></tr><tr><td style=\"padding:8px 32px 0 32px;\" class=\"inner-padding\"><table width=\"100%\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\"><tr><td bgcolor=\"#e9edf2\" style=\"height:1px;background-color:#e9edf2;line-height:1px;font-size:0;\">&nbsp;</td></tr></table></td></tr><tr><td align=\"left\" style=\"padding:32px 32px 24px 32px;\" class=\"inner-padding\"><h1 style=\"margin:0 0 16px 0;font-size:28px;font-weight:600;color:#507383;letter-spacing:-0.02em;line-height:1.2;\">{{title}}</h1><div style=\"font-size:14px;color:#507383;line-height:1.6;margin-top:8px;\" class=\"content-text\">{{content}}</div></td></tr><tr><td align=\"right\" style=\"padding:32px 32px 24px 32px;color:#507383;font-size:12px;line-height:1.4;\" class=\"inner-padding\"><div style=\"font-size:20px;font-weight:bold;\">—— DnsNeko</div><div><a href=\"mailto:support@dnsneko.com\">Support@DnsNeko.com</a></div></td></tr><tr><td style=\"padding:0 32px;\" class=\"inner-padding\"><table width=\"100%\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\"><tr><td bgcolor=\"#eef2f5\" style=\"height:1px;background-color:#eef2f5;line-height:1px;font-size:0;\">&nbsp;</td></tr></table></td></tr><tr><td align=\"center\" bgcolor=\"#fafcff\" style=\"background-color:#fafcff;padding:28px 32px 32px 32px;border-top:2px dashed rgba(125,136,140,0.15);\" class=\"footer-padding\"><table width=\"100%\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\"><tr><td align=\"center\" style=\"padding-bottom:18px;\"><div style=\"margin:12px 0;color:#6a8895;font-size:12px;\" class=\"content-text\">此邮件由系统自动发送， <br />通过 <a href=\"https://dnsneko.com/user/profile\">个人资料页面</a> 管理邮件偏好设置</div><div style=\"font-size:13px; color:#5b6e8c;\"><a href=\"https://dnsneko.com\"style=\"color:#5b6e8c; text-decoration:none; margin:0 10px; font-weight:400;\">访问站点</a><span style=\"color:#cbd5e1;\">|</span><a href=\"https://dnsneko.com/agreement\"style=\"color:#5b6e8c; text-decoration:none; margin:0 10px;\">用户协议</a><span style=\"color:#cbd5e1;\">|</span><a href=\"https://dnsneko.com/privacy\"style=\"color:#5b6e8c; text-decoration:none; margin:0 10px;\">隐私政策</a></div></td></tr><tr><td align=\"center\"style=\"padding-top: 8px;\"><p style=\"font-size:12px; color:#7e8c9e; line-height:1.5; margin:0; text-align:center;\">&copy;2026 DnsNeko·All Rights Reserved.</p></td></tr></table></td></tr></table></td></tr></table></body>', 'text', 'mail', '邮件模板内容(HTML，支持{{title}}和{{content}}占位符)', 60),

-- 内容审查配置
(300, 'content_review_enabled', 'false', 'boolean', 'content_review', '启用内容审查', 300),
(301, 'content_review_timeout_seconds', '15', 'number', 'content_review', '单次扫描超时时间(秒)', 301),
(302, 'content_review_pass_record_retention', '20', 'number', 'content_review', '每个子域名保留通过记录数量', 302),
(303, 'content_review_scan_mode', '1', 'number', 'content_review', '扫描模式：1-DNS操作后扫描, 2-循环扫描, 3-随机扫描', 303),
(304, 'content_review_ns_scan_mode', '1', 'number', 'content_review', 'NS记录扫描模式：1-前缀列表, 2-crt.sh, 3-crt.sh+前缀列表', 304),
(305, 'content_review_subdomain_prefixes', '@,www', 'text', 'content_review', '扫描前缀列表', 305),
(306, 'content_review_operation_delay_seconds', '10', 'number', 'content_review', '操作后延时入队秒数', 306),
(307, 'content_review_ns_operation_delay_minutes', '5', 'number', 'content_review', 'NS记录操作后延时扫描分钟数', 307),
(308, 'content_review_ns_crt_proxy_enabled', 'false', 'boolean', 'content_review', 'crt.sh请求是否使用代理', 308),
(309, 'content_review_ns_crt_retry_count', '0', 'number', 'content_review', 'crt.sh请求失败重试次数', 309),
(310, 'content_review_ns_crt_max_domain_count', '20', 'number', 'content_review', 'crt.sh最大扫描域名数量', 310),
(311, 'content_review_min_task_count', '3', 'number', 'content_review', '任务列表最低数量', 311),
(312, 'content_review_min_task_interval_seconds', '10', 'number', 'content_review', '每次补充任务最小间隔秒数', 312),
(313, 'content_review_auto_paths', '/,/index', 'text', 'content_review', '自动扫描路径列表', 313),
(314, 'content_review_suspicious_threshold', '3', 'number', 'content_review', '标记可疑的命中阈值', 314),
(315, 'content_review_violation_threshold', '15', 'number', 'content_review', '标记违规的命中阈值', 315),
(316, 'content_review_violation_action', '0', 'number', 'content_review', '违规命中后的处理动作', 316),
(317, 'content_review_redirect_follow_enabled', 'true', 'boolean', 'content_review', '是否跟随重定向', 317),
(318, 'content_review_url_follow_enabled', 'false', 'boolean', 'content_review', '是否跟随站内URL', 318),
(319, 'content_review_max_url_follow_count', '5', 'number', 'content_review', '每域名最大跟随URL数量', 319),
(320, 'content_review_redirect_max_count', '3', 'number', 'content_review', '最大重定向跟随次数', 320),
(321, 'content_review_proxy_enabled', 'false', 'boolean', 'content_review', '启用代理', 321),
(322, 'content_review_proxy_provider', 'brightdata', 'text', 'content_review', '代理服务商', 322),
(323, 'content_review_proxy_host', 'brd.superproxy.io', 'text', 'content_review', '代理主机', 323),
(324, 'content_review_proxy_port', '33335', 'number', 'content_review', '代理端口', 324),
(325, 'content_review_proxy_username', 'brd-customer-hl_6be6183b-zone-dnsneko_content_review', 'text', 'content_review', '代理用户名', 325),
(326, 'content_review_proxy_password', '', 'text', 'content_review', '代理密码', 326),
(327, 'content_review_keywords', '2g1c,2 girls 1 cup,acrotomophilia,alabama hot pocket,alaskan pipeline,anal,anilingus,anus,apeshit,arsehole,ass,asshole,assmunch,auto erotic,autoerotic,babeland,baby batter,baby juice,ball gag,ball gravy,ball kicking,ball licking,ball sack,ball sucking,bangbros,bangbus,bareback,barely legal,barenaked,bastard,bastardo,bastinado,bbw,bdsm,beaner,beaners,beaver cleaver,beaver lips,beastiality,bestiality,big black,big breasts,big knockers,big tits,bimbos,birdlock,bitch,bitches,black cock,blonde action,blonde on blonde action,blowjob,blow job,blow your load,blue waffle,blumpkin,bollocks,bondage,boner,boob,boobs,booty call,brown showers,brunette action,bukkake,bulldyke,bullet vibe,bullshit,bung hole,bunghole,busty,butt,buttcheeks,butthole,camel toe,camgirl,camslut,camwhore,carpet muncher,carpetmuncher,chocolate rosebuds,cialis,circlejerk,cleveland steamer,clit,clitoris,clover clamps,clusterfuck,cock,cocks,coprolagnia,coprophilia,cornhole,coon,coons,creampie,cum,cumming,cumshot,cumshots,cunnilingus,cunt,darkie,date rape,daterape,deep throat,deepthroat,dendrophilia,dick,dildo,dingleberry,dingleberries,dirty pillows,dirty sanchez,doggie style,doggiestyle,doggy style,doggystyle,dog style,dolcett,domination,dominatrix,dommes,donkey punch,double dong,double penetration,dp action,dry hump,dvda,eat my ass,ecchi,ejaculation,erotic,erotism,escort,eunuch,fag,faggot,fecal,felch,fellatio,feltch,female squirting,femdom,figging,fingerbang,fingering,fisting,foot fetish,footjob,frotting,fuck,fuck buttons,fuckin,fucking,fucktards,fudge packer,fudgepacker,futanari,gangbang,gang bang,gay sex,genitals,giant cock,girl on,girl on top,girls gone wild,goatcx,goatse,god damn,gokkun,golden shower,goodpoop,goo girl,goregasm,grope,group sex,g-spot,guro,hand job,handjob,hard core,hardcore,hentai,homoerotic,honkey,hooker,horny,hot carl,hot chick,how to kill,how to murder,huge fat,humping,incest,intercourse,jack off,jail bait,jailbait,jelly donut,jerk off,jigaboo,jiggaboo,jiggerboo,jizz,juggs,kike,kinbaku,kinkster,kinky,knobbing,leather restraint,leather straight jacket,lemon party,livesex,lolita,lovemaking,make me come,male squirting,masturbate,masturbating,masturbation,menage a trois,milf,missionary position,mong,motherfucker,mound of venus,mr hands,muff diver,muffdiving,nambla,nawashi,negro,neonazi,nigga,nigger,nig nog,nimphomania,nipple,nipples,nsfw,nsfw images,nude,nudity,nutten,nympho,nymphomania,octopussy,omorashi,one cup two girls,one guy one jar,orgasm,orgy,paedophile,paki,panties,panty,pedobear,pedophile,pegging,penis,phone sex,piece of shit,pikey,pissing,piss pig,pisspig,playboy,pleasure chest,pole smoker,ponyplay,poof,poon,poontang,punany,poop chute,poopchute,porn,porno,pornography,prince albert piercing,pthc,pubes,pussy,queaf,queef,quim,raghead,raging boner,rape,raping,rapist,rectum,reverse cowgirl,rimjob,rimming,rosy palm,rosy palm and her 5 sisters,rusty trombone,sadism,santorum,scat,schlong,scissoring,semen,sex,sexcam,sexo,sexy,sexual,sexually,sexuality,shaved beaver,shaved pussy,shemale,shibari,shit,shitblimp,shitty,shota,shrimping,skeet,slanteye,slut,s&m,smut,snatch,snowballing,sodomize,sodomy,spastic,spic,splooge,splooge moose,spooge,spread legs,spunk,strap on,strapon,strappado,strip club,style doggy,suck,sucks,suicide girls,sultry women,swastika,swinger,tainted love,taste my,tea bagging,threesome,throating,thumbzilla,tied up,tight white,tits,titties,titty,tongue in a,topless,tosser,towelhead,tranny,tribadism,tub girl,tubgirl,tushy,twat,twink,twinkie,two girls one cup,undressing,upskirt,urethra play,urophilia,vagina,venus mound,viagra,vibrator,violet wand,vorarephilia,voyeur,voyeurweb,voyuer,vulva,wank,wetback,wet dream,white power,whore,worldsex,wrapping men,wrinkled starfish,yaoi,yellow showers,yiffy,zoophilia,g スポット,s ＆ m,sm女王,アジアのかわいい女の子,アスホール,アナリングス,アナル,いたずら,イラマチオ,エクスタシー,エスコート,エッチ,エロティズム,エロティック,オーガズム,オカマ,おしっこ,おしり,オシリ,おしりのあな,おっぱい,オッパイ,オナニー,オマンコ,おもらし,お尻,カーマスートラ,カント,クリトリス,グループ・セックス,グロ,クンニリングス,ゲイ・セックス,ゲイボーイ,ゴールデンシャワー,コカイン,ゴックン,サディズム,しばり,スウィンガー,スカートの中,スカトロ,ストラップオン,ストリップ劇場,スラット,スリット,セクシーな,セクシーな 10 代,セックス,ソドミー,ちんこ,ディープ・スロート,ディック,ディルド,デートレイプ,デブ,テレフォンセックス,ドッグスタイル,トップレス,なめ,ニガー,ヌード,ネオ・ナチ,ハードコア,パイパン,バイブレーター,バック・スタイル,パンティー,ビッチ,ファック,ファンタジー,フィスト,フェティッシュ,フェラチオ,ふたなり,ぶっかけ,フック,プリンス アルバート ピアス,プレイボーイ,ベアバック,ペニス,ペニスバンド,ボーイズラブ,ボールギャグ,ぽっちゃり,ホモ,ポルノ,ポルノグラフィー,ボンテージ,マザー・ファッカー,マスターベーション,まんこ,やおい,やりまん,ラティーナ,ラバー,ランジェリー,レイプ,レズビアン,ローター,ロリータ,淫乱,陰毛,革抑制,騎上位,巨根,巨乳,強姦犯,玉なめ,玉舐め,緊縛,近親相姦,嫌い,後背位,合意の性交,拷問,殺し方,殺人事件,殺人方法,支配,児童性虐待,自己愛性,射精,手コキ,獣姦,女の子,女王様,女子高生,女装,新しいポルノ,人妻,人種,性交,正常位,生殖器,精液,挿入,足フェチ,足を広げる,大陰唇,脱衣,茶色のシャワー,中出し,潮吹き女,潮吹き男性,直腸,剃毛,貞操帯,奴隷,二穴,乳首,尿道プレイ,覗き,売春婦,縛り,噴出,糞,糞尿愛好症,糞便,平手打ち,変態,勃起する,夢精,毛深い,誘惑,幼児性愛者,裸,裸の女性,乱交,両性,両性具有,両刀,輪姦,卍,宦官,肛門,膣,강간,개새끼,개자식,개좆,개차반,거유,계집년,고자,근친,노모,니기미,뒤질래,딸딸이,때씹,또라이,뙤놈,로리타,망가,몰카,미친,미친새끼,바바리맨,변태,병신,보지,불알,빠구리,사까시,섹스,스와핑,쌍놈,씨발,씨발놈,씨팔,씹,씹물,씹빨,씹새끼,씹알,씹창,씹팔,암캐,애자,야동,야사,야애니,엄창,에로,염병,옘병,유모,육갑,은꼴,자위,자지,잡년,종간나,좆,좆만,죽일년,쥐좆,직촬,짱깨,쪽바리,창녀,포르노,하드코어,호로,화냥년,후레아들,후장,희쭈그리,福音会,中国教徒,统一教,观音法门,清海无上师,盘古,李洪志,志洪李,李宏志,轮功,法轮,轮法功,三去车仑,氵去车仑,发论工,法x功,法o功,法0功,法一轮一功,轮子功,车仑工力,法lun,fa轮,法lg,flg,fl功,falungong,大法弟子,大纪元,dajiyuan,明慧网,明慧周报,正见网,新唐人,伪火,退党,tuidang,退dang,超越红墙,自fen,真善忍,九评,9评,9ping,九ping,jiuping,藏字石,集体自杀,自sha,zi杀,suicide,titor,逢8必灾,逢八必灾,逢9必乱,逢九必乱,朱瑟里诺,根达亚文明,诺查丹玛斯,人类灭亡进程表,按照马雅历法,推背图,推bei图,济世灵文,诸世纪,电狗,电话定位器,电话拦截器,电话窃听,电话监,电话交友,电话追杀系统,电击枪,电鸡,电警棒,枪出售,枪的制,枪货到,枪决女犯,枪模,枪手,枪销售,枪械制,枪子弹,售步枪,售纯度,售单管,售弹簧刀,售防身,售狗子,售虎头,售火药,售假币,售健卫,售军用,售猎枪,售氯胺,售麻醉,售枪支,售热武,售三棱,售手枪,售五四,售一元硬,售子弹,售左轮,亚砷（酸）酐,亚砷酸钾,亚砷酸钠,亚硒酸,亚硒酸二钠,亚硒酸镁,亚硒酸钠,亚硒酸氢钠,亚硝酸乙酯,亚硝酰乙氧,氧化二丁基锡,氧化汞,氧化铊,氧化亚铊,氧氯化磷,原装弹,原子弹方法,原子弹清单,安眠酮,代血浆,普萘洛尔,呋塞米,西布曲明,胰岛素样生长因子,促红细胞生成素,地西泮,尼可刹米,甲睾酮,地奈德,莫达非尼,氯噻嗪,苯巴比妥,促性腺激素,泼尼松,麻黄草,雄烯二醇,地塞米松,新型毒品,杜冷丁,兴奋剂,海洛因,海luo因,鸦片,阿芙蓉,咖啡因,cocain,三唑仑,美沙酮,麻古,k粉,凯他敏,ketamine,冰毒,苯丙胺,大麻,爱他死,氯胺酮,甲基安非他明,吗啡,安非他命,腐败中国,三个呆婊,你办事我放心,社会主义灭亡,打倒中国,打倒共产党,打倒共产主义,打倒胡锦涛,打倒江泽民,打倒江主席,打倒李鹏,打倒罗干,打倒温家宝,打倒中共,打倒朱镕,抵制共产党,抵制共产主义,抵制胡锦涛,抵制江泽民,抵制江主席,抵制李鹏,抵制罗干,抵制温家宝,抵制中共,抵制朱镕基,灭亡中国,亡党亡国,粉碎四人帮,激流中国,特供,特贡,特共,zf大楼,殃视,贪污腐败,强制拆除,形式主义,政治风波,太子党,上海帮,北京帮,清华帮,红色贵族,权贵集团,河蟹社会,喝血社会,九风,9风,十七大,十7大,17da,九学,9学,四风,4风,双规,南街村,最淫官员,警匪,官匪,独夫民贼,官商勾结,城管暴力执法,强制捐款,毒豺,一党执政,一党专制,一党专政,专制政权,宪法法院,胡平,苏晓康,贺卫方,谭作人,焦国标,万润南,张志新,辛灝年,高勤荣,王炳章,高智晟,司马璐,刘晓竹,刘宾雁,魏京生,寻找林昭的灵魂,别梦成灰,谁是新中国,讨伐中宣部,异议人士,民运人士,启蒙派,选国家主席,民一主,min主,民竹,民珠,民猪,大赦国际,国际特赦,da选,投公,公头,宪政,平反,党章,维权,昝爱宗,宪章,08宪,08xz,抿主,敏主,人拳,人木又,人quan,renquan,中国人权,中国新民党,群体事件,群体性事件,上中央,去中央,讨说法,请愿,请命,公开信,联名上书,万人大签名,万人骚动,截访,上访,shangfang,信访,访民,集合,集会,组织集体,静坐,静zuo,jing坐,示威,示wei,游行,you行,油行,游xing,youxing,官逼民反,反party,反共,抗议,亢议,抵制,低制,底制,di制,抵zhi,dizhi,boycott,血书,焚烧中国国旗,baoluan,流血冲突,出现暴动,发生暴动,引起暴动,baodong,灭共,杀毙,罢工,霸工,罢考,罢餐,霸餐,罢参,罢饭,罢吃,罢食,罢课,罢ke,霸课,ba课,罢教,罢学,罢运,网特,网评员,网络评论员,五毛党,五毛们,5毛党,戒严,jieyan,jie严,戒yan,8的平方事件,知道64,八九年,贰拾年,2o年,20和谐年,贰拾周年,六四,六河蟹四,六百度四,六和谐四,陆四,陆肆,198964,5月35,89年春夏之交,64惨案,64时期,64运动,4事件,四事件,北京风波,学潮,学chao,xuechao,学百度潮,门安天,天按门,坦克压大学生,民主女神,历史的伤口,高自联,北高联,血洗京城,四二六社论,王丹,柴玲,沈彤,封从德,王超华,王维林,吾尔开希,吾尔开西,侯德健,阎明复,方励之,蒋捷连,丁子霖,辛灏年,蒋彦永,严家其,陈一咨,中华局域网,党的喉舌,互联网审查,当局严密封锁,新闻封锁,封锁消息,爱国者同盟,关闭所有论坛,网络封锁,金盾工程,gfw,无界浏览,无界网络,自由门,何清涟,中国的陷阱,汪兆钧,记者无疆界,境外媒体,维基百科,纽约时报,bbc中文网,华盛顿邮报,世界日报,东森新闻网,东森电视,星岛日报,wikipedia,youtube,googleblogger,美国广播公司,英国金融时报,自由亚洲,自由时报,中国时报,反分裂,威胁论,左翼联盟,钓鱼岛,保钓组织,主权,弓单,火乍,木仓,石肖,核蛋,步qiang,bao炸,爆zha,baozha,zha药,zha弹,炸dan,炸yao,zhadan,zhayao,hmtd,三硝基甲苯,六氟化铀,炸药配方,弹药配方,炸弹配方,皮箱炸弹,火药配方,人体炸弹,人肉炸弹,解放军,兵力部署,军转,军事社,8341部队,第21集团军,七大军区,7大军区,北京军区,沈阳军区,济南军区,成都军区,广州军区,南京军区,兰州军区,颜色革命,规模冲突,塔利班,基地组织,恐怖分子,恐怖份子,三股势力,印尼屠华,印尼事件,蒋公纪念歌,马英九,mayingjiu,李天羽,苏贞昌,林文漪,陈水扁,陈s扁,陈随便,阿扁,a扁,告全国同胞书,台百度湾,台完,台wan,taiwan,台弯,湾台,台湾国,台湾共和国,台军,台独,台毒,台du,taidu,twdl,一中一台,打台湾,两岸战争,攻占台湾,支持台湾,进攻台湾,占领台湾,统一台湾,收复台湾,登陆台湾,解放台湾,解放tw,解决台湾,光复民国,台湾独立,台湾问题,台海问题,台海危机,台海统一,台海大战,台海战争,台海局势,入联,入耳关,中华联邦,国民党,x民党,民进党,青天白日,闹独立,duli,fenlie,日本万岁,小泽一郎,劣等民族,汉人,汉维,维汉,维吾,吾尔,热比娅,伊力哈木,疆独,东突厥斯坦解放组织,东突解放组织,蒙古分裂分子,列确,阿旺晋美,藏人,臧人,zang人,藏民,藏m,达赖,赖达,dalai,哒赖,dl喇嘛,丹增嘉措,打砸抢,西独,藏独,葬独,臧独,藏毒,藏du,zangdu,支持zd,藏暴乱,藏青会,雪山狮子旗,啦沙,啦撒,拉sa,lasa,la萨,藏西,藏春阁,藏獨,藏独,藏独立,藏妇会,藏青会,藏字石,xizang,xi藏,x藏,西z,tibet,希葬,希藏,硒藏,稀藏,西脏,西奘,西葬,西臧,援藏,bjork,王千源,安拉,回教,回族,回回,回民,穆斯林,穆罕穆德,穆罕默德,默罕默德,伊斯兰,圣战组织,清真,清zhen,qingzhen,真主,阿拉伯,高丽棒子,韩国狗,满洲第三帝国,满狗,鞑子,江丑闻,江嫡系,江毒,江独裁,江蛤蟆,江核心,江黑心,江胡内斗,江祸心,江家帮,江绵恒,江派和胡派,江派人马,江泉集团,江人马,江三条腿,江氏集团,江氏家族,江氏政治局,江氏政治委员,江梳头,江太上,江戏子,江系人,江系人马,江宰民,江贼,江贼民,江主席,麻果丸,麻将透,麻醉弹,麻醉狗,麻醉枪,麻醉槍,麻醉药,麻醉藥,台独,台湾版假币,台湾独立,台湾国,台湾应该独立,台湾有权独立,天灭中共,中共帮凶,中共保命,中共裁,中共党文化,中共腐败,中共的血旗,中共的罪恶,中共帝国,中共独裁,中共封锁,中共封网,中共腐败,中共黑,中共黑帮,中共解体,中共近期权力斗争,中共恐惧,中共权力斗争,中共任用,中共退党,中共洗脑,中共邪教,中共政治游戏,中共邪毒素,安眠酮,代药物毒品类：血浆,普萘洛尔,呋塞米,西布曲明,testosterone,胰岛素样生长因子,促红细胞生成素,地西泮,尼可刹米,甲睾酮,adrenaline,erythropoietin,地奈德,莫达非尼,氯噻嗪,苯巴比妥,促性腺激素,泼尼松,麻黄草,雄烯二醇,地塞米松,tamoxifen,strychnine,androst,新型毒品,杜冷丁,兴奋剂,mdma,海洛因,海luo因,heroin,diamorphine,diacetylmorphine,鸦片,阿芙蓉,咖啡因,cocain,三唑仑,美沙酮,麻古,k粉,凯他敏,ketamine,冰毒,苯丙胺,cannabis,大麻,爱他死,氯胺酮,benzodiazepines,甲基安非他明,安非他命,吗啡,morphine,摇头丸,迷药,乖乖粉,narcotic,麻醉药,精神药品,针孔摄象,调查婚外情,信用卡提现,无抵押贷款,广告代理,原音铃声,借腹生子,代孕妈妈,代生孩子,代开发票,腾讯客服电话,免费索取,蚁力神,婴儿汤,售肾,刻章办,买小车,套牌车,玛雅网,个qb,送qb,用刀横向切腹,完全自杀手册,四海帮,足球投注,地下钱庄,中国复兴党,阿波罗网,曾道人,六合彩,改卷内幕,替考试,隐形耳机,出售答案,考中答案,答an,da案,资金周转,救市,股市圈钱,崩盘,资金短缺,证监会,质押贷款,小额贷款,周小川,刘明康,尚福林,孔丹,汉芯造假,杨树宽,中印边界谈判结果,喂奶门,摸nai门,酒瓶门,脱裤门,75事件,乌鲁木齐,新疆骚乱,针刺,打针,食堂涨价,饭菜涨价,h1n1,瘟疫爆发,yangjia,y佳,yang佳,杨佳,杨j,袭警,杀警,武侯祠,川b26931,贺立旗,周正毅,px项目,骂四川,家l福,家le福,加了服,龙小霞,震其国土,yuce,提前预测,地震预测,隐瞒地震,李四光预测,蟾蜍迁徙,地震来得更猛烈,八级地震毫无预报,踩踏事故,聂树斌,万里大造林,陈相贵,张丹红,尹方明,李树菲,王奉友,零八奥运艰,惨奥,奥晕,凹晕,懊运,懊孕,奥孕,奥你妈的运,反奥,628事件,weng安,wengan,翁安,瓮安事件,化工厂爆炸,讨回工资,代办发票,代办各,代办文,代办学,代办制,代辦,代表烦,代开发票,代開,代考,代理发票,代理票据,代您考,代讨债,代写毕,代写论文,代孕,代追债,考后付款,考机构,考考邓,考联盟,考前答案,考前付,考前密卷,考前预测,考试,答案,考试,作弊器,考试包过,考试保,考试答案,考试机构,考试联盟,考试枪,考试作弊,考试作弊器,考研考中,考中答案,透视功能,透视镜,透视扑,透视器,透视眼睛,透视眼镜,透视药,透视仪,打死经过,打死人,打砸办公,打砸抢,安眠酮,代血浆,普萘洛尔,呋塞米,西布曲明,testosterone,胰岛素样生长因子,促红细胞生成素,地西泮,尼可刹米,甲睾酮,adrenaline,erythropoietin,地奈德,莫达非尼,氯噻嗪,苯巴比妥,促性腺激素,泼尼松,麻黄草,雄烯二醇,地塞米松,tamoxifen,strychnine,androst,新型毒品,杜冷丁,兴奋剂,mdma,海洛因,海luo因,heroin,diamorphine,diacetylmorphine,鸦片,阿芙蓉,咖啡因,cocain,三唑仑,美沙酮,麻古,k粉,凯他敏,ketamine,冰毒,苯丙胺,cannabis,大麻,爱他死,氯胺酮,benzodiazepines,甲基安非他明,安非他命,吗啡,KC短信,KC嘉年华,短信广告,短信群发,短信群发器,小6灵通,短信商务广告,段录定,无界浏览,无界浏览器,无界,无网界,无网界浏览,无帮国,KC提示,KC网站,UP8新势力,白皮书,UP新势力,移民,易达网络卡,安魂网,罢工,罢课,纽崔莱七折,手机复制,神通加持法,全1球通,如6意通,灵动卡,答案卫星接收机,高薪养廉,考后付款,佳静安定片,航空母舰,航空售票,号码百事通,考前发放,成本价,诚信通手机商城,高利贷,联4通,黑庄,黑手党,黑车,联通贵宾卡,联总,联总这声传单,联总之声传单,高息贷款,高干子弟,恭喜你的号码,恭喜您的号码,高干子女,各个银行全称,各种发票,高官,高官互调,高官子女,喝一送一,卡号,监听王,传单,旦科,钓鱼岛,钓鱼台,当官靠后台,党校安插亲信,传九促三,客户端非法字符,刻章,大麻树脂,大麻油,大法,大法弟子,dpp大法,fa lun,falu,发抡,发抡功,洗脑,下法轮,发轮,发伦,发伦功,发仑,发沦,发纶,发论,发论功,发论公,发正念,发囵,发愣,发瞟,罚抡,罚伦,罚仑,罚沦,罚纶,罚囵,筏抡,筏轮,筏伦,筏仑,筏沦,筏纶,筏论,筏囵,伐抡,伐轮,伐伦,伐仑,伐沦,伐论,伐囵,乏抡,乏轮,乏伦,乏仑,乏沦,乏纶,乏论,乏囵,阀抡,阀伦,阀仑,阀沦,阀纶,阀论,阀囵,法 轮 功,法*功,法.轮.功,法L功,法lun功,法功,法会,法抡,法抡功,法轮,法轮大法,法轮佛法,法轮功,法伦,法仑,法沦,法纶,法论,法十轮十功,法西斯,法院,法正,法谪,法谪功,法輪,法囵,法愣,珐.輪功,珐抡,珐轮,珐伦,珐仑,珐沦,五不,五不争鸣论坛,五出三进,五套功法,邝锦文,垡抡,垡轮,垡伦,垡仑,垡沦,垡纶,垡论,垡囵,茳澤民,荭志,闳志,闵维方,氵去,氵去车仑工力,转法轮,砝抡,砝轮,砝伦,砝仑,砝沦,砝纶,真、善、忍,真理教,真善美,真善忍,砝论,砝囵,泓志,屙民,珐纶,珐论,珐囵,falun,Falundafa,fa轮,Flg,弟子,地下教会,炼功,梦网洪志,轮大,抡功,轮功,伦功,摩门教,三水法轮,三唑仑,天皇,天怒,天葬,车臣,达赖,功法,讲法,基督,基督教,护法,回教,教徒,功友,大师,达赖喇嘛,虹志,鸿志,洪传,贯通两极法,光祖,洪吟,洪哲胜,洪志,宏法,观世音,宏志,弘志,古兰经,红志,车库,经文,车仑,穴海,协警,纳米比亚,专业调查,有华龙,jq的来,电信路,党鞭,第一夫人,黄巨,荡尽天下,家元自称玉皇大帝,主席李世民,何祚庥,刘刚,不要沉默,后勤集团,食堂涨价,发国难财,浪漫邂逅,红满堂,张小洋,炸学校,子宫,叫晶晶的女孩,回派,社会黑暗,国之母,国母,国姆,东方微点,震惊全球,nowto,chengdu,徐明,六月飞雪,暴力虐待,暴力袭击,天府广场,粮荒,洗脑班,李愚蠢,中国猪,台湾猪,进化不完全的生命体,震死他们,八九,八老,爱女人,爱液,按摩棒,拔出来,爆草,包二奶,暴干,暴奸,暴乳,爆乳,暴淫,屄,被插,被操,被干,逼奸,仓井空,插暴,操逼,操黑,操烂,肏你,肏死,操死,操我,厕奴,插比,插b,插逼,插进,插你,插我,插阴,潮吹,潮喷,成人dv,成人电影,成人论坛,成人小说,成人电,成人电影,成人卡通,成人聊,成人片,成人视,成人图,成人文,成人小,成人电影,成人论坛,成人色情,成人网站,成人文学,成人小说,艳情小说,成人游戏,吃精,赤裸,抽插,扌由插,抽一插,春药,大波,大力抽送,大乳,荡妇,荡女,盗撮,多人轮,发浪,放尿,肥逼,粉穴,封面女郎,风月大陆,干死你,干穴,肛交,肛门,龟头,裹本,国产av,好嫩,豪乳,黑逼,后庭,后穴,虎骑,花花公子,换妻俱乐部,黄片,几吧,鸡吧,鸡巴,鸡奸,寂寞男,寂寞女,妓女,激情,集体淫,奸情,叫床,脚交,金鳞岂是池中物,金麟岂是池中物,精液,就去日,巨屌,菊花洞,菊门,巨奶,巨乳,菊穴,开苞,口爆,口活,口交,口射,口淫,裤袜,狂操,狂插,浪逼,浪妇,浪叫,浪女,狼友,聊性,流淫,铃木麻,凌辱,漏乳,露b,乱交,乱伦,轮暴,轮操,轮奸,裸陪,买春,美逼,美少妇,美乳,美腿,美穴,美幼,秘唇,迷奸,密穴,蜜穴,蜜液,摸奶,摸胸,母奸,奈美,奶子,男奴,内射,嫩逼,嫩女,嫩穴,捏弄,女优,炮友,砲友,喷精,屁眼,品香堂,前凸后翘,强jian,强暴,强奸处女,情趣用品,情色,拳交,全裸,群交,惹火身材,人妻,人兽,日逼,日烂,肉棒,肉逼,肉唇,肉洞,肉缝,肉棍,肉茎,肉具,揉乳,肉穴,肉欲,乳爆,乳房,乳沟,乳交,乳头,三级片,骚逼,骚比,骚女,骚水,骚穴,色逼,色界,色猫,色盟,色情网站,色区,色色,色诱,色欲,色b,少年阿宾,少修正,射爽,射颜,食精,释欲,兽奸,兽交,手淫,兽欲,熟妇,熟母,熟女,爽片,爽死我了,双臀,死逼,丝袜,丝诱,松岛枫,酥痒,汤加丽,套弄,体奸,体位,舔脚,舔阴,调教,偷欢,偷拍,推油,脱内裤,文做,我就色,无码,舞女,无修正,吸精,夏川纯,相奸,小逼,校鸡,小穴,小xue,写真,性感妖娆,性感诱惑,性虎,性饥渴,性技巧,性交,性奴,性虐,性息,性欲,胸推,穴口,学生妹,穴图,亚情,颜射,阳具,杨思敏,要射了,夜勤病栋,一本道,一夜欢,一夜情,一ye情,阴部,淫虫,阴唇,淫荡,阴道,淫电影,阴阜,淫妇,淫河,阴核,阴户,淫贱,淫叫,淫教师,阴茎,阴精,淫浪,淫媚,淫糜,淫魔,淫母,淫女,淫虐,淫妻,淫情,淫色,淫声浪语,淫兽学园,淫书,淫术炼金士,淫水,淫娃,淫威,淫亵,淫样,淫液,淫照,阴b,应召,幼交,幼男,幼女,欲火,欲女,玉女心经,玉蒲团,玉乳,欲仙欲死,玉穴,援交,原味内衣,援助交际,张筱雨,招鸡,招妓,中年美妇,抓胸,自拍,自慰,作爱,18禁,99bb,a4u,a4y,adult,amateur,anal,a片,fuck,gay片,g点,g片,hardcore,h动画,h动漫,incest,porn,secom,sexinsex,sm女王,xiao77,xing伴侣,tokyohot,婊子养的,下体,a片,内裤,浑圆,咪咪,发情,刺激,白嫩,粉嫩,兽性,风骚,呻吟,阉割,高潮,裸露,不穿,一丝不挂,脱光,干你,干死,我干,裙中性运动,乱奸,乱伦,乱伦类,乱伦小,伦理大,伦理电影,伦理毛,伦理片,裸聊,裸聊网,裸体写真,裸舞视,裸照,美女裸体,美女写真,美女上门,美艳少妇,妹按摩,妹上门,迷幻药,迷幻藥,迷昏口,迷昏药,迷昏藥,迷魂香,迷魂药,迷魂藥,迷奸粉,迷奸药,迷情粉,迷情水,迷情药,迷药,迷藥,谜奸药,骚妇,骚货,骚浪,骚女,骚嘴,色电影,色妹妹,色情表演,色情电影,色情服务,色情图片,色情小说,色情影片,色情表演,色情电影,色情服务,色情片,色视频,色小说,性伴侣,性服务,性福情,性感少,性伙伴,性交,性交视频,性交图片,性奴,性奴集中营,性虐,阴唇,阴道,阴蒂,阴户,阴间来电,阴茎,阴茎增大,阴茎助勃,阴毛,陰唇,陰道,陰戶,淫荡,淫荡美女,淫荡视频,淫荡照片,淫乱,淫靡,淫魔,淫魔舞,淫女,淫情女,淫肉,淫騷妹,淫兽,淫兽学,淫水,淫穴,morphine,摇头丸,迷药,乖乖粉,narcotic,麻醉药,精神药品,爱女人,爱液,按摩棒,拔出来,爆草,包二奶,暴干,暴奸,暴乳,爆乳,暴淫,屄,被操,被插,被干,逼奸,仓井空,插暴,操逼,操黑,操烂,肏你,肏死,操死,操我,厕奴,插比,插b,插逼,插进,插你,插我,插阴,潮吹,潮喷,成人电影,成人论坛,成人色情,成人网站,成人文学,成人小说,艳情小说,成人游戏,吃精,赤裸,抽插,扌由插,抽一插,春药,大波,大力抽送,大乳,荡妇,荡女,盗撮,多人轮,发浪,放尿,肥逼,粉穴,封面女郎,风月大陆,干死你,干穴,肛交,肛门,龟头,裹本,国产av,好嫩,豪乳,黑逼,后庭,后穴,虎骑,花花公子,换妻俱乐部,黄片,几吧,鸡吧,鸡巴,鸡奸,寂寞男,寂寞女,妓女,激情,集体淫,奸情,叫床,脚交,金鳞岂是池中物,金麟岂是池中物,精液,就去日,巨屌,菊花洞,菊门,巨奶,巨乳,菊穴,开苞,口爆,口活,口交,口射,口淫,裤袜,狂操,狂插,浪逼,浪妇,浪叫,浪女,狼友,聊性,流淫,铃木麻,凌辱,漏乳,露b,乱交,乱伦,轮暴,轮操,轮奸,裸陪,买春,美逼,美少妇,美乳,美腿,美穴,美幼,秘唇,迷奸,密穴,蜜穴,蜜液,摸奶,摸胸,母奸,奈美,奶子,男奴,内射,嫩逼,嫩女,嫩穴,捏弄,女优,炮友,砲友,喷精,屁眼,品香堂,前凸后翘,强jian,强暴,强奸处女,情趣用品,情色,拳交,全裸,群交,惹火身材,人妻,人兽,日逼,日烂,肉棒,肉逼,肉唇,肉洞,肉缝,肉棍,肉茎,肉具,揉乳,肉穴,肉欲,乳爆,乳房,乳沟,乳交,乳头,三级片,骚逼,骚比,骚女,骚水,骚穴,色逼,色界,色猫,色盟,色情网站,色区,色色,色诱,色欲,色b,少年阿宾,少修正,射爽,射颜,食精,释欲,兽奸,兽交,手淫,兽欲,熟妇,熟母,熟女,爽片,爽死我了,双臀,死逼,丝袜,丝诱,松岛枫,酥痒,汤加丽,套弄,体奸,体位,舔脚,舔阴,调教,偷欢,推油,脱内裤,文做,我就色,无码,舞女,无修正,吸精,夏川纯,相奸,小逼,校鸡,小穴,小xue,写真,性感妖娆,性感诱惑,性虎,性饥渴,性技巧,性交,性奴,性虐,性息,性欲,胸推,穴口,学生妹,穴图,亚情,颜射,阳具,杨思敏,要射了,夜勤病栋,一本道,一夜欢,一夜情,一ye情,阴部,淫虫,阴唇,淫荡,阴道,淫电影,阴阜,淫妇,淫河,阴核,阴户,淫贱,淫叫,淫教师,阴茎,阴精,淫浪,淫媚,淫糜,淫魔,淫母,淫女,淫虐,淫妻,淫情,淫色,淫声浪语,淫兽学园,淫书,淫术炼金士,淫水,淫娃,淫威,淫亵,淫样,淫液,淫照,阴b,应召,幼交,幼男,幼女,欲火,欲女,玉女心经,玉蒲团,玉乳,欲仙欲死,玉穴,援交,原味内衣,援助交际,张筱雨,招鸡,招妓,中年美妇,抓胸,自拍,自慰,作爱,18禁,99bb,a4u,a4y,adult,amateur,anal,a片,fuck,gay片,g点,g片,hardcore,h动画,h动漫,incest,porn,secom,sexinsex,sm女王,xiao77,xing伴侣,tokyohot,yin荡,腐败,贪污,gcd,共贪党,gongchandang,阿共,共一产一党,产党共,公产党,工产党,共c党,共x党,供产,共铲,共惨,供铲党,供铲谠,供铲裆,共残党,共残主义,共产主义的幽灵,拱铲,老共,中珙,中gong,gc党,贡挡,gong党,g产,狗产蛋,共残裆,恶党,邪党,共产专制,共产王朝,裆中央,土共,土g,共狗,g匪,共匪,仇共,共产党腐败,共产党专制,共产党的报应,共产党的末日,共产党专制,communistparty,症腐,政腐,政付,正府,政俯,政f,zhengfu,政zhi,挡中央,档中央,中国zf,中央zf,国wu院,中华帝国,gong和,大陆官方,北京政权,刘志军,张曙,刘志军,买别墅,玩女人,贪20亿,许宗衡,贪财物,李启红,贪腐财富,落马,高官名单,陈希同,贪污,玩忽职守,有期徒刑,陈良宇,受贿罪,滥用职权,有期徒刑,没收个人财产,成克杰,死刑,程维高,严重违纪,开除党籍,撤销职务,刘方仁,无期徒刑,倪献策,徇私舞弊,梁湘,以权谋私,撤职。,李嘉廷,死刑缓期,张国光,韩桂芝,宋平顺,自杀,黄瑶,双规,陈绍基,判处死刑,剥夺政治权利终身,没收个人全部财产,石兆彬,侯伍杰,王昭耀,剥夺政治权利,杜世成,沈图,叛逃美国,罗云光,起诉,张辛泰,李效时,边少斌,徐鹏航,违纪,收受股票,王乐毅,李纪周,郑光迪,田凤山。,邱晓华,郑筱萸,孙鹤龄,蓝田造假案,于幼军,留党察看,何洪达,朱志刚,杨汇泉,官僚主义,徐炳松,托乎提沙比尔,王宝森,经济犯罪,畏罪自杀。,陈水文,孟庆平,胡长清,朱川,许运鸿,丘广钟,刘知炳,丛福奎,王怀忠,巨额财产,来源不明罪,李达昌,刘长贵,王钟麓,阿曼哈吉,付晓光,自动辞,刘克田,吕德彬,刘维明,双开,刘志华,孙瑜,李堂堂,韩福才 青海,欧阳德 广东,韦泽芳 海南,铁英 北京,辛业江 海南,于飞 广东,姜殿武 河北,秦昌典 重庆,范广举 黑龙江,张凯广东,王厚宏海南,陈维席安徽,王有杰河南,王武龙江苏,米凤君吉林,宋勇辽宁,张家盟浙江,马烈孙宁夏,黄纪诚北京,常征贵州,王式惠重庆,周文吉,王庆录广西,潘广田山东,朱作勇甘肃,孙善武河南,宋晨光江西,梁春禄广西政协,鲁家善 中国交通,金德琴 中信,李大强 神华,吴文英 纺织,查克明 华能,朱小华光大,高严 国家电力,王雪冰,林孔兴,刘金宝,张恩照,陈同海,康日新,王益,张春江,洪清源,平义杰,李恩潮,孙小虹,陈忠,慕绥新,田凤岐,麦崇楷,柴王群,吴振汉,张秋阳,徐衍东,徐发 黑龙江,张宗海,丁鑫发,徐国健,李宝金,单平,段义和,荆福生,陈少勇,黄松有,皮黔生,王华元,王守业,刘连昆,孙晋美,邵松高,肖怀枢,刘广智,姬胜德,廖伯年,bychara,byk,chernozhopyi,dolboy''eb,ebalnik,ebalo,ebalom sch''elkat,gol,mudack,opizdenet,osto''eblo,ostokhuitel''no,ot''ebis,otmudohat,otpizdit,otsosi,padlo,pedik,perdet,petuh,pidar gnoinyj,pizda,pizdato,pizdatyi,piz''det,pizdetc,pizdoi nakryt''sja,pizd''uk,piz`dyulina,podi ku''evo,poeben,po''imat'' na konchik,po''iti posrat,po khuy,poluchit pizdy,pososi moyu konfetku,prissat,proebat,promudobl''adsksya pizdopro''ebina,propezdoloch,prosrat,raspeezdeyi,raspizdatyi,raz''yebuy,raz''yoba,s''ebat''sya,shalava,styervo,sukin syn,svodit posrat,svoloch,trakhat''sya,trimandoblydskiy pizdoproyob,ubl''yudok,uboy,u''ebitsche,vafl''a,vafli lovit,v pizdu,vyperdysh,vzdrochennyi,yeb vas,za''ebat,zaebis,zalupa,zalupat,zasranetc,zassat,zlo''ebuchy,бздёнок,блядки,блядовать,блядство,блядь,бугор,во пизду,встать раком,выёбываться,гандон,говно,говнюк,голый,дать пизды,дерьмо,дрочить,другой дразнится,ёбарь,ебать,ебать-копать,ебло,ебнуть,ёб твою мать,жопа,жополиз,играть на кожаной флейте,измудохать,каждый дрочит как он хочет,какая разница,как два пальца обоссать,курите мою трубку,лысого в кулаке гонять,малофья,манда,мандавошка,мент,муда,мудило,мудозвон,наебать,наебениться,наебнуться,на фиг,на хуй,на хую вертеть,на хуя,нахуячиться,невебенный,не ебет,ни за хуй собачу,ни хуя,обнаженный,обоссаться можно,один ебётся,опесдол,офигеть,охуеть,охуительно,половое сношение,секс,сиськи,спиздить,срать,ссать,траxать,ты мне ваньку не валяй,фига,хапать,хер с ней,хер с ним,хохол,хрен,хуёво,хуёвый,хуем груши околачивать,хуеплет,хуило,хуиней страдать,хуиня,хуй,хуйнуть,хуй пинать', 'text', 'content_review', '违规词列表', 327),
(328, 'content_review_ns_delayed_rescan_enabled', 'false', 'boolean', 'content_review', 'NS记录延时重扫', 328),
(329, 'content_review_ns_crt_request_mode', '1', 'number', 'content_review', 'crt.sh请求模式：1-Web API, 2-PostgreSQL, 3-综合模式', 329),
(330, 'content_review_domain_whitelist', '', 'text', 'content_review', '域名白名单', 330),
(331, 'content_review_regular_delayed_rescan_enabled', 'false', 'boolean', 'content_review', '常规记录异常重扫', 331),

-- 外部域名配置
(400, 'external_domain_enabled', 'false', 'boolean', 'external_domain', '允许添加外部域名', 1),
(401, 'external_domain_upstream_account_id', '', 'number', 'external_domain', '外部域名上游DNS账号ID（仅PowerDNS）', 2),
(402, 'external_domain_ns_servers', '', 'text', 'external_domain', 'NS服务器地址（一行一个，用于NS状态检测）', 3),
(403, 'external_domain_soa_admin_email', 'hostmaster.dnsneko.com', 'text', 'external_domain', '外部域名SOA管理邮箱', 4),
(404, 'external_domain_soa_ttl', '3600', 'number', 'external_domain', '外部域名SOA记录TTL（秒）', 5),
(405, 'external_domain_soa_refresh', '10800', 'number', 'external_domain', '外部域名SOA刷新间隔（秒）', 6),
(406, 'external_domain_soa_retry', '3600', 'number', 'external_domain', '外部域名SOA重试间隔（秒）', 7),
(407, 'external_domain_soa_expire', '604800', 'number', 'external_domain', '外部域名SOA过期时间（秒）', 8),
(408, 'external_domain_soa_minimum', '3600', 'number', 'external_domain', '外部域名SOA最小TTL（秒）', 9),
(409, 'external_domain_content_review_enabled', 'false', 'boolean', 'external_domain', '外部域名启用内容审查', 10),
(410, 'external_domain_dns_record_limit', '100', 'number', 'external_domain', '外部域名DNS记录数量上限', 11),
(411, 'external_domain_dns_query_primary', 'local', 'text', 'external_domain', 'DNS查询接口（首选，用于TXT/NS验证）', 12),
(412, 'external_domain_dns_query_fallback', 'none', 'text', 'external_domain', 'DNS查询接口（备选，首选失败时重试）', 13),
(413, 'external_domain_time_display', '2077-99-99T99:99:99', 'text', 'external_domain', '外部域名时间显示（前台列表注册时间/到期时间列显示此文本）', 14),

-- 解析设置
(415, 'dns_resolution_e_alias_enabled', 'true', 'boolean', 'dns_resolution', '启用 E-ALIAS', 1),
(416, 'dns_resolution_alias_enabled', 'true', 'boolean', 'dns_resolution', '启用 ALIAS', 2),
(417, 'dns_resolution_alias_family_limit', '10', 'number', 'dns_resolution', '每域名 (E-)ALIAS 上限', 3),
(418, 'e_alias_dns_query_primary', 'local', 'text', 'dns_resolution', '首选 E-ALIAS 更新接口', 4),
(419, 'e_alias_dns_query_fallback', 'none', 'text', 'dns_resolution', '备选 E-ALIAS 更新接口', 5),
(414, 'e_alias_update_interval_minutes', '5', 'number', 'dns_resolution', 'E-ALIAS 记录 IP 刷新间隔（分钟）', 6),

-- 高级域名配置
(420, 'advanced_domain_github_verify_enabled', 'true', 'boolean', 'advanced_domain', '高级域名注册启用GitHub账号验证', 1),
(421, 'advanced_domain_github_client_id', '', 'text', 'advanced_domain', 'GitHub OAuth Client ID', 2),
(422, 'advanced_domain_github_client_secret', '', 'text', 'advanced_domain', 'GitHub OAuth Client Secret', 3),
(423, 'advanced_domain_github_min_account_years', '2', 'number', 'advanced_domain', 'GitHub账号最低注册年限', 4),
(424, 'advanced_domain_github_callback_url', '', 'text', 'advanced_domain', 'GitHub OAuth回调地址(留空则使用站点地址+/api/github/binding/callback)', 5);
