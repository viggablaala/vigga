package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.entity.MasteryRecord;
import org.example.qimodazuoye.entity.ReviewTask;
import org.example.qimodazuoye.mapper.MasteryRecordMapper;
import org.example.qimodazuoye.mapper.ReviewTaskMapper;
import org.example.qimodazuoye.mapper.SegmentPointMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MasteryService {

    private final SegmentPointMapper segmentPointMapper;
    private final MasteryRecordMapper masteryMapper;
    private final ReviewTaskMapper taskMapper;

    public MasteryService(SegmentPointMapper segmentPointMapper,
                          MasteryRecordMapper masteryMapper,
                          ReviewTaskMapper taskMapper) {
        this.segmentPointMapper = segmentPointMapper;
        this.masteryMapper = masteryMapper;
        this.taskMapper = taskMapper;
    }

    /**
     * 依据已落库的归因（含人工复核修正）重算掌握度。
     * score = 100 * 正确数 / (正确数 + 错误数 + 1)，+1 为拉普拉斯平滑，避免零归因时直接满分。
     */
    @Transactional
    public Map<String, Object> recompute(Long courseId) {
        List<Map<String, Object>> rows = segmentPointMapper.aggregateByPoint(courseId);
        for (Map<String, Object> row : rows) {
            MasteryRecord record = new MasteryRecord();
            record.setPointId(asLong(row.get("pointId")));
            record.setCourseId(asLong(row.get("courseId")));
            int correct = asInt(row.get("correctCnt"));
            int error = asInt(row.get("errorCnt"));
            record.setCorrectCnt(correct);
            record.setErrorCnt(error);
            record.setScore(BigDecimal.valueOf(100.0 * correct / (correct + error + 1))
                    .setScale(2, RoundingMode.HALF_UP));
            masteryMapper.upsert(record);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("courseId", courseId);
        data.put("updated", rows.size());
        return data;
    }

    /**
     * 按掌握度阈值生成复习任务：分数越低优先级越高；同一知识点已有未完成任务则跳过，保证幂等。
     */
    @Transactional
    public Map<String, Object> generateTasks(Long courseId, BigDecimal threshold) {
        if (courseId == null) {
            throw new BusinessException("请先选择要生成复习任务的课程");
        }
        BigDecimal limit = threshold == null ? new BigDecimal("75") : threshold;
        List<MasteryRecord> weak = masteryMapper.findByCourseId(courseId).stream()
                .filter(m -> m.getScore() != null && m.getScore().compareTo(limit) < 0)
                .toList();

        int created = 0;
        int skipped = 0;
        for (MasteryRecord m : weak) {
            if (taskMapper.countOpenByPoint(m.getPointId()) > 0) {
                skipped++;
                continue;
            }
            ReviewTask task = new ReviewTask();
            task.setPointId(m.getPointId());
            task.setReason(m.getPointName() + " 掌握度 " + m.getScore()
                    + "，错因 " + m.getErrorCnt() + " 条，建议优先复习");
            task.setPriority(m.getScore().compareTo(new BigDecimal("60")) < 0 ? 3 : 2);
            task.setStatus("TODO");
            taskMapper.insert(task);
            created++;
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("courseId", courseId);
        data.put("threshold", limit);
        data.put("weakCount", weak.size());
        data.put("created", created);
        data.put("skipped", skipped);
        return data;
    }

    private Long asLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private int asInt(Object value) {
        return value == null ? 0 : ((Number) value).intValue();
    }
}
