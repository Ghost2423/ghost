-- =============================================================
-- 将管理员账号「沧元祖师」的境界直接提升至「八劫」（幂等，可重复执行）
-- 境界阶梯：筑基→…→无间(封王神尊)→…→七劫→八劫→永恒
-- 到达「八劫」必然已经过「无间」，故称号补齐为「封王神尊」，
-- 与正常突破链路一致（见 CultivationRules.REALM_TITLES）。
-- 说明：神尊力(power)不做改动，保持当前值，等同「刚突破后」的状态。
-- 执行：mysql -uroot -p123456 --default-character-set=utf8mb4 < sql\promote_cangyuan_to_bajie.sql
-- =============================================================

USE cangyuan;

UPDATE user_cultivation c
JOIN avatar_foundation a ON a.id = c.user_id
SET c.realm  = '八劫',
    c.title  = '封王神尊'
WHERE a.deity_name = '沧元祖师';

-- 校验
SELECT a.deity_name AS 账号, c.realm AS 境界, c.power AS 神尊力,
       c.copper AS 铜币, c.title AS 称号
FROM user_cultivation c JOIN avatar_foundation a ON a.id = c.user_id
WHERE a.deity_name = '沧元祖师';
