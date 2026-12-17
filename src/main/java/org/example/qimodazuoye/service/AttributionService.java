package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.dto.ReviewRequest;
import org.example.qimodazuoye.entity.SegmentPoint;
import org.example.qimodazuoye.mapper.KnowledgePointMapper;
import org.example.qimodazuoye.mapper.SegmentPointMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AttributionService {

    private static final Set<String> ERROR_TYPES =
            Set.of("TERM_MISS", "CONCEPT_CONFUSE", "CALC_ERROR", "NONE");

    private final SegmentPointMapper segmentPointMapper;
    private final KnowledgePointMapper pointMapper;
    private final LessonService lessonService;

    public AttributionService(SegmentPointMapper segmentPointMapper,
                              KnowledgePointMapper pointMapper,
                              LessonService lessonService) {
        this.segmentPointMapper = segmentPointMapper;
        this.pointMapper = pointMapper;
        this.lessonService = lessonService;
    }

    public List<SegmentPoint> listByLesson(Long lessonId) {
        lessonService.detail(lessonId);
        return segmentPointMapper.findByLessonId(lessonId);
    }

    /** 人工复核：修正知识点与错因，并把该条归因标记为已复核。 */
    public Map<String, Object> review(Long id, ReviewRequest request) {
        SegmentPoint current = segmentPointMapper.findById(id);
        if (current == null) {
            throw new BusinessException(404, "归因记录不存在：" + id);
        }
        if (pointMapper.findById(request.getPointId()) == null) {
            throw new BusinessException("知识点不存在：" + request.getPointId());
        }
        if (!ERROR_TYPES.contains(request.getErrorType())) {
            throw new BusinessException("错因类型只能是 TERM_MISS / CONCEPT_CONFUSE / CALC_ERROR / NONE");
        }
        segmentPointMapper.updateReview(id, request.getPointId(), request.getErrorType());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("attribution", segmentPointMapper.findById(id));
        return data;
    }
}
