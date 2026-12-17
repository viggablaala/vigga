package org.example.qimodazuoye.mapper;

import org.example.qimodazuoye.entity.Course;

import java.util.List;

public interface CourseMapper {
    List<Course> findAll();

    Course findById(Long id);
}
