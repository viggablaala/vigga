-- 课堂听诊：基础测试数据（确定性生成，可重复导入）
-- 导入方式：mysql -uroot -p --default-character-set=utf8mb4 < src/main/resources/db/data.sql
USE ketang_tingzhen;

INSERT INTO course (id, name, term) VALUES
(1, '高等数学', '2026-秋'),
(2, '计算机网络', '2026-秋'),
(3, '智能系统开发', '2026-秋');

INSERT INTO lesson (id, course_id, title, lesson_date, audio_ref, wer, segment_count) VALUES
(1,  1, '极限与连续',       '2026-09-07', 'lesson-01.wav', 0.0612, 0),
(2,  1, '导数与求导法则',   '2026-09-14', 'lesson-02.wav', 0.0735, 0),
(3,  1, '中值定理',         '2026-09-21', 'lesson-03.wav', 0.0498, 0),
(4,  1, '定积分',           '2026-09-28', 'lesson-04.wav', 0.0851, 0),
(5,  1, '多元函数微分',     '2026-10-12', 'lesson-05.wav', 0.0620, 0),
(6,  1, '重积分',           '2026-10-19', 'lesson-06.wav', 0.0913, 0),
(7,  1, '级数',             '2026-10-26', 'lesson-07.wav', 0.0544, 0),
(8,  2, 'IP 与子网划分',    '2026-09-08', 'lesson-08.wav', 0.1120, 0),
(9,  2, '路由与转发',       '2026-09-15', 'lesson-09.wav', 0.0987, 0),
(10, 2, 'TCP 三次握手',     '2026-09-22', 'lesson-10.wav', 0.0671, 0),
(11, 2, '拥塞控制',         '2026-09-29', 'lesson-11.wav', 0.1042, 0),
(12, 2, 'HTTP 与状态码',    '2026-10-13', 'lesson-12.wav', 0.0533, 0),
(13, 2, 'DNS 与 CDN',       '2026-10-20', 'lesson-13.wav', 0.1205, 0),
(14, 2, '网络安全基础',     '2026-10-27', 'lesson-14.wav', 0.0766, 0),
(15, 3, 'Spring Boot 分层', '2026-09-09', 'lesson-15.wav', 0.0830, 0),
(16, 3, 'MyBatis 映射',     '2026-09-16', 'lesson-16.wav', 0.0704, 0),
(17, 3, 'RESTful 接口',     '2026-09-23', 'lesson-17.wav', 0.0958, 0),
(18, 3, '前后端联调',       '2026-09-30', 'lesson-18.wav', 0.0647, 0),
(19, 3, '数据库设计规范',   '2026-10-14', 'lesson-19.wav', 0.1089, 0),
(20, 3, '智能特性落地',     '2026-10-21', 'lesson-20.wav', 0.0571, 0);

INSERT INTO knowledge_point (id, name, category, parent_id) VALUES
(1,  '极限的定义',       '高等数学',     0),
(2,  '导数与求导法则',   '高等数学',     0),
(3,  '中值定理',         '高等数学',     0),
(4,  '定积分',           '高等数学',     0),
(5,  'IP 与子网划分',    '计算机网络',   0),
(6,  'TCP 三次握手',     '计算机网络',   0),
(7,  '拥塞控制',         '计算机网络',   0),
(8,  'HTTP 与状态码',    '计算机网络',   0),
(9,  'Spring Boot 分层', '智能系统开发', 0),
(10, 'MyBatis 映射',     '智能系统开发', 0),
(11, 'RESTful 接口',     '智能系统开发', 0),
(12, '前后端联调',       '智能系统开发', 0);

INSERT INTO transcript_segment (lesson_id, seq, content, speaker, start_ms)
SELECT l.id, n.seq,
       CONCAT('这节课讲的是', k.name, '，',
         ELT(n.seq,
           '先看它的定义和适用条件', '注意与上一节内容的区别', '这里最容易混淆的是边界情况',
           '结合例题把推导走一遍', '大家思考一下为什么这样做', '再看一个典型的反例',
           '总结一下常见错误', '留一道课后练习', '下节课会继续展开', '有问题现在可以提出来')),
       IF(n.seq % 4 = 0, '学生', '教师'),
       n.seq * 8000
FROM lesson l
CROSS JOIN (
    SELECT 1 seq UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5
    UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10
) n
JOIN knowledge_point k ON k.id = 1 + ((l.id + n.seq) % 12);

INSERT INTO segment_point (segment_id, point_id, error_type, confidence, reviewed)
SELECT s.id,
       1 + ((s.lesson_id + s.seq) % 12),
       ELT(1 + (s.id % 4), 'TERM_MISS', 'CONCEPT_CONFUSE', 'CALC_ERROR', 'NONE'),
       ROUND(0.55 + (s.id % 45) / 100.0, 4),
       (s.id % 7 = 0)
FROM transcript_segment s;

INSERT INTO mastery_record (point_id, course_id, correct_cnt, error_cnt, score)
SELECT k.id, c.id,
       3 + ((k.id * c.id) % 12),
       (k.id + c.id) % 9,
       ROUND(100.0 * (3 + ((k.id * c.id) % 12)) /
             (3 + ((k.id * c.id) % 12) + ((k.id + c.id) % 9) + 1), 2)
FROM knowledge_point k CROSS JOIN course c;

INSERT INTO review_task (point_id, reason, priority, status)
SELECT m.point_id,
       CONCAT(k.name, ' 掌握度 ', m.score, '，建议优先复习'),
       CASE WHEN m.score < 60 THEN 3 WHEN m.score < 75 THEN 2 ELSE 1 END,
       ELT(1 + (m.point_id % 3), 'TODO', 'DONE', 'SKIPPED')
FROM mastery_record m
JOIN knowledge_point k ON k.id = m.point_id
WHERE m.score < 80;

UPDATE lesson l SET segment_count = (SELECT COUNT(*) FROM transcript_segment s WHERE s.lesson_id = l.id);
