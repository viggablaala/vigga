package org.example.qimodazuoye.controller;

import org.example.qimodazuoye.common.Result;
import org.example.qimodazuoye.service.IntelligenceService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final IntelligenceService intelligenceService;

    public AnalysisController(IntelligenceService intelligenceService) {
        this.intelligenceService = intelligenceService;
    }

    @PostMapping("/segments/{id}/extract")
    public Result<Map<String, Object>> extract(@PathVariable Long id) {
        return Result.ok(intelligenceService.extractAndPersist(id));
    }

    @PostMapping("/lessons/{id}/extract")
    public Result<Map<String, Object>> extractLesson(@PathVariable Long id) {
        return Result.ok(intelligenceService.extractLesson(id));
    }
}
