package org.example.qimodazuoye.service;

import org.example.qimodazuoye.common.BusinessException;
import org.example.qimodazuoye.entity.ReviewTask;
import org.example.qimodazuoye.mapper.ReviewTaskMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class ReviewTaskService {

    private static final Set<String> ALLOWED_STATUS = Set.of("TODO", "DONE", "SKIPPED");

    private final ReviewTaskMapper reviewTaskMapper;

    public ReviewTaskService(ReviewTaskMapper reviewTaskMapper) {
        this.reviewTaskMapper = reviewTaskMapper;
    }

    public List<ReviewTask> list(String status) {
        return reviewTaskMapper.findByStatus(status);
    }

    public void changeStatus(Long id, String status) {
        if (status == null || !ALLOWED_STATUS.contains(status)) {
            throw new BusinessException("任务状态只能是 TODO / DONE / SKIPPED");
        }
        if (reviewTaskMapper.findById(id) == null) {
            throw new BusinessException(404, "复习任务不存在：" + id);
        }
        reviewTaskMapper.updateStatus(id, status);
    }
}
