package org.example.qimodazuoye.controller;

import jakarta.validation.Valid;
import org.example.qimodazuoye.common.Result;
import org.example.qimodazuoye.dto.LessonCreateRequest;
import org.example.qimodazuoye.dto.SegmentImportRequest;
import org.example.qimodazuoye.entity.Lesson;
import org.example.qimodazuoye.entity.TranscriptSegment;
import org.example.qimodazuoye.service.LessonService;
import org.example.qimodazuoye.service.SegmentImportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/lessons")
public class LessonController {

    private final LessonService lessonService;
    private final SegmentImportService segmentImportService;

    public LessonController(LessonService lessonService, SegmentImportService segmentImportService) {
        this.lessonService = lessonService;
        this.segmentImportService = segmentImportService;
    }

    @GetMapping
    public Result<List<Lesson>> list(@RequestParam(required = false) Long courseId,
                                    @RequestParam(required = false) String kw) {
        return Result.ok(lessonService.list(courseId, kw));
    }

    @GetMapping("/{id}")
    public Result<Lesson> detail(@PathVariable Long id) {
        return Result.ok(lessonService.detail(id));
    }

    @GetMapping("/{id}/segments")
    public Result<List<TranscriptSegment>> segments(@PathVariable Long id) {
        return Result.ok(lessonService.segments(id));
    }

    @PostMapping
    public Result<Lesson> create(@Valid @RequestBody LessonCreateRequest request) {
        return Result.ok(lessonService.create(request));
    }

    @PostMapping("/{id}/segments/batch")
    public Result<Map<String, Object>> importSegments(@PathVariable Long id,
                                                     @Valid @RequestBody SegmentImportRequest request) {
        return Result.ok(segmentImportService.importSegments(id, request));
    }
}
