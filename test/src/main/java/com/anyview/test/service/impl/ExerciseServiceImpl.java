package com.anyview.test.service.impl;

import com.anyview.test.entity.Exercise;
import com.anyview.test.mapper.ExerciseMapper;
import com.anyview.test.service.ExerciseService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * @author 23217
 */
@Service
public class ExerciseServiceImpl extends ServiceImpl<ExerciseMapper, Exercise> implements ExerciseService {
}
