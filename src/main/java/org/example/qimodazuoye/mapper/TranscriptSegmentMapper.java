package org.example.qimodazuoye.mapper;

import org.example.qimodazuoye.entity.TranscriptSegment;

import java.util.List;

public interface TranscriptSegmentMapper {
    List<TranscriptSegment> findByLessonId(Long lessonId);

    TranscriptSegment findById(Long id);

    int countAll();
}
