package org.example.qimodazuoye.mapper;

import org.apache.ibatis.annotations.Param;
import org.example.qimodazuoye.entity.TranscriptSegment;

import java.util.List;

public interface TranscriptSegmentMapper {
    List<TranscriptSegment> findByLessonId(Long lessonId);

    TranscriptSegment findById(Long id);

    int countAll();

    int batchInsert(@Param("list") List<TranscriptSegment> list);

    int maxSeq(Long lessonId);

    int deleteByLessonId(Long lessonId);

    List<TranscriptSegment> searchByContent(@Param("kw") String kw, @Param("limit") int limit);
}
