package org.example.qimodazuoye.controller;

import org.example.qimodazuoye.common.Result;
import org.example.qimodazuoye.entity.ReviewTask;
import org.example.qimodazuoye.service.MasteryService;
import org.example.qimodazuoye.service.ReviewTaskService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/review-tasks")
public class ReviewTaskController {

    private final ReviewTaskService reviewTaskService;
    private final MasteryService masteryService;

    public ReviewTaskController(ReviewTaskService reviewTaskService, MasteryService masteryService) {
        this.reviewTaskService = reviewTaskService;
        this.masteryService = masteryService;
    }

    @GetMapping
    public Result<List<ReviewTask>> list(@RequestParam(required = false) String status) {
        return Result.ok(reviewTaskService.list(status));
    }

    @PatchMapping("/{id}")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        reviewTaskService.changeStatus(id, body.get("status"));
        return Result.ok(null);
    }

    @PostMapping("/generate")
    public Result<Map<String, Object>> generate(@RequestParam Long courseId,
                                                @RequestParam(required = false) BigDecimal threshold) {
        return Result.ok(masteryService.generateTasks(courseId, threshold));
    }
}
