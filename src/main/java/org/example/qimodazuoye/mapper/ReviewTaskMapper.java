package org.example.qimodazuoye.mapper;

import org.apache.ibatis.annotations.Param;
import org.example.qimodazuoye.entity.ReviewTask;

import java.util.List;

public interface ReviewTaskMapper {
    List<ReviewTask> findByStatus(@Param("status") String status);

    ReviewTask findById(Long id);

    int updateStatus(@Param("id") Long id, @Param("status") String status);

    int insert(ReviewTask task);

    int countOpenByPoint(Long pointId);
}
