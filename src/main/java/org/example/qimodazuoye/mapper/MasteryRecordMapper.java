package org.example.qimodazuoye.mapper;

import org.apache.ibatis.annotations.Param;
import org.example.qimodazuoye.entity.MasteryRecord;

import java.util.List;

public interface MasteryRecordMapper {
    List<MasteryRecord> findByCourseId(Long courseId);

    int countWeak(@Param("threshold") java.math.BigDecimal threshold);

    int upsert(MasteryRecord record);
}
