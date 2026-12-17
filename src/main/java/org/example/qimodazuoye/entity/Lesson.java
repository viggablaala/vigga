package org.example.qimodazuoye.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Lesson {
    private Long id;
    private Long courseId;
    private String title;
    private LocalDate lessonDate;
    private String audioRef;
    private BigDecimal wer;
    private Integer segmentCount;
    private LocalDateTime createdAt;
    private String courseName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public LocalDate getLessonDate() { return lessonDate; }
    public void setLessonDate(LocalDate lessonDate) { this.lessonDate = lessonDate; }
    public String getAudioRef() { return audioRef; }
    public void setAudioRef(String audioRef) { this.audioRef = audioRef; }
    public BigDecimal getWer() { return wer; }
    public void setWer(BigDecimal wer) { this.wer = wer; }
    public Integer getSegmentCount() { return segmentCount; }
    public void setSegmentCount(Integer segmentCount) { this.segmentCount = segmentCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }
}
