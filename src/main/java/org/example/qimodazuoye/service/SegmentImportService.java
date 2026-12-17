package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.dto.SegmentImportRequest;
import org.example.qimodazuoye.entity.Lesson;
import org.example.qimodazuoye.entity.TranscriptSegment;
import org.example.qimodazuoye.mapper.LessonMapper;
import org.example.qimodazuoye.mapper.SegmentPointMapper;
import org.example.qimodazuoye.mapper.TranscriptSegmentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SegmentImportService {

    private final LessonMapper lessonMapper;
    private final TranscriptSegmentMapper segmentMapper;
    private final SegmentPointMapper segmentPointMapper;

    public SegmentImportService(LessonMapper lessonMapper,
                               TranscriptSegmentMapper segmentMapper,
                               SegmentPointMapper segmentPointMapper) {
        this.lessonMapper = lessonMapper;
        this.segmentMapper = segmentMapper;
        this.segmentPointMapper = segmentPointMapper;
    }

    /**
     * 批量导入转写稿分段。append 追加到已有 seq 之后，replace 先清除本课时旧分段与归因。
     * 整批在一个事务内完成，任何一条失败全部回滚，并同步维护 lesson.segment_count。
     */
    @Transactional
    public Map<String, Object> importSegments(Long lessonId, SegmentImportRequest request) {
        Lesson lesson = lessonMapper.findById(lessonId);
        if (lesson == null) {
            throw new BusinessException(404, "课时不存在：" + lessonId);
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("导入内容不能为空");
        }

        boolean replace = "replace".equalsIgnoreCase(request.getMode());
        if (replace) {
            segmentPointMapper.deleteByLessonId(lessonId);
            segmentMapper.deleteByLessonId(lessonId);
        }

        int baseSeq = replace ? 0 : segmentMapper.maxSeq(lessonId);
        List<TranscriptSegment> batch = new ArrayList<>();
        for (int i = 0; i < request.getItems().size(); i++) {
            SegmentImportRequest.SegmentItem item = request.getItems().get(i);
            int seq = baseSeq + i + 1;
            TranscriptSegment segment = new TranscriptSegment();
            segment.setLessonId(lessonId);
            segment.setSeq(seq);
            segment.setContent(item.getContent().trim());
            segment.setSpeaker(item.getSpeaker() == null || item.getSpeaker().isBlank()
                    ? "教师" : item.getSpeaker().trim());
            segment.setStartMs(item.getStartMs() == null ? (long) seq * 8000 : item.getStartMs());
            batch.add(segment);
        }
        segmentMapper.batchInsert(batch);

        int total = segmentMapper.findByLessonId(lessonId).size();
        lessonMapper.updateSegmentCount(lessonId, total);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("lessonId", lessonId);
        data.put("imported", batch.size());
        data.put("mode", replace ? "replace" : "append");
        data.put("segmentCount", total);
        return data;
    }
}
