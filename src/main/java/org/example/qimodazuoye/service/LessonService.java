package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.dto.LessonCreateRequest;
import org.example.qimodazuoye.entity.Lesson;
import org.example.qimodazuoye.entity.TranscriptSegment;
import org.example.qimodazuoye.mapper.CourseMapper;
import org.example.qimodazuoye.mapper.LessonMapper;
import org.example.qimodazuoye.mapper.TranscriptSegmentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class LessonService {

    private final LessonMapper lessonMapper;
    private final TranscriptSegmentMapper segmentMapper;
    private final CourseMapper courseMapper;

    public LessonService(LessonMapper lessonMapper, TranscriptSegmentMapper segmentMapper,
                         CourseMapper courseMapper) {
        this.lessonMapper = lessonMapper;
        this.segmentMapper = segmentMapper;
        this.courseMapper = courseMapper;
    }

    public List<Lesson> list(Long courseId, String kw) {
        return lessonMapper.findByCondition(courseId, kw);
    }

    public Lesson detail(Long id) {
        Lesson lesson = lessonMapper.findById(id);
        if (lesson == null) {
            throw new BusinessException(404, "课时不存在：" + id);
        }
        return lesson;
    }

    public List<TranscriptSegment> segments(Long lessonId) {
        detail(lessonId);
        return segmentMapper.findByLessonId(lessonId);
    }

    @Transactional
    public Lesson create(LessonCreateRequest request) {
        if (courseMapper.findById(request.getCourseId()) == null) {
            throw new BusinessException(404, "课程不存在：" + request.getCourseId());
        }
        Lesson lesson = new Lesson();
        lesson.setCourseId(request.getCourseId());
        lesson.setTitle(request.getTitle().trim());
        lesson.setLessonDate(parseDate(request.getLessonDate()));
        lesson.setAudioRef(request.getAudioRef());
        lesson.setWer(request.getWer() == null ? BigDecimal.ZERO : request.getWer());
        lessonMapper.insert(lesson);
        return lessonMapper.findById(lesson.getId());
    }

    private LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (Exception e) {
            throw new BusinessException("课时日期格式应为 yyyy-MM-dd");
        }
    }
}
