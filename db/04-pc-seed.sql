-- 助眠服务管理系统 · 用户端 PC Web 演示数据
-- 可重复执行；日期基于当前日期相对生成，保证"今天/本周"始终有数据

USE sleep_system;

-- ------------------------------------------------------------
-- 演示用户（密码同 admin123，可用验证码 123456 登录）
-- ------------------------------------------------------------
INSERT INTO app_user (phone, nickname, avatar, gender, birth_date, password, member_level, member_expire_at, status)
VALUES ('13888992046', '小夜猫', NULL, 2, '1996-08-12',
        '$2b$10$4BTjH3QlcxaCzjF3VxhC8.ogrKJ8zFRJnr0CaBpxa/3wkUMNT2IHm', 1,
        DATE_ADD(NOW(), INTERVAL 180 DAY), 1)
ON DUPLICATE KEY UPDATE nickname = VALUES(nickname), member_level = VALUES(member_level),
                        member_expire_at = VALUES(member_expire_at), status = 1;

SET @uid = (SELECT id FROM app_user WHERE phone = '13888992046');

INSERT INTO app_user_profile (user_id, sleep_difficulty, latency_minutes, wake_periods, preferences, remind_time)
VALUES (@uid, 3, 28, '凌晨3点,凌晨5点', '白噪音,冥想', '22:45')
ON DUPLICATE KEY UPDATE sleep_difficulty = VALUES(sleep_difficulty), latency_minutes = VALUES(latency_minutes);

-- ------------------------------------------------------------
-- 近 30 天睡眠记录
-- ------------------------------------------------------------
INSERT INTO sleep_record (user_id, sleep_date, bed_time, wake_time, total_minutes, deep_minutes,
                          light_minutes, rem_minutes, awake_minutes, score, score_level,
                          latency_minutes, wake_count, avg_heart_rate, source)
WITH RECURSIVE d (n) AS (
    SELECT 0
    UNION ALL
    SELECT n + 1 FROM d WHERE n < 29
)
SELECT @uid,
       DATE_SUB(CURDATE(), INTERVAL n DAY),
       ELT(1 + MOD(n, 4), '23:24', '23:02', '00:12', '22:48'),
       ELT(1 + MOD(n, 4), '06:36', '06:26', '07:02', '06:18'),
       t.total,
       ROUND(t.total * 0.22),
       ROUND(t.total * 0.48),
       ROUND(t.total * 0.24),
       t.total - ROUND(t.total * 0.22) - ROUND(t.total * 0.48) - ROUND(t.total * 0.24),
       t.score,
       CASE WHEN t.score >= 85 THEN '优秀' WHEN t.score >= 75 THEN '良好' WHEN t.score >= 60 THEN '一般' ELSE '偏差' END,
       18 + MOD(n * 3, 26),
       1 + MOD(n, 3),
        58 + MOD(n * 2, 9),
       1
FROM (SELECT n,
             400 + MOD(n * 7, 95)                         AS total,
             60 + MOD(n * 11, 36)                         AS score
      FROM d) t
ON DUPLICATE KEY UPDATE total_minutes = VALUES(total_minutes), deep_minutes = VALUES(deep_minutes),
                        light_minutes = VALUES(light_minutes), rem_minutes = VALUES(rem_minutes),
                        awake_minutes = VALUES(awake_minutes), score = VALUES(score),
                        score_level = VALUES(score_level), bed_time = VALUES(bed_time),
                        wake_time = VALUES(wake_time), latency_minutes = VALUES(latency_minutes),
                        wake_count = VALUES(wake_count), avg_heart_rate = VALUES(avg_heart_rate);

-- 昨晚数据对齐设计稿
UPDATE sleep_record
SET bed_time = '23:24', wake_time = '06:36', total_minutes = 432, deep_minutes = 96,
    light_minutes = 208, rem_minutes = 104, awake_minutes = 24, score = 82,
    score_level = '优秀', latency_minutes = 22, wake_count = 2, avg_heart_rate = 61
WHERE user_id = @uid AND sleep_date = DATE_SUB(CURDATE(), INTERVAL 1 DAY);

-- ------------------------------------------------------------
-- 助眠音频
-- ------------------------------------------------------------
INSERT INTO sound (id, title, category, duration_seconds, cover_color, description, tags, play_count, favorite_count, featured, status)
VALUES (1, '雨落屋檐', '自然声', 1920, 'linear-gradient(135deg,#2F3E63,#6D7FB8)', '细雨敲打瓦檐，稳定节律帮助大脑放松。', '雨声,深度助眠', 128400, 8920, 1, 1),
       (2, '深夜身体扫描', '冥想', 1080, 'linear-gradient(135deg,#3C3A8F,#7A78E8)', '跟随引导逐段放松身体，缓解入睡前的紧绷。', '身体扫描,引导', 86200, 5310, 1, 1),
       (3, '壁炉与翻书声', '白噪音', 2400, 'linear-gradient(135deg,#7A4B2A,#C98B5E)', '温暖火焰与纸页摩擦，适合阅读后的过渡。', '壁炉,白噪音', 64200, 4102, 1, 1),
       (4, '凌晨的海', '自然声', 2700, 'linear-gradient(135deg,#123A4D,#3C8FA8)', '低频海浪缓慢起伏，掩盖环境杂音。', '海浪,低频', 52300, 3280, 1, 1),
       (5, '森林夜行', '自然声', 2160, 'linear-gradient(135deg,#1F3D2B,#4E7D5A)', '虫鸣与风声交织，像走进安静的林地。', '森林,虫鸣', 48100, 2901, 1, 1),
       (6, '月光钢琴', '助眠音乐', 3000, 'linear-gradient(135deg,#2B2A55,#6E6BC9)', '极简钢琴循环，节奏低于 60 BPM。', '钢琴,低速', 45800, 3800, 1, 1),
       (7, '呼吸引导 4-7-8', '冥想', 900, 'linear-gradient(135deg,#0F4C5C,#3FA7A0)', '吸气 4 秒、屏息 7 秒、呼气 8 秒。', '呼吸,放松', 71200, 6100, 1, 1),
       (8, '摇橹与湖水', '自然声', 2580, 'linear-gradient(135deg,#1C3B3A,#5C8F8B)', '缓慢水声与木桨节奏，带来安全感。', '水声,节奏', 39400, 2210, 0, 1),
       (9, '粉色噪音', '白噪音', 3600, 'linear-gradient(135deg,#4A3F5E,#8E7FA8)', '比白噪音更柔和，适合长时间播放。', '粉噪,屏蔽', 88200, 7020, 1, 1),
       (10, '风铃与远山', '助眠音乐', 2280, 'linear-gradient(135deg,#3A4E6B,#8FA6C4)', '稀疏风铃点缀，空间感开阔。', '风铃,空灵', 28600, 1730, 0, 1),
       (11, '候鸟的故事', '故事', 1560, 'linear-gradient(135deg,#4B3B2A,#A98C61)', '低语讲述，语速缓慢，适合闭眼聆听。', '故事,低语', 33200, 2450, 0, 1),
       (12, '城市夜雨', '白噪音', 2880, 'linear-gradient(135deg,#26303F,#5C6B82)', '远处车流与雨滴，掩盖突兀声响。', '雨声,城市', 57100, 3602, 1, 1),
       (13, '深海漂浮', '冥想', 1800, 'linear-gradient(135deg,#0B2545,#2C6E8F)', '渐进式放松，想象身体缓慢下沉。', '放松,想象', 24900, 1902, 0, 1),
       (14, '清晨溪谷', '自然声', 2040, 'linear-gradient(135deg,#204B3D,#6C9A72)', '流水与鸟鸣，适合午休短暂恢复。', '溪流,午休', 21800, 1320, 0, 1)
ON DUPLICATE KEY UPDATE title = VALUES(title), category = VALUES(category), duration_seconds = VALUES(duration_seconds),
                        cover_color = VALUES(cover_color), description = VALUES(description), tags = VALUES(tags),
                        play_count = VALUES(play_count), favorite_count = VALUES(favorite_count), featured = VALUES(featured);

-- ------------------------------------------------------------
-- 睡眠知识文章
-- ------------------------------------------------------------
INSERT INTO article (id, title, category, summary, content, cover_color, read_minutes, view_count, author, published_at, status)
VALUES (1, '为什么总在凌晨 3 点醒', '睡眠科普',
        '夜间后半段的觉醒并不罕见，理解它才能不被它吓到。',
        '## 凌晨觉醒的三个常见原因\n\n**1. 睡眠周期自然切换**\n\n人的睡眠以约 90 分钟为一个周期，凌晨 3 点前后正好处于浅睡窗口，容易被细微刺激唤醒。\n\n**2. 皮质醇开始回升**\n\n凌晨 2—4 点皮质醇逐渐上升，为清晨做准备。如果前一晚压力较大，这个上升会更明显。\n\n**3. 环境与习惯**\n\n卧室温度过高、睡前饮酒、晚间大量饮水，都可能让觉醒更容易发生。\n\n## 可以怎么做\n\n- 醒来后不要看时间，避免建立"到点就醒"的条件反射；\n- 尝试 4-7-8 呼吸，把注意力放回身体；\n- 如果 20 分钟仍无法入睡，起身到微光环境下做安静的事。',
        'linear-gradient(135deg,#2B2A55,#6E6BC9)', 6, 28400, '夜栖睡眠研究院', DATE_SUB(NOW(), INTERVAL 2 DAY), 1),
       (2, '睡前 30 分钟，给大脑一个下坡道', '睡眠习惯',
        '入睡不是开关，而是一段缓慢减速的过程。',
        '## 建立固定的睡前仪式\n\n睡前一小时把灯光调暗，减少屏幕蓝光，让褪黑素自然分泌。\n\n### 三步下坡法\n\n1. **降温**：洗个温水澡，体温回落后更容易困倦；\n2. **降噪**：播放固定的白噪音或轻音乐，形成条件反射；\n3. **降速**：把明天要做的事写在纸上，让大脑暂时"存档"。\n\n坚持两周，身体会记住这套顺序。',
        'linear-gradient(135deg,#1F3D2B,#4E7D5A)', 5, 19600, '林医生', DATE_SUB(NOW(), INTERVAL 5 DAY), 1),
       (3, '深睡、浅睡、REM：一晚到底经历了什么', '睡眠科普',
        '看懂睡眠结构，才能读懂你的睡眠报告。',
        '## 三种睡眠阶段\n\n- **深睡（N3）**：身体修复的关键阶段，通常集中在前半夜；\n- **浅睡（N1/N2）**：占比最高，是深睡与 REM 的过渡；\n- **REM**：梦境集中出现，与情绪整理和记忆巩固有关。\n\n理想结构大致为深睡 20—25%、浅睡 45—55%、REM 20—25%。\n\n单晚数据波动不必焦虑，看趋势更有意义。',
        'linear-gradient(135deg,#123A4D,#3C8FA8)', 7, 33200, '夜栖睡眠研究院', DATE_SUB(NOW(), INTERVAL 8 DAY), 1),
       (4, '午睡多久不会影响晚上入睡', '睡眠习惯',
        '20 分钟与 90 分钟，是完全不同的两种午睡。',
        '## 午睡的两个甜点\n\n**20 分钟快速充电**：停留在浅睡阶段，醒来清爽，不影响夜间睡眠。\n\n**90 分钟完整周期**：完成一个周期后自然醒来，适合周末补觉。\n\n最尴尬的是 40—60 分钟：正处于深睡，被叫醒会更疲惫。\n\n下午 3 点后尽量不再午睡。',
        'linear-gradient(135deg,#7A4B2A,#C98B5E)', 4, 15200, '周眠', DATE_SUB(NOW(), INTERVAL 12 DAY), 1),
       (5, '白噪音不是越响越好', '声音疗愈',
        '合适的音量，应该刚好盖住环境里的突兀声。',
        '## 使用白噪音的三个原则\n\n1. 音量低于环境对话声；\n2. 选择无突然变化的连续声源；\n3. 设置定时关闭，避免整夜播放。\n\n雨声、粉噪、海浪都是温和的选择。',
        'linear-gradient(135deg,#26303F,#5C6B82)', 4, 12100, '声音实验室', DATE_SUB(NOW(), INTERVAL 15 DAY), 1),
       (6, '越努力睡，越睡不着', '心理调节',
        '睡眠焦虑的悖论，以及打破它的方法。',
        '## 睡眠努力悖论\n\n当我们反复检查时间、计算"还能睡几小时"，大脑会进入威胁监测模式，反而更难入睡。\n\n### 打破循环\n\n- 把时钟转过去；\n- 接受"今晚可能睡不好"的念头；\n- 只保留一个目标：安静地躺着休息。\n\n睡眠是放松的结果，不是努力的结果。',
        'linear-gradient(135deg,#3C3A8F,#7A78E8)', 6, 21000, '夜栖心理组', DATE_SUB(NOW(), INTERVAL 20 DAY), 1),
       (7, '卧室的温度与湿度，影响比你想象的大', '睡眠环境',
        '18—22℃ 是多数人的舒适睡眠区间。',
        '## 卧室微环境\n\n- 温度：18—22℃，被窝内 30—34℃；\n- 湿度：40%—60%；\n- 光线：越暗越好，遮光窗帘能显著减少觉醒；\n- 空气：睡前通风 10 分钟。\n\n环境调整往往是最快见效的一步。',
        'linear-gradient(135deg,#4B3B2A,#A98C61)', 5, 9800, '夜栖睡眠研究院', DATE_SUB(NOW(), INTERVAL 24 DAY), 1),
       (8, '咖啡因的半衰期，比你以为的长', '饮食与睡眠',
        '下午那杯咖啡，可能还在影响深夜的深睡。',
        '## 咖啡因时间线\n\n咖啡因半衰期约 5—6 小时，敏感人群更长。下午 2 点喝的咖啡，到凌晨 2 点仍可能有 1/4 留在体内。\n\n它会延长入睡时间、减少深睡，却不一定让你感觉"清醒"。\n\n尝试把最后一杯咖啡提前到中午之前。',
        'linear-gradient(135deg,#0F4C5C,#3FA7A0)', 4, 14300, '林医生', DATE_SUB(NOW(), INTERVAL 28 DAY), 1)
ON DUPLICATE KEY UPDATE title = VALUES(title), summary = VALUES(summary), content = VALUES(content),
                        cover_color = VALUES(cover_color), read_minutes = VALUES(read_minutes),
                        view_count = VALUES(view_count), published_at = VALUES(published_at);

-- ------------------------------------------------------------
-- 助眠计划与任务
-- ------------------------------------------------------------
INSERT INTO sleep_plan (id, title, subtitle, goal, days, cover_color, tags, participants, completion_rate, description, status)
VALUES (1, '7 天入睡改善计划', '用一周时间，把入睡时间缩短到 30 分钟以内', '入睡快', 7,
        'linear-gradient(135deg,#3C3A8F,#7A78E8)', '新手友好,每晚 15 分钟', 24860, 86,
        '每天一个轻量任务：呼吸练习、声音陪伴与睡前记录，逐步建立稳定的入睡信号。', 1),
       (2, '14 天少夜醒计划', '减少凌晨觉醒，提升连续睡眠', '少夜醒', 14,
        'linear-gradient(135deg,#0F4C5C,#3FA7A0)', '进阶,含睡眠日志', 18320, 78,
        '从环境、饮食到情绪三条线索排查夜醒原因，并给出可执行的调整方案。', 1),
       (3, '21 天早睡早起计划', '把生物钟缓慢前移，而不是硬扛', '早睡早起', 21,
        'linear-gradient(135deg,#7A4B2A,#C98B5E)', '生物钟,打卡', 15680, 71,
        '每 3 天提前 15 分钟，配合晨间光照与固定起床时间。', 1),
       (4, '7 天减压助眠计划', '给高压力人群的夜间放松练习', '减压', 7,
        'linear-gradient(135deg,#204B3D,#6C9A72)', '正念,高压人群', 20150, 82,
        '身体扫描、书写释放与呼吸练习组合，帮助大脑从工作模式切换。', 1)
ON DUPLICATE KEY UPDATE title = VALUES(title), subtitle = VALUES(subtitle), goal = VALUES(goal),
                        days = VALUES(days), cover_color = VALUES(cover_color), tags = VALUES(tags),
                        participants = VALUES(participants), completion_rate = VALUES(completion_rate),
                        description = VALUES(description);

INSERT INTO plan_task (id, plan_id, day_index, title, task_type, sort)
VALUES (1, 1, 1, '听 15 分钟「雨落屋檐」', 'listen', 1),
       (2, 1, 1, '完成睡前呼吸练习', 'breath', 2),
       (3, 1, 1, '记录今晚入睡时间', 'record', 3),
       (4, 1, 2, '睡前 1 小时调暗灯光', 'habit', 1),
       (5, 1, 2, '听 20 分钟「深夜身体扫描」', 'listen', 2),
       (6, 1, 2, '记录今晚入睡时间', 'record', 3),
       (7, 1, 3, '听 15 分钟「雨落屋檐」', 'listen', 1),
       (8, 1, 3, '完成睡前呼吸练习', 'breath', 2),
       (9, 1, 3, '记录今晚入睡时间', 'record', 3),
       (10, 1, 4, '睡前远离屏幕 30 分钟', 'habit', 1),
       (11, 1, 4, '听 20 分钟「凌晨的海」', 'listen', 2),
       (12, 1, 4, '记录今晚入睡时间', 'record', 3),
       (13, 1, 5, '完成 4-7-8 呼吸三组', 'breath', 1),
       (14, 1, 5, '听 15 分钟「月光钢琴」', 'listen', 2),
       (15, 1, 5, '记录今晚入睡时间', 'record', 3),
       (16, 1, 6, '睡前写下明天的三件事', 'habit', 1),
       (17, 1, 6, '听 20 分钟「森林夜行」', 'listen', 2),
       (18, 1, 6, '记录今晚入睡时间', 'record', 3),
       (19, 1, 7, '回顾本周入睡时间变化', 'review', 1),
       (20, 1, 7, '选择一首固定的睡前声音', 'listen', 2),
       (21, 2, 1, '记录今晚夜醒次数', 'record', 1),
       (22, 2, 1, '睡前两小时停止进食', 'habit', 2),
       (23, 2, 1, '听 20 分钟「粉色噪音」', 'listen', 3),
       (24, 2, 2, '检查卧室温度与光线', 'habit', 1),
       (25, 2, 2, '记录今晚夜醒次数', 'record', 2),
       (26, 2, 2, '听 15 分钟「摇橹与湖水」', 'listen', 3),
       (27, 3, 1, '固定起床时间并接受晨光', 'habit', 1),
       (28, 3, 1, '今晚提前 15 分钟上床', 'habit', 2),
       (29, 3, 1, '记录入睡与起床时间', 'record', 3),
       (30, 4, 1, '完成一次身体扫描', 'breath', 1),
       (31, 4, 1, '写下今天最困扰的一件事', 'habit', 2),
       (32, 4, 1, '听 15 分钟「风铃与远山」', 'listen', 3)
ON DUPLICATE KEY UPDATE title = VALUES(title), plan_id = VALUES(plan_id), day_index = VALUES(day_index);

INSERT INTO user_plan (id, user_id, plan_id, start_date, current_day, status)
VALUES (1, @uid, 1, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 3, 1)
ON DUPLICATE KEY UPDATE current_day = 3, status = 1;

INSERT INTO plan_checkin (id, user_plan_id, user_id, task_id, checkin_date)
VALUES (1, 1, @uid, 1, DATE_SUB(CURDATE(), INTERVAL 2 DAY)),
       (2, 1, @uid, 2, DATE_SUB(CURDATE(), INTERVAL 2 DAY)),
       (3, 1, @uid, 3, DATE_SUB(CURDATE(), INTERVAL 2 DAY)),
       (4, 1, @uid, 4, DATE_SUB(CURDATE(), INTERVAL 1 DAY)),
       (5, 1, @uid, 5, DATE_SUB(CURDATE(), INTERVAL 1 DAY)),
       (6, 1, @uid, 6, DATE_SUB(CURDATE(), INTERVAL 1 DAY)),
       (7, 1, @uid, 7, CURDATE()),
       (8, 1, @uid, 8, CURDATE())
ON DUPLICATE KEY UPDATE checkin_date = VALUES(checkin_date);

-- ------------------------------------------------------------
-- 助眠测评
-- ------------------------------------------------------------
INSERT INTO assessment (id, title, short_name, description, question_count, duration_minutes, participants, cover_color, status)
VALUES (1, '失眠严重程度指数（ISI）', 'ISI', '评估最近两周的失眠严重程度与影响。', 7, 3, 42680,
        'linear-gradient(135deg,#3C3A8F,#7A78E8)', 1),
       (2, '睡眠卫生习惯评估', 'SHI', '看看你的日常习惯里，藏着哪些影响睡眠的细节。', 6, 3, 28120,
        'linear-gradient(135deg,#1F3D2B,#4E7D5A)', 1),
       (3, '睡眠类型自测', 'Chrono', '了解你的昼夜节律倾向，找到适合自己的作息。', 5, 2, 19340,
        'linear-gradient(135deg,#7A4B2A,#C98B5E)', 1),
       (4, '匹兹堡睡眠质量指数（PSQI）', 'PSQI', '综合评估近一个月的睡眠质量与影响因素。', 7, 4, 36520,
        'linear-gradient(135deg,#23405C,#5E86A8)', 1),
       (5, '爱华嗜睡量表（ESS）', 'ESS', '评估日常不同场景下的日间嗜睡程度。', 8, 3, 21840,
        'linear-gradient(135deg,#4A2C3A,#9A5A72)', 1),
       (6, '睡眠信念与态度量表', 'DBAS', '识别影响睡眠的认知与信念，找到焦虑来源。', 6, 3, 15760,
        'linear-gradient(135deg,#3D4A2B,#7E9459)', 1)
ON DUPLICATE KEY UPDATE title = VALUES(title), description = VALUES(description),
                        question_count = VALUES(question_count), participants = VALUES(participants),
                        duration_minutes = VALUES(duration_minutes), cover_color = VALUES(cover_color),
                        status = VALUES(status);

INSERT INTO assessment_question (id, assessment_id, sort, title, options)
VALUES (1, 1, 1, '入睡需要多长时间？', '["≤15 分钟|0","16-30 分钟|1","31-60 分钟|2","＞60 分钟|3"]'),
       (2, 1, 2, '夜间醒来的次数？', '["0 次|0","1 次|1","2 次|2","≥3 次|3"]'),
       (3, 1, 3, '比预期更早醒来？', '["没有|0","偶尔|1","经常|2","总是|3"]'),
       (4, 1, 4, '对当前睡眠的满意程度？', '["很满意|0","满意|1","一般|2","不满意|3","很不满意|4"]'),
       (5, 1, 5, '睡眠问题是否影响白天状态？', '["完全没有|0","轻微|1","明显|2","严重|3","非常严重|4"]'),
       (6, 1, 6, '睡眠问题是否影响情绪？', '["完全没有|0","轻微|1","明显|2","严重|3","非常严重|4"]'),
       (7, 1, 7, '是否担心自己睡不好？', '["完全不担心|0","有点担心|1","比较担心|2","非常担心|3","极度担心|4"]'),
       (8, 2, 1, '你通常几点上床？', '["22 点前|0","22-23 点|1","23-24 点|2","0 点以后|3"]'),
       (9, 2, 2, '睡前会使用手机吗？', '["几乎不|0","偶尔|1","经常|2","每天|3"]'),
       (10, 2, 3, '下午会摄入咖啡因吗？', '["不会|0","偶尔|1","经常|2","每天|3"]'),
       (11, 2, 4, '卧室光线与温度是否合适？', '["都很合适|0","基本合适|1","有一项不合适|2","都不合适|3"]'),
       (12, 2, 5, '有固定的起床时间吗？', '["每天固定|0","多数固定|1","偶尔固定|2","完全不固定|3"]'),
       (13, 2, 6, '睡前会进行剧烈运动吗？', '["不会|0","偶尔|1","经常|2","每天|3"]'),
       (14, 3, 1, '早晨自然醒来的时间？', '["6 点前后|0","7 点前后|1","8 点前后|2","更晚|3"]'),
       (15, 3, 2, '一天中精神最好的时段？', '["清晨|0","上午|1","傍晚|2","深夜|3"]'),
       (16, 3, 3, '晚上是否容易兴奋？', '["不会|0","偶尔|1","经常|2","总是|3"]'),
       (17, 3, 4, '周末与工作日起床时间差？', '["1 小时内|0","1-2 小时|1","2 小时以上|2"]'),
       (18, 3, 5, '入睡前是否需要较长时间放松？', '["不需要|0","偶尔需要|1","经常需要|2"]'),
       (19, 4, 1, '近一个月，你通常几点上床睡觉？', '["22 点前|0","22-23 点|1","23-24 点|2","0 点以后|3"]'),
       (20, 4, 2, '上床后通常需要多久才能入睡？', '["≤15 分钟|0","16-30 分钟|1","31-60 分钟|2","＞60 分钟|3"]'),
       (21, 4, 3, '夜间实际睡眠时长大约是？', '["7 小时以上|0","6-7 小时|1","5-6 小时|2","不足 5 小时|3"]'),
       (22, 4, 4, '你如何评价自己的睡眠质量？', '["很好|0","较好|1","一般|2","很差|3"]'),
       (23, 4, 5, '睡眠问题对白天精神的影响？', '["完全没有|0","轻微|1","明显|2","非常严重|3"]'),
       (24, 4, 6, '是否需要借助药物才能入睡？', '["不需要|0","偶尔|1","经常|2","每晚|3"]'),
       (25, 4, 7, '白天是否容易犯困或打瞌睡？', '["不会|0","偶尔|1","经常|2","总是|3"]'),
       (26, 5, 1, '坐着阅读时是否会打瞌睡？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (27, 5, 2, '看电视时是否会打瞌睡？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (28, 5, 3, '在公共场所安静坐着时是否会犯困？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (29, 5, 4, '乘车一小时以上是否会打瞌睡？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (30, 5, 5, '下午躺下休息时是否会很快入睡？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (31, 5, 6, '坐着与人交谈时是否会感到困倦？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (32, 5, 7, '午饭后安静坐着是否会打瞌睡？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (33, 5, 8, '开车遇到堵车时是否会犯困？', '["从不|0","偶尔|1","经常|2","几乎总是|3"]'),
       (34, 6, 1, '我担心睡不好会影响第二天的表现。', '["完全不认同|0","不太认同|1","比较认同|2","完全认同|3"]'),
       (35, 6, 2, '如果一晚没睡好，我会非常焦虑。', '["完全不认同|0","不太认同|1","比较认同|2","完全认同|3"]'),
       (36, 6, 3, '我觉得必须睡够 8 小时才算正常。', '["完全不认同|0","不太认同|1","比较认同|2","完全认同|3"]'),
       (37, 6, 4, '睡不着时，我会一直看时间。', '["完全不认同|0","不太认同|1","比较认同|2","完全认同|3"]'),
       (38, 6, 5, '我认为睡眠问题是很难改善的。', '["完全不认同|0","不太认同|1","比较认同|2","完全认同|3"]'),
       (39, 6, 6, '睡前我会反复思考白天的事情。', '["完全不认同|0","不太认同|1","比较认同|2","完全认同|3"]')
ON DUPLICATE KEY UPDATE title = VALUES(title), assessment_id = VALUES(assessment_id),
                        sort = VALUES(sort), options = VALUES(options);

INSERT INTO assessment_record (id, user_id, assessment_id, score, level, suggestion, answers, dimension_scores, created_at)
VALUES (1, @uid, 1, 14, '中度失眠', '建议固定起床时间，并在睡前进行呼吸放松练习。连续两周记录睡眠，若仍无明显改善，可预约助眠师进一步评估。',
        '[2,2,1,3,3,2,1]', '{"入睡":5,"维持":3,"影响":6}', DATE_SUB(NOW(), INTERVAL 9 DAY)),
       (2, @uid, 1, 9, '轻度失眠', '整体睡眠尚可，建议减少睡前屏幕时间，保持规律作息。',
        '[1,1,1,2,2,1,1]', '{"入睡":2,"维持":2,"影响":5}', DATE_SUB(NOW(), INTERVAL 32 DAY)),
       (3, @uid, 2, 8, '习惯良好', '你的睡眠卫生习惯整体不错，继续保持固定的起床时间。',
        '[1,1,1,1,1,3]', '{"作息":3,"环境":2,"饮食":3}', DATE_SUB(NOW(), INTERVAL 16 DAY))
ON DUPLICATE KEY UPDATE score = VALUES(score), level = VALUES(level), suggestion = VALUES(suggestion);

-- ------------------------------------------------------------
-- 助眠师
-- ------------------------------------------------------------
INSERT INTO therapist (id, name, title, avatar_color, rating, service_count, years, specialties, modes, price, intro, certificates, available)
VALUES (1, '林知远', '睡眠医学心理咨询师', 'linear-gradient(135deg,#3C3A8F,#7A78E8)', 4.9, 1286, 8,
        '入睡困难,焦虑性失眠,睡眠认知行为', '图文,语音,视频', 299,
        '专注成人失眠的认知行为治疗（CBT-I），擅长把医学知识转成可执行的生活方案。', '国家二级心理咨询师,睡眠医学认证', 1),
       (2, '苏晚', '注册心理师 · 正念导师', 'linear-gradient(135deg,#1F3D2B,#4E7D5A)', 4.8, 964, 6,
        '压力释放,正念冥想,情绪性失眠', '图文,语音', 239,
        '用正念与躯体工作帮助你从高压状态缓慢降落，适合长期紧绷的人群。', '注册心理师,MBSR 正念导师', 1),
       (3, '周启明', '睡眠呼吸治疗师', 'linear-gradient(135deg,#123A4D,#3C8FA8)', 4.9, 1520, 10,
        '打鼾,呼吸暂停,早醒', '视频,图文', 359,
        '关注睡眠呼吸问题与夜间觉醒，提供设备与行为结合的改善方案。', '呼吸治疗师,睡眠监测技师', 1),
       (4, '顾言', '中医睡眠调理师', 'linear-gradient(135deg,#7A4B2A,#C98B5E)', 4.7, 728, 12,
        '体质调理,多梦,更年期睡眠', '图文,语音', 219,
        '从作息、饮食与体质出发做长期调理，适合反复失眠与多梦人群。', '中医执业医师', 1),
       (5, '陈星野', '青少年睡眠顾问', 'linear-gradient(135deg,#2B2A55,#6E6BC9)', 4.8, 612, 5,
        '青少年作息,昼夜节律,睡前拖延', '图文,视频', 259,
        '帮助青少年重建作息边界，也让家长理解睡眠背后的情绪需求。', '青少年心理咨询认证', 1),
       (6, '许清和', '睡眠营养师', 'linear-gradient(135deg,#204B3D,#6C9A72)', 4.6, 438, 4,
        '饮食调整,咖啡因依赖,夜间进食', '图文', 189,
        '通过饮食结构与摄入时间调整，减少影响睡眠的隐形因素。', '注册营养师', 1)
ON DUPLICATE KEY UPDATE name = VALUES(name), title = VALUES(title), rating = VALUES(rating),
                        service_count = VALUES(service_count), specialties = VALUES(specialties),
                        modes = VALUES(modes), price = VALUES(price), intro = VALUES(intro),
                        certificates = VALUES(certificates);

INSERT INTO appointment (id, appointment_no, user_id, therapist_id, appoint_date, time_slot, mode, price, status, remark)
VALUES (1, 'AP20260312001', @uid, 1, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '19:00-19:50', '视频', 299, '已确认', '最近两周入睡困难'),
       (2, 'AP20260225002', @uid, 2, DATE_SUB(CURDATE(), INTERVAL 6 DAY), '20:00-20:50', '语音', 239, '已完成', '压力较大，夜间易醒'),
       (3, 'AP20260402003', @uid, 4, DATE_ADD(CURDATE(), INTERVAL 9 DAY), '18:00-18:50', '图文', 219, '待确认', '想了解体质调理')
ON DUPLICATE KEY UPDATE status = VALUES(status), appoint_date = VALUES(appoint_date);

INSERT INTO consult_message (id, appointment_id, sender_type, sender_name, content, created_at)
VALUES (1, 1, 'therapist', '林知远', '你好，我是林知远。可以先说说最近一周的入睡时间和夜醒情况吗？', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
       (2, 1, 'user', '小夜猫', '最近一般 23:30 上床，要到 0:30 左右才睡着，凌晨 3 点会醒一次。', DATE_SUB(NOW(), INTERVAL 100 MINUTE)),
       (3, 1, 'therapist', '林知远', '收到。先不加睡前的"必须睡着"压力，我们这周先做两件事：固定起床时间，睡前 30 分钟不听带歌词的内容。', DATE_SUB(NOW(), INTERVAL 80 MINUTE)),
       (4, 1, 'user', '小夜猫', '好的，我先试三天，再和你说感受。', DATE_SUB(NOW(), INTERVAL 60 MINUTE)),
       (5, 1, 'therapist', '林知远', '很好，记得把夜醒时间也记录一下。', DATE_SUB(NOW(), INTERVAL 45 MINUTE))
ON DUPLICATE KEY UPDATE content = VALUES(content);

-- ------------------------------------------------------------
-- 商品
-- ------------------------------------------------------------
INSERT INTO product (id, name, category, price, member_price, stock, sales, cover_color, description, tags, rating, status)
VALUES (1, '夜栖助眠香薰礼盒', '香薰', 199.00, 179.00, 320, 2186, 'linear-gradient(135deg,#3C3A8F,#7A78E8)',
        '雪松与薰衣草复方精油，配合藤条缓慢扩香，适合 15-20㎡ 卧室。', '天然精油,附扩香藤条', 4.9, 1),
       (2, '3D 遮光眼罩 · 云朵版', '眼罩耳塞', 129.00, 109.00, 860, 5620, 'linear-gradient(135deg,#2B2A55,#6E6BC9)',
        '立体眼窝不压睫毛，亲肤记忆棉，侧睡也贴合。', '全遮光,可调节', 4.8, 1),
       (3, '降噪耳塞 · 睡眠款', '眼罩耳塞', 89.00, 69.00, 1200, 8930, 'linear-gradient(135deg,#123A4D,#3C8FA8)',
        'NRR 32dB 降噪，柔软慢回弹，侧睡无明显异物感。', '降噪 32dB,6 对装', 4.7, 1),
       (4, '重力被 · 四季款', '床品', 699.00, 629.00, 120, 860, 'linear-gradient(135deg,#1F3D2B,#4E7D5A)',
        '均匀压力带来被拥抱的安全感，适合入睡前身体紧绷的人群。', '7kg,可拆洗', 4.8, 1),
       (5, '凉感天丝枕套', '床品', 159.00, 139.00, 500, 1320, 'linear-gradient(135deg,#204B3D,#6C9A72)',
        '天丝凉感面料，减少夜间闷热带来的翻身。', '凉感,亲肤', 4.6, 1),
       (6, '睡眠监测指环', '睡眠监测', 899.00, 799.00, 80, 460, 'linear-gradient(135deg,#4A3F5E,#8E7FA8)',
        '整夜心率、血氧与睡眠阶段监测，自动同步夜栖日报。', '整夜监测,7 天续航', 4.5, 1),
       (7, '白噪音助眠音箱', '睡眠监测', 399.00, 359.00, 200, 980, 'linear-gradient(135deg,#2F3E63,#6D7FB8)',
        '内置 2000+ 助眠声场，支持定时关闭与夜间微光。', '离线播放,定时关闭', 4.7, 1),
       (8, '睡前放松服务包 · 3 次', '服务包', 599.00, 539.00, 999, 320, 'linear-gradient(135deg,#3C3A8F,#7A78E8)',
        '3 次 50 分钟一对一助眠咨询，可与任意助眠师预约。', '1 对 1,可拆分使用', 4.9, 1),
       (9, '助眠热敷眼罩 · 10 片', '眼罩耳塞', 79.00, 65.00, 2000, 6210, 'linear-gradient(135deg,#7A4B2A,#C98B5E)',
        '40℃ 恒温热敷 20 分钟，缓解用眼疲劳。', '即开即热,便携', 4.6, 1),
       (10, '薰衣草睡眠喷雾', '香薰', 99.00, 85.00, 640, 2310, 'linear-gradient(135deg,#4B3B2A,#A98C61)',
        '细雾型枕边喷雾，淡淡草本气息，睡前轻喷两下。', '便携,无酒精', 4.5, 1),
       (11, '睡眠日记本 · 90 天', '服务包', 69.00, 59.00, 900, 750, 'linear-gradient(135deg,#26303F,#5C6B82)',
        '结构化记录入睡、夜醒与晨间状态，配合周回顾页。', '纸质,90 天', 4.4, 1),
       (12, '冷感眼罩 · 午休款', '眼罩耳塞', 69.00, 59.00, 0, 1840, 'linear-gradient(135deg,#0F4C5C,#3FA7A0)',
        '凝胶冷敷，适合午休与用眼过度后的放松。', '可重复使用', 4.3, 0)
ON DUPLICATE KEY UPDATE name = VALUES(name), category = VALUES(category), price = VALUES(price),
                        member_price = VALUES(member_price), stock = VALUES(stock), sales = VALUES(sales),
                        cover_color = VALUES(cover_color), description = VALUES(description),
                        tags = VALUES(tags), rating = VALUES(rating), status = VALUES(status);

INSERT INTO cart_item (id, user_id, product_id, quantity, checked)
VALUES (1, @uid, 2, 1, 1),
       (2, @uid, 3, 2, 1),
       (3, @uid, 9, 1, 0)
ON DUPLICATE KEY UPDATE quantity = VALUES(quantity), checked = VALUES(checked);

INSERT INTO orders (id, order_no, user_id, order_type, total_amount, pay_amount, discount_amount, status,
                    receiver, phone, address, remark, pay_time, created_at)
VALUES (1, 'SO202602280001', @uid, '商品', 288.00, 268.00, 20.00, '已完成', '张小夜', '138****2046',
        '上海市徐汇区漕溪北路 88 号 1203 室', NULL, DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 12 DAY)),
       (2, 'SO202603060002', @uid, '商品', 399.00, 359.00, 40.00, '待收货', '张小夜', '138****2046',
        '上海市徐汇区漕溪北路 88 号 1203 室', '工作日送货', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
       (3, 'SO202603100003', @uid, '商品', 129.00, 129.00, 0.00, '待付款', '张小夜', '138****2046',
        '上海市徐汇区漕溪北路 88 号 1203 室', NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
       (4, 'SO202602150004', @uid, '商品', 199.00, 179.00, 20.00, '已退款', '张小夜', '138****2046',
        '上海市徐汇区漕溪北路 88 号 1203 室', '香味不合适', DATE_SUB(NOW(), INTERVAL 18 DAY), DATE_SUB(NOW(), INTERVAL 19 DAY))
ON DUPLICATE KEY UPDATE status = VALUES(status), pay_amount = VALUES(pay_amount), created_at = VALUES(created_at);

INSERT INTO order_item (id, order_id, product_id, product_name, cover_color, price, quantity)
VALUES (1, 1, 2, '3D 遮光眼罩 · 云朵版', 'linear-gradient(135deg,#2B2A55,#6E6BC9)', 129.00, 1),
       (2, 1, 5, '凉感天丝枕套', 'linear-gradient(135deg,#204B3D,#6C9A72)', 159.00, 1),
       (3, 2, 7, '白噪音助眠音箱', 'linear-gradient(135deg,#2F3E63,#6D7FB8)', 399.00, 1),
       (4, 3, 2, '3D 遮光眼罩 · 云朵版', 'linear-gradient(135deg,#2B2A55,#6E6BC9)', 129.00, 1),
       (5, 4, 1, '夜栖助眠香薰礼盒', 'linear-gradient(135deg,#3C3A8F,#7A78E8)', 199.00, 1)
ON DUPLICATE KEY UPDATE order_id = VALUES(order_id), product_name = VALUES(product_name);

INSERT INTO order_logistics (id, order_id, track_time, content, sort)
VALUES (1, 2, DATE_SUB(NOW(), INTERVAL 4 DAY), '商家已发货，等待揽收', 1),
       (2, 2, DATE_SUB(NOW(), INTERVAL 3 DAY), '【上海转运中心】已发出，下一站【上海徐汇】', 2),
       (3, 2, DATE_SUB(NOW(), INTERVAL 2 DAY), '快件已到达【上海徐汇】营业点', 3),
       (4, 2, DATE_SUB(NOW(), INTERVAL 1 DAY), '快递员正在派送，预计今日 18:00 前送达', 4)
ON DUPLICATE KEY UPDATE content = VALUES(content), track_time = VALUES(track_time);

-- ------------------------------------------------------------
-- 社区
-- ------------------------------------------------------------
INSERT INTO community_post (id, user_id, author_name, author_color, content, images, topic, like_count, comment_count, status, created_at)
VALUES (1, @uid, '小夜猫', 'linear-gradient(135deg,#3C3A8F,#7A78E8)',
        '连着打卡第 6 天，昨晚居然在 12 点前睡着了。没有做什么特别的事，只是把手机放到了客厅。',
        NULL, '打卡日记', 128, 24, 1, DATE_SUB(NOW(), INTERVAL 3 HOUR)),
       (2, @uid, '眠眠不休', 'linear-gradient(135deg,#1F3D2B,#4E7D5A)',
        '分享一个对我有效的办法：睡不着时不要数羊，试着把注意力放在脚趾的温度上，慢慢往上移动。',
        NULL, '助眠技巧', 256, 42, 1, DATE_SUB(NOW(), INTERVAL 8 HOUR)),
       (3, @uid, '晚风', 'linear-gradient(135deg,#123A4D,#3C8FA8)',
        '凌晨三点的城市真的很安静。以前我会因为醒来而焦虑，现在干脆听十分钟海浪再睡。',
        NULL, '夜醒陪伴', 86, 18, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
       (4, @uid, '一只刺猬', 'linear-gradient(135deg,#7A4B2A,#C98B5E)',
        '求推荐适合侧睡不压耳朵的耳塞，试过三款都会掉。',
        NULL, '求助', 34, 51, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
       (5, @uid, '小行星', 'linear-gradient(135deg,#2B2A55,#6E6BC9)',
        '今天完成了 7 天计划的第一天，最喜欢「雨落屋檐」，像是回到小时候的外婆家。',
        NULL, '声音推荐', 97, 12, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
       (6, @uid, '阿昼', 'linear-gradient(135deg,#204B3D,#6C9A72)',
        '早睡早起第 14 天，早上多出来的那一小时，居然成了我一天里最清醒的时间。',
        NULL, '打卡日记', 173, 29, 1, DATE_SUB(NOW(), INTERVAL 2 DAY))
ON DUPLICATE KEY UPDATE content = VALUES(content), like_count = VALUES(like_count),
                        comment_count = VALUES(comment_count), created_at = VALUES(created_at);

INSERT INTO post_comment (id, post_id, user_id, author_name, author_color, content, created_at)
VALUES (1, 1, @uid, '晚风', 'linear-gradient(135deg,#123A4D,#3C8FA8)', '把手机放客厅真的有用，我也坚持了一周。', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
       (2, 1, @uid, '阿昼', 'linear-gradient(135deg,#204B3D,#6C9A72)', '恭喜！继续打卡。', DATE_SUB(NOW(), INTERVAL 90 MINUTE)),
       (3, 2, @uid, '小夜猫', 'linear-gradient(135deg,#3C3A8F,#7A78E8)', '今晚试试，最近正好容易胡思乱想。', DATE_SUB(NOW(), INTERVAL 6 HOUR)),
       (4, 4, @uid, '眠眠不休', 'linear-gradient(135deg,#1F3D2B,#4E7D5A)', '可以试试慢回弹的睡眠款，侧睡压迫感会小很多。', DATE_SUB(NOW(), INTERVAL 20 HOUR)),
       (5, 5, @uid, '晚风', 'linear-gradient(135deg,#123A4D,#3C8FA8)', '同感，雨声很治愈。', DATE_SUB(NOW(), INTERVAL 1 DAY))
ON DUPLICATE KEY UPDATE content = VALUES(content);

-- ------------------------------------------------------------
-- 消息 / 会员 / 收藏 / 播放历史 / 帮助中心 / 混音预设
-- ------------------------------------------------------------
INSERT INTO message (id, user_id, msg_type, title, content, read_flag, biz_type, biz_id, created_at)
VALUES (1, @uid, '服务', '你的预约已确认', '林知远 · 视频咨询，后天 19:00-19:50，请提前 5 分钟进入会话。', 0, 'appointment', 1, DATE_SUB(NOW(), INTERVAL 40 MINUTE)),
       (2, @uid, '互动', '你的动态收到 12 条新评论', '「连着打卡第 6 天……」有新的互动，去看看大家的回复吧。', 0, 'post', 1, DATE_SUB(NOW(), INTERVAL 2 HOUR)),
       (3, @uid, '系统', '睡眠周报已生成', '过去 7 天平均睡眠 6.9 小时，比上周多 0.3 小时。', 0, 'report', NULL, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
       (4, @uid, '服务', '订单已发货', '白噪音助眠音箱已由上海仓发出，预计明天送达。', 1, 'order', 2, DATE_SUB(NOW(), INTERVAL 1 DAY)),
       (5, @uid, '系统', '打卡提醒', '今天的计划还差 1 项，完成后即可连续打卡 6 天。', 1, 'plan', 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
       (6, @uid, '互动', '晚风回复了你', '「把手机放客厅真的有用，我也坚持了一周。」', 1, 'post', 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
       (7, @uid, '系统', '会员权益到账', '你的夜栖会员已生效，全场商品享 9 折。', 1, 'member', NULL, DATE_SUB(NOW(), INTERVAL 3 DAY)),
       (8, @uid, '服务', '测评报告已生成', '你的 ISI 测评结果为「中度失眠」，建议查看解读。', 1, 'assessment', 1, DATE_SUB(NOW(), INTERVAL 9 DAY))
ON DUPLICATE KEY UPDATE title = VALUES(title), content = VALUES(content), read_flag = VALUES(read_flag);

INSERT INTO member_plan (id, name, price, original_price, duration_days, benefits, recommended, status)
VALUES (1, '月度会员', 29.00, 39.00, 30, '全场 9 折,专属助眠音频,睡眠报告进阶分析', 0, 1),
       (2, '年度会员', 199.00, 329.00, 365, '全场 9 折,专属助眠音频,睡眠报告进阶分析,每月 1 次咨询券', 1, 1),
       (3, '连续包月', 19.00, 29.00, 30, '全场 9 折,专属助眠音频,随时取消', 0, 1)
ON DUPLICATE KEY UPDATE name = VALUES(name), price = VALUES(price), original_price = VALUES(original_price),
                        benefits = VALUES(benefits), recommended = VALUES(recommended);

INSERT INTO user_favorite (id, user_id, target_type, target_id, created_at)
VALUES (1, @uid, 'sound', 1, DATE_SUB(NOW(), INTERVAL 3 DAY)),
       (2, @uid, 'sound', 2, DATE_SUB(NOW(), INTERVAL 4 DAY)),
       (3, @uid, 'sound', 6, DATE_SUB(NOW(), INTERVAL 5 DAY)),
       (4, @uid, 'sound', 12, DATE_SUB(NOW(), INTERVAL 6 DAY)),
       (5, @uid, 'article', 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
       (6, @uid, 'article', 3, DATE_SUB(NOW(), INTERVAL 7 DAY)),
       (7, @uid, 'post', 2, DATE_SUB(NOW(), INTERVAL 1 DAY))
ON DUPLICATE KEY UPDATE created_at = VALUES(created_at);

INSERT INTO play_history (id, user_id, sound_id, played_at)
VALUES (1, @uid, 1, DATE_SUB(NOW(), INTERVAL 6 HOUR)),
       (2, @uid, 7, DATE_SUB(NOW(), INTERVAL 1 DAY)),
       (3, @uid, 2, DATE_SUB(NOW(), INTERVAL 2 DAY)),
       (4, @uid, 5, DATE_SUB(NOW(), INTERVAL 3 DAY)),
       (5, @uid, 9, DATE_SUB(NOW(), INTERVAL 4 DAY))
ON DUPLICATE KEY UPDATE played_at = VALUES(played_at);

INSERT INTO help_faq (id, category, question, answer, sort)
VALUES (1, '账号相关', '如何修改登录手机号？', '进入「个人中心 - 账号与安全」，验证原手机号后即可更换。', 1),
       (2, '账号相关', '忘记密码怎么办？', '在登录页点击「忘记密码」，通过手机验证码重置。', 2),
       (3, '睡眠记录', '睡眠数据可以手动补录吗？', '可以。在睡眠日报页或首页点击「补录睡眠」，选择日期并填写入睡与起床时间。', 3),
       (4, '睡眠记录', '为什么某天没有生成睡眠报告？', '睡眠报告需要至少一段有效睡眠记录。若设备未佩戴或未手动补录，当天不会生成报告。', 4),
       (5, '会员与订单', '会员折扣如何生效？', '开通会员后，商品详情与结算页会自动展示会员价，无需手动领券。', 5),
       (6, '会员与订单', '订单可以取消或退款吗？', '待付款订单可直接取消；已支付订单可在「我的订单」申请售后，客服会在 24 小时内处理。', 6),
       (7, '预约咨询', '如何改期已预约的咨询？', '进入「我的预约」，选择对应预约点击「改期」，可重新选择时间。', 7),
       (8, '内容播放', '音频可以离线播放吗？', '会员可将专属音频加入播放列表，在移动端支持离线缓存。Web 端需要保持网络连接。', 8)
ON DUPLICATE KEY UPDATE question = VALUES(question), answer = VALUES(answer), sort = VALUES(sort);

INSERT INTO mix_preset (id, user_id, name, tracks, created_at)
VALUES (1, @uid, '雨夜书房', '[{"soundId":1,"volume":70},{"soundId":3,"volume":35},{"soundId":6,"volume":20}]', DATE_SUB(NOW(), INTERVAL 5 DAY))
ON DUPLICATE KEY UPDATE name = VALUES(name), tracks = VALUES(tracks);
