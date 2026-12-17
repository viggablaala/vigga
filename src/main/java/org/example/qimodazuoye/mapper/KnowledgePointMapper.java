package org.example.qimodazuoye.mapper;

import org.example.qimodazuoye.entity.KnowledgePoint;

import java.util.List;

public interface KnowledgePointMapper {
    List<KnowledgePoint> findAll();

    int countAll();
}
