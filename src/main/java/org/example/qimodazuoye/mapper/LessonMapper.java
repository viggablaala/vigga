package org.example.qimodazuoye.mapper;

import org.apache.ibatis.annotations.Param;
import org.example.qimodazuoye.entity.Lesson;

import java.util.List;

public interface LessonMapper {
    List<Lesson> findByCondition(@Param("courseId") Long courseId, @Param("kw") String kw);

    Lesson findById(Long id);

    List<Lesson> findByCourseId(Long courseId);

    int insert(Lesson lesson);

    int updateSegmentCount(@Param("id") Long id, @Param("count") int count);
}
