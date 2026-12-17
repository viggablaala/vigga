package org.example.qimodazuoye.controller;

import jakarta.validation.Valid;
import org.example.qimodazuoye.common.Result;
import org.example.qimodazuoye.dto.ReviewRequest;
import org.example.qimodazuoye.entity.SegmentPoint;
import org.example.qimodazuoye.service.AttributionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attributions")
public class AttributionController {

    private final AttributionService attributionService;

    public AttributionController(AttributionService attributionService) {
        this.attributionService = attributionService;
    }

    @GetMapping
    public Result<List<SegmentPoint>> list(@RequestParam Long lessonId) {
        return Result.ok(attributionService.listByLesson(lessonId));
    }

    @PutMapping("/{id}/review")
    public Result<Map<String, Object>> review(@PathVariable Long id,
                                             @Valid @RequestBody ReviewRequest request) {
        return Result.ok(attributionService.review(id, request));
    }
}
