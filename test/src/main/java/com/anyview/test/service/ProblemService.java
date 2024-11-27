package com.anyview.test.service;

import com.anyview.dto.WorktableQuestion;
import com.anyview.test.entity.ProblemTable;
import com.baomidou.mybatisplus.extension.service.IService;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 23217
 */
public interface ProblemService extends IService<ProblemTable> {
    List<WorktableQuestion> findByWorkingTableVid(Long vId);
}
