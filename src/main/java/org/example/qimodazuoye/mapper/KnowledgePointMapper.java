package org.example.qimodazuoye.mapper;

import org.apache.ibatis.annotations.Param;
import org.example.qimodazuoye.entity.KnowledgePoint;

import java.util.List;

public interface KnowledgePointMapper {
    List<KnowledgePoint> findAll();

    int countAll();

    KnowledgePoint findById(Long id);

    List<KnowledgePoint> searchByName(@Param("kw") String kw);
}
