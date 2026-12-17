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
}
