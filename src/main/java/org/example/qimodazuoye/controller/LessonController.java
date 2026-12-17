package org.example.qimodazuoye.controller;

import org.example.qimodazuoye.common.Result;
import org.example.qimodazuoye.entity.Lesson;
import org.example.qimodazuoye.entity.TranscriptSegment;
import org.example.qimodazuoye.service.LessonService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/lessons")
public class LessonController {

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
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
}
