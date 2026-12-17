package org.example.qimodazuoye.service;

import org.example.qimodazuoye.entity.Course;
import org.example.qimodazuoye.entity.Lesson;
import org.example.qimodazuoye.entity.SegmentPoint;
import org.example.qimodazuoye.mapper.CourseMapper;
import org.example.qimodazuoye.mapper.KnowledgePointMapper;
import org.example.qimodazuoye.mapper.LessonMapper;
import org.example.qimodazuoye.mapper.MasteryRecordMapper;
import org.example.qimodazuoye.mapper.ReviewTaskMapper;
import org.example.qimodazuoye.mapper.SegmentPointMapper;
import org.example.qimodazuoye.mapper.TranscriptSegmentMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class WorkbenchService {

    private final CourseMapper courseMapper;
    private final LessonMapper lessonMapper;
    private final TranscriptSegmentMapper segmentMapper;
    private final KnowledgePointMapper pointMapper;
    private final MasteryRecordMapper masteryMapper;
    private final ReviewTaskMapper taskMapper;
    private final SegmentPointMapper segmentPointMapper;
    private final LessonService lessonService;

    @Value("${intelligence.provider:rule}")
    private String parseMode;

    public WorkbenchService(CourseMapper courseMapper, LessonMapper lessonMapper,
                            TranscriptSegmentMapper segmentMapper, KnowledgePointMapper pointMapper,
                            MasteryRecordMapper masteryMapper, ReviewTaskMapper taskMapper,
                            SegmentPointMapper segmentPointMapper, LessonService lessonService) {
        this.courseMapper = courseMapper;
        this.lessonMapper = lessonMapper;
        this.segmentMapper = segmentMapper;
        this.pointMapper = pointMapper;
        this.masteryMapper = masteryMapper;
        this.taskMapper = taskMapper;
        this.segmentPointMapper = segmentPointMapper;
        this.lessonService = lessonService;
    }

    public Map<String, Object> overview(Long courseId) {
        Map<String, Object> data = new LinkedHashMap<>();
        List<Course> courses = courseMapper.findAll();
        List<Lesson> lessons = lessonMapper.findByCondition(courseId, null);
        data.put("courses", courses);
        data.put("lessons", lessons);
        data.put("segmentTotal", segmentMapper.countAll());
        data.put("pointTotal", pointMapper.countAll());
        data.put("weakCount", masteryMapper.countWeak(new BigDecimal("60")));
        data.put("avgWer", averageWer(lessons));
        data.put("mastery", courseId == null ? List.of() : masteryMapper.findByCourseId(courseId));
        data.put("tasks", taskMapper.findByStatus("TODO"));
        data.put("parseMode", parseMode);
        return data;
    }

    public Map<String, Object> diagnostics(Long lessonId) {
        Lesson lesson = lessonService.detail(lessonId);
        List<SegmentPoint> attributions = segmentPointMapper.findByLessonId(lessonId);
        Map<String, Long> byType = attributions.stream().collect(Collectors.groupingBy(
                SegmentPoint::getErrorType, TreeMap::new, Collectors.counting()));
        long reviewed = attributions.stream()
                .filter(sp -> sp.getReviewed() != null && sp.getReviewed() == 1)
                .count();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("lesson", lesson);
        data.put("wer", lesson.getWer());
        data.put("quality", qualityLabel(lesson.getWer()));
        data.put("attributionTotal", attributions.size());
        data.put("reviewedCount", reviewed);
        data.put("errorTypeStats", byType);
        data.put("parseMode", parseMode);

        // 术语识别率 = 1 - 术语识别缺失(TERM_MISS)归因占比；复核率反映人工闭环进度
        long termMiss = byType.getOrDefault("TERM_MISS", 0L);
        if (attributions.isEmpty()) {
            data.put("termRecognitionRate", BigDecimal.ZERO);
            data.put("reviewRate", BigDecimal.ZERO);
        } else {
            BigDecimal total = BigDecimal.valueOf(attributions.size());
            data.put("termRecognitionRate", BigDecimal.ONE.subtract(
                    BigDecimal.valueOf(termMiss).divide(total, 4, RoundingMode.HALF_UP)));
            data.put("reviewRate", BigDecimal.valueOf(reviewed).divide(total, 4, RoundingMode.HALF_UP));
        }
        data.put("topErrors", segmentPointMapper.highFrequencyErrors(null, lessonId)
                .stream().limit(5).toList());
        return data;
    }

    /** 高频错因：按知识点 + 错因分组，用于诊断面板定位反复出错的内容。 */
    public Map<String, Object> highFrequencyErrors(Long courseId, Long lessonId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", segmentPointMapper.highFrequencyErrors(courseId, lessonId));
        return data;
    }

    /**
     * 识别质量趋势：按课时日期输出 WER 序列，用首尾差分估计斜率并预测下一课时 WER。
     * 属于轻量线性趋势外推，结果来自 lesson.wer 真实数据。
     */
    public Map<String, Object> trend(Long courseId) {
        List<Lesson> lessons = lessonMapper.findByCondition(courseId, null);
        List<Map<String, Object>> points = new ArrayList<>();
        for (Lesson lesson : lessons) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("lessonId", lesson.getId());
            point.put("title", lesson.getTitle());
            point.put("date", lesson.getLessonDate());
            point.put("wer", lesson.getWer());
            points.add(point);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("courseId", courseId);
        data.put("points", points);
        if (lessons.size() < 2) {
            data.put("forecast", null);
            data.put("trend", "课时不足，暂不预测");
            return data;
        }
        BigDecimal first = werOrZero(lessons.get(0));
        BigDecimal last = werOrZero(lessons.get(lessons.size() - 1));
        BigDecimal slope = last.subtract(first)
                .divide(BigDecimal.valueOf(lessons.size() - 1), 6, RoundingMode.HALF_UP);
        BigDecimal forecast = last.add(slope).setScale(4, RoundingMode.HALF_UP);
        if (forecast.compareTo(BigDecimal.ZERO) < 0) {
            forecast = BigDecimal.ZERO;
        }
        if (forecast.compareTo(BigDecimal.ONE) > 0) {
            forecast = BigDecimal.ONE;
        }
        String trend = slope.compareTo(new BigDecimal("0.002")) > 0 ? "识别质量可能下降"
                : slope.compareTo(new BigDecimal("-0.002")) < 0 ? "识别质量趋于改善"
                : "识别质量基本平稳";
        data.put("slope", slope);
        data.put("forecast", forecast);
        data.put("trend", trend);
        return data;
    }

    private BigDecimal werOrZero(Lesson lesson) {
        return lesson.getWer() == null ? BigDecimal.ZERO : lesson.getWer();
    }

    private BigDecimal averageWer(List<Lesson> lessons) {
        if (lessons.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = lessons.stream()
                .map(l -> l.getWer() == null ? BigDecimal.ZERO : l.getWer())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(lessons.size()), 4, RoundingMode.HALF_UP);
    }

    private String qualityLabel(BigDecimal wer) {
        if (wer == null) {
            return "暂无数据";
        }
        if (wer.compareTo(new BigDecimal("0.07")) < 0) {
            return "识别质量良好";
        }
        if (wer.compareTo(new BigDecimal("0.10")) < 0) {
            return "术语需复核";
        }
        return "建议重新校对转写稿";
    }
}
