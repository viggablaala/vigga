package org.example.qimodazuoye.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MasteryRecord {
    private Long id;
    private Long pointId;
    private Long courseId;
    private Integer correctCnt;
    private Integer errorCnt;
    private BigDecimal score;
    private LocalDateTime updatedAt;
    private String pointName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPointId() { return pointId; }
    public void setPointId(Long pointId) { this.pointId = pointId; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public Integer getCorrectCnt() { return correctCnt; }
    public void setCorrectCnt(Integer correctCnt) { this.correctCnt = correctCnt; }
    public Integer getErrorCnt() { return errorCnt; }
    public void setErrorCnt(Integer errorCnt) { this.errorCnt = errorCnt; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getPointName() { return pointName; }
    public void setPointName(String pointName) { this.pointName = pointName; }
}
