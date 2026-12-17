package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.entity.Lesson;
import org.example.qimodazuoye.entity.TranscriptSegment;
import org.example.qimodazuoye.mapper.LessonMapper;
import org.example.qimodazuoye.mapper.TranscriptSegmentMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LessonService {

    private final LessonMapper lessonMapper;
    private final TranscriptSegmentMapper segmentMapper;

    public LessonService(LessonMapper lessonMapper, TranscriptSegmentMapper segmentMapper) {
        this.lessonMapper = lessonMapper;
        this.segmentMapper = segmentMapper;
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
}
