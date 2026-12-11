-- =============================================================
-- 找回「之前注册的账号」并保存到 cangyuan 库（幂等，可重复执行）
-- 来源：ghost-main/cangyuan.sql（2026-11-20 完整数据库快照）
-- 原则：只补缺失的历史账号，不覆盖 / 不删除现有数据，
--       不整库导入快照（那会清空境界、论坛、注册记录等现有数据）。
-- 执行：mysql -uroot -p123456 --default-character-set=utf8mb4 < sql\restore_registered_accounts.sql
-- =============================================================

USE cangyuan;

-- 1) 恢复仍存在于快照中的真实注册账号（可用于登录：账号=deity_name，密码=spell）
--    按主键 id / 唯一索引 uk_deity_name 去重，已存在则忽略
INSERT IGNORE INTO avatar_foundation
  (id, region, deity_name, myth_name, spell, myth_story, agreed, permission, created_at)
VALUES
  (6,  '测试府', '111',   '女娲道尊·4657', '111111', '女娲：抟土造人，炼石补天，庇佑苍生。', 1, 1, '2026-11-20 16:06:14'),
  (12, '测试府', '12345', '神农道尊·2755', '123456', '神农：尝百草、播五谷，惠泽万民。',   1, 1, '2026-11-20 16:09:03');

-- 2) 恢复全部历史注册留痕（含真实账号 + 端到端测试账号），按主键 id 去重
INSERT IGNORE INTO user_register_record
  (id, avatar_id, account, password, region, myth_name, myth_story, agreed, permission, register_ip, source, created_at)
VALUES
  (8,  5,  'PersistenceTestTmp001', 'tmp123456', '测试府', '验证散修', '端到端验证用', 1, 1, '127.0.0.1', 'forge', '2026-11-20 15:45:20'),
  (9,  6,  '111',                   '111111',    '测试府', '女娲道尊·4657', '女娲：抟土造人，炼石补天，庇佑苍生。', 1, 1, '127.0.0.1', 'forge', '2026-11-20 16:06:14'),
  (10, 7,  'CardViewTestTmp001',    'tmp123456', '测试府', '验证散修', NULL, 1, 1, '127.0.0.1', 'forge', '2026-11-20 16:08:14'),
  (11, 12, '12345',                 '123456',    '测试府', '神农道尊·2755', '神农：尝百草、播五谷，惠泽万民。',   1, 1, '127.0.0.1', 'forge', '2026-11-20 16:09:03'),
  (12, 13, 'ViewedCardTestTmp',     'tmp123456', '测试府', '验证散修', NULL, 1, 1, '127.0.0.1', 'forge', '2026-11-20 16:10:55'),
  (13, 14, 'CascadeTestTmp',        'tmp123456', '测试府', '验证散修', NULL, 1, 1, '127.0.0.1', 'forge', '2026-11-20 16:12:45'),
  (14, 15, 'CascadeTestTmp2',       'tmp123456', '测试府', '验证散修', NULL, 1, 1, '127.0.0.1', 'forge', '2026-11-20 16:12:52'),
  (15, 16, 'BoardCascadeTmp',       'tmp123456', '测试府', '验证散修', NULL, 1, 1, '127.0.0.1', 'forge', '2026-11-20 16:14:42');

-- 校验：当前累计账号数
SELECT '神尊根基(可登录账号)' AS 类别, COUNT(*) AS 数量 FROM avatar_foundation
UNION ALL
SELECT '注册账号留痕', COUNT(*) FROM user_register_record;
