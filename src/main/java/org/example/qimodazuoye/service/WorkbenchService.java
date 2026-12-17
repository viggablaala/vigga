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
        return data;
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
