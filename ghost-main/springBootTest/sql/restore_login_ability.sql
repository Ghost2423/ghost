-- =============================================================
-- 恢复历史账号的「登录能力」（幂等，可重复执行）
-- 背景：cangyuan.sql 快照里部分账号的 avatar_foundation 根基已被后台删除，
--       只在 user_register_record 留下注册痕迹，导致这些账号无法登录。
-- 做法：以 user_register_record 为准，为尚无根基的账号补建 avatar_foundation，
--       字段一一对应：account→deity_name、password→spell、region→region 等。
--       用 INSERT IGNORE 按主键 id / 唯一索引 uk_deity_name 去重，不覆盖现有账号。
-- 执行：mysql -uroot -p123456 --default-character-set=utf8mb4 < sql\restore_login_ability.sql
-- =============================================================

USE cangyuan;

INSERT IGNORE INTO avatar_foundation
  (id, region, deity_name, myth_name, spell, myth_story, agreed, permission, created_at)
SELECT r.avatar_id, r.region, r.account, r.myth_name, r.password,
       r.myth_story, r.agreed, r.permission, r.created_at
FROM user_register_record r
WHERE r.avatar_id IS NOT NULL;

-- 校验：可登录账号总数与明细
SELECT COUNT(*) AS 可登录账号总数 FROM avatar_foundation;
SELECT id, deity_name AS 账号, spell AS 密码, region AS 地域, myth_name AS 名号
FROM avatar_foundation ORDER BY id;
