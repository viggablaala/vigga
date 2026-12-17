package org.example.qimodazuoye.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class SegmentImportRequest {

    @NotEmpty(message = "导入内容不能为空")
    @Size(max = 200, message = "单次最多导入 200 段")
    @Valid
    private List<SegmentItem> items;

    /** append 追加分段；replace 覆盖本课时原有分段 */
    private String mode = "append";

    public static class SegmentItem {
        @NotBlank(message = "转写稿内容不能为空")
        @Size(max = 1000, message = "单段内容不能超过 1000 字")
        private String content;

        private String speaker;
        private Long startMs;

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getSpeaker() { return speaker; }
        public void setSpeaker(String speaker) { this.speaker = speaker; }
        public Long getStartMs() { return startMs; }
        public void setStartMs(Long startMs) { this.startMs = startMs; }
    }

    public List<SegmentItem> getItems() { return items; }
    public void setItems(List<SegmentItem> items) { this.items = items; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
}
