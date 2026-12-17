package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.entity.KnowledgePoint;
import org.example.qimodazuoye.entity.TranscriptSegment;
import org.example.qimodazuoye.mapper.KnowledgePointMapper;
import org.example.qimodazuoye.mapper.TranscriptSegmentMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SearchService {

    private final KnowledgePointMapper pointMapper;
    private final TranscriptSegmentMapper segmentMapper;

    public SearchService(KnowledgePointMapper pointMapper, TranscriptSegmentMapper segmentMapper) {
        this.pointMapper = pointMapper;
        this.segmentMapper = segmentMapper;
    }

    /**
     * 知识点检索：先按名称/类别匹配知识点，再展开该知识点在转写稿中的真实片段。
     * 结果全部来自数据库查询，不做实时大模型调用。
     */
    public Map<String, Object> search(String keyword, int limit) {
        if (keyword == null || keyword.isBlank()) {
            throw new BusinessException("请输入检索关键词");
        }
        String kw = keyword.trim();
        List<KnowledgePoint> points = pointMapper.searchByName(kw);
        List<Map<String, Object>> results = new ArrayList<>();
        for (KnowledgePoint point : points) {
            List<TranscriptSegment> segments = segmentMapper.searchByContent(point.getName(), limit);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("point", point);
            item.put("hitCount", segments.size());
            item.put("segments", segments);
            results.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("keyword", kw);
        data.put("pointCount", points.size());
        data.put("results", results);
        return data;
    }
}
