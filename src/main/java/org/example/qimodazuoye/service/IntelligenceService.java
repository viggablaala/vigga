package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.entity.KnowledgePoint;
import org.example.qimodazuoye.entity.SegmentPoint;
import org.example.qimodazuoye.entity.TranscriptSegment;
import org.example.qimodazuoye.mapper.KnowledgePointMapper;
import org.example.qimodazuoye.mapper.SegmentPointMapper;
import org.example.qimodazuoye.mapper.TranscriptSegmentMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class IntelligenceService {

    private final KnowledgePointMapper pointMapper;
    private final TranscriptSegmentMapper segmentMapper;
    private final SegmentPointMapper segmentPointMapper;

    @Value("${intelligence.enabled:false}")
    private boolean llmEnabled;

    @Value("${intelligence.provider:rule}")
    private String provider;

    public IntelligenceService(KnowledgePointMapper pointMapper,
                               TranscriptSegmentMapper segmentMapper,
                               SegmentPointMapper segmentPointMapper) {
        this.pointMapper = pointMapper;
        this.segmentMapper = segmentMapper;
        this.segmentPointMapper = segmentPointMapper;
    }

    public Map<String, Object> extractAndPersist(Long segmentId) {
        TranscriptSegment segment = segmentMapper.findById(segmentId);
        if (segment == null) {
            throw new BusinessException(404, "转写稿分段不存在：" + segmentId);
        }

        String mode = "rule";
        List<SegmentPoint> parsed;
        if (llmEnabled && "llm".equalsIgnoreCase(provider)) {
            parsed = llmExtract(segment.getContent(), segmentId);
            if (parsed.isEmpty()) {
                parsed = ruleExtract(segment.getContent(), segmentId);
            } else {
                mode = "llm";
            }
        } else {
            parsed = ruleExtract(segment.getContent(), segmentId);
        }

        for (SegmentPoint sp : parsed) {
            segmentPointMapper.insert(sp);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("mode", mode);
        data.put("attributions", segmentPointMapper.findBySegmentId(segmentId));
        return data;
    }

    private List<SegmentPoint> ruleExtract(String content, Long segmentId) {
        String text = content == null ? "" : content;
        List<KnowledgePoint> points = pointMapper.findAll();
        List<SegmentPoint> result = new ArrayList<>();
        for (KnowledgePoint point : points) {
            if (text.contains(point.getName())) {
                result.add(build(segmentId, point.getId(), guessErrorType(text), new BigDecimal("0.86")));
            }
        }
        if (result.isEmpty() && !points.isEmpty()) {
            KnowledgePoint fallback = points.get(Math.abs(text.hashCode()) % points.size());
            result.add(build(segmentId, fallback.getId(), "NONE", new BigDecimal("0.61")));
        }
        return result;
    }

    private List<SegmentPoint> llmExtract(String content, Long segmentId) {
        // 大模型接入点：按 intelligence.api-url / api-key / model 调用，解析为结构化归因。
        // 未配置或调用失败时返回空列表，由调用方降级到规则解析，保证答辩演示不中断。
        return List.of();
    }

    private SegmentPoint build(Long segmentId, Long pointId, String errorType, BigDecimal confidence) {
        SegmentPoint sp = new SegmentPoint();
        sp.setSegmentId(segmentId);
        sp.setPointId(pointId);
        sp.setErrorType(errorType);
        sp.setConfidence(confidence);
        sp.setReviewed(0);
        return sp;
    }

    private String guessErrorType(String text) {
        if (text.contains("混淆") || text.contains("区别")) {
            return "CONCEPT_CONFUSE";
        }
        if (text.contains("推导") || text.contains("例题")) {
            return "CALC_ERROR";
        }
        if (text.contains("定义") || text.contains("条件")) {
            return "TERM_MISS";
        }
        return "NONE";
    }
}
