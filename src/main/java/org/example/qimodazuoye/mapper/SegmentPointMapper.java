package org.example.qimodazuoye.mapper;

import org.apache.ibatis.annotations.Param;
import org.example.qimodazuoye.entity.SegmentPoint;

import java.util.List;

public interface SegmentPointMapper {
    List<SegmentPoint> findBySegmentId(Long segmentId);

    List<SegmentPoint> findByLessonId(Long lessonId);

    int countByLessonId(Long lessonId);

    int updateReviewed(@Param("id") Long id, @Param("reviewed") Integer reviewed);

    int insert(SegmentPoint segmentPoint);

    int deleteByLessonId(Long lessonId);

    SegmentPoint findById(Long id);

    int updateReview(@Param("id") Long id, @Param("pointId") Long pointId,
                     @Param("errorType") String errorType);

    List<java.util.Map<String, Object>> aggregateByPoint(@Param("courseId") Long courseId);

    List<java.util.Map<String, Object>> highFrequencyErrors(@Param("courseId") Long courseId,
                                                           @Param("lessonId") Long lessonId);
}
