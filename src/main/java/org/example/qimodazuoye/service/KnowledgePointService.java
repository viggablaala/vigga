package org.example.qimodazuoye.service;

import org.example.qimodazuoye.entity.KnowledgePoint;
import org.example.qimodazuoye.mapper.KnowledgePointMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KnowledgePointService {

    private final KnowledgePointMapper pointMapper;

    public KnowledgePointService(KnowledgePointMapper pointMapper) {
        this.pointMapper = pointMapper;
    }

    public List<KnowledgePoint> list() {
        return pointMapper.findAll();
    }
}
