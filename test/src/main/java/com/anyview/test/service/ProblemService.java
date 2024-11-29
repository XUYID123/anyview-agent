package com.anyview.test.service;

import com.anyview.dto.WorktableQuestion;
import com.anyview.test.entity.Problem;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * @author 23217
 */
public interface ProblemService extends IService<Problem> {
    List<WorktableQuestion> findByWorkingTableVid(Long vId);
}
