package com.anyview.test.service.impl;

import com.anyview.dto.WorktableQuestion;
import com.anyview.test.entity.ProblemTable;
import com.anyview.test.mapper.ProblemMapper;
import com.anyview.test.service.ProblemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * @author 23217
 */
@Service
public class ProblemServiceImpl extends ServiceImpl<ProblemMapper, ProblemTable> implements ProblemService {
    @Autowired
    private ProblemMapper problemMapper;
    @Override
    public List<WorktableQuestion> findByWorkingTableVid(Long vId) {
        return problemMapper.findByWorkingTableVid(vId);
    }
}
