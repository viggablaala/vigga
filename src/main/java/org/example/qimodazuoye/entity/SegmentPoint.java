package org.example.qimodazuoye.entity;

import java.math.BigDecimal;

public class SegmentPoint {
    private Long id;
    private Long segmentId;
    private Long pointId;
    private String errorType;
    private BigDecimal confidence;
    private Integer reviewed;
    private String pointName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSegmentId() { return segmentId; }
    public void setSegmentId(Long segmentId) { this.segmentId = segmentId; }
    public Long getPointId() { return pointId; }
    public void setPointId(Long pointId) { this.pointId = pointId; }
    public String getErrorType() { return errorType; }
    public void setErrorType(String errorType) { this.errorType = errorType; }
    public BigDecimal getConfidence() { return confidence; }
    public void setConfidence(BigDecimal confidence) { this.confidence = confidence; }
    public Integer getReviewed() { return reviewed; }
    public void setReviewed(Integer reviewed) { this.reviewed = reviewed; }
    public String getPointName() { return pointName; }
    public void setPointName(String pointName) { this.pointName = pointName; }
}
