package org.example.qimodazuoye.service;

import org.example.qimodazuoye.entity.Course;
import org.example.qimodazuoye.mapper.CourseMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourseService {

    private final CourseMapper courseMapper;

    public CourseService(CourseMapper courseMapper) {
        this.courseMapper = courseMapper;
    }

    public List<Course> list() {
        return courseMapper.findAll();
    }
}
