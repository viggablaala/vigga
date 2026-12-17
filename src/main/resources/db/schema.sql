-- 课堂听诊：建表脚本
-- 导入方式：mysql -uroot -p < src/main/resources/db/schema.sql
CREATE DATABASE IF NOT EXISTS ketang_tingzhen DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ketang_tingzhen;

DROP TABLE IF EXISTS review_task;
DROP TABLE IF EXISTS mastery_record;
DROP TABLE IF EXISTS segment_point;
DROP TABLE IF EXISTS transcript_segment;
DROP TABLE IF EXISTS knowledge_point;
DROP TABLE IF EXISTS lesson;
DROP TABLE IF EXISTS course;

CREATE TABLE course (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    term        VARCHAR(40)  NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课程';

CREATE TABLE lesson (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    course_id     BIGINT NOT NULL,
    title         VARCHAR(120) NOT NULL,
    lesson_date   DATE,
    audio_ref     VARCHAR(200),
    wer           DECIMAL(6,4) NOT NULL DEFAULT 0,
    segment_count INT NOT NULL DEFAULT 0,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_lesson_course (course_id),
    CONSTRAINT fk_lesson_course FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='课时';

CREATE TABLE transcript_segment (
    id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    lesson_id BIGINT NOT NULL,
    seq       INT NOT NULL,
    content   TEXT,
    speaker   VARCHAR(40),
    start_ms  BIGINT NOT NULL DEFAULT 0,
    INDEX idx_segment_lesson (lesson_id, seq),
    CONSTRAINT fk_segment_lesson FOREIGN KEY (lesson_id) REFERENCES lesson(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='转写稿分段';

CREATE TABLE knowledge_point (
    id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    name      VARCHAR(100) NOT NULL,
    category  VARCHAR(60),
    parent_id BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点';

CREATE TABLE segment_point (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    segment_id  BIGINT NOT NULL,
    point_id    BIGINT NOT NULL,
    error_type  VARCHAR(40) NOT NULL DEFAULT 'NONE',
    confidence  DECIMAL(5,4) NOT NULL DEFAULT 0,
    reviewed    TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_segment_point (segment_id, point_id),
    INDEX idx_sp_point (point_id),
    CONSTRAINT fk_sp_segment FOREIGN KEY (segment_id) REFERENCES transcript_segment(id),
    CONSTRAINT fk_sp_point FOREIGN KEY (point_id) REFERENCES knowledge_point(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='转写稿-知识点归因（含人工复核）';

CREATE TABLE mastery_record (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    point_id    BIGINT NOT NULL,
    course_id   BIGINT NOT NULL,
    correct_cnt INT NOT NULL DEFAULT 0,
    error_cnt   INT NOT NULL DEFAULT 0,
    score       DECIMAL(5,2) NOT NULL DEFAULT 0,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_point_course (point_id, course_id),
    CONSTRAINT fk_mr_point FOREIGN KEY (point_id) REFERENCES knowledge_point(id),
    CONSTRAINT fk_mr_course FOREIGN KEY (course_id) REFERENCES course(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点掌握度';

CREATE TABLE review_task (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    point_id   BIGINT NOT NULL,
    reason     VARCHAR(200),
    priority   INT NOT NULL DEFAULT 0,
    status     VARCHAR(20) NOT NULL DEFAULT 'TODO',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_task_status (status, priority),
    CONSTRAINT fk_task_point FOREIGN KEY (point_id) REFERENCES knowledge_point(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='个性化复习任务';
