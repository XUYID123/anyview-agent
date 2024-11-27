package com.anyview.test.service.impl;

import com.anyview.test.entity.ProblemTable;
import com.anyview.test.mapper.ProblemMapper;
import com.anyview.test.service.ProblemService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * @author 23217
 */
@Service
public class ProblemServiceImpl extends ServiceImpl<ProblemMapper, ProblemTable> implements ProblemService {
}
