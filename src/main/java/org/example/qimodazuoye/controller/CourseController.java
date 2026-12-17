package org.example.qimodazuoye.controller;

import org.example.qimodazuoye.common.Result;
import org.example.qimodazuoye.entity.Course;
import org.example.qimodazuoye.service.CourseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public Result<List<Course>> list() {
        return Result.ok(courseService.list());
    }
}
