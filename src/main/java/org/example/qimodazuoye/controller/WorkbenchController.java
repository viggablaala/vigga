package org.example.qimodazuoye.controller;

import org.example.qimodazuoye.common.Result;
import org.example.qimodazuoye.service.SearchService;
import org.example.qimodazuoye.service.WorkbenchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/workbench")
public class WorkbenchController {

    private final WorkbenchService workbenchService;
    private final SearchService searchService;

    public WorkbenchController(WorkbenchService workbenchService, SearchService searchService) {
        this.workbenchService = workbenchService;
        this.searchService = searchService;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview(@RequestParam(required = false) Long courseId) {
        return Result.ok(workbenchService.overview(courseId));
    }

    @GetMapping("/diagnostics")
    public Result<Map<String, Object>> diagnostics(@RequestParam Long lessonId) {
        return Result.ok(workbenchService.diagnostics(lessonId));
    }

    @GetMapping("/trend")
    public Result<Map<String, Object>> trend(@RequestParam(required = false) Long courseId) {
        return Result.ok(workbenchService.trend(courseId));
    }

    @GetMapping("/high-frequency-errors")
    public Result<Map<String, Object>> highFrequencyErrors(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long lessonId) {
        return Result.ok(workbenchService.highFrequencyErrors(courseId, lessonId));
    }

    @GetMapping("/search")
    public Result<Map<String, Object>> search(@RequestParam String kw,
                                              @RequestParam(required = false, defaultValue = "3") Integer limit) {
        return Result.ok(searchService.search(kw, Math.min(Math.max(limit, 1), 10)));
    }
}
