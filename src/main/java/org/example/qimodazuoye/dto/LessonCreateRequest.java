package org.example.qimodazuoye.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class LessonCreateRequest {

    @NotNull(message = "请选择课程")
    private Long courseId;

    @NotBlank(message = "课时标题不能为空")
    private String title;

    /** yyyy-MM-dd */
    private String lessonDate;

    private String audioRef;

    private BigDecimal wer;

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getLessonDate() { return lessonDate; }
    public void setLessonDate(String lessonDate) { this.lessonDate = lessonDate; }
    public String getAudioRef() { return audioRef; }
    public void setAudioRef(String audioRef) { this.audioRef = audioRef; }
    public BigDecimal getWer() { return wer; }
    public void setWer(BigDecimal wer) { this.wer = wer; }
}
