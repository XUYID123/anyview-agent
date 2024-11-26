package com.anyview.test.service.impl;

import com.anyview.test.entity.Classtable;
import com.anyview.test.mapper.ClassMapper;
import com.anyview.test.service.ClassService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author 23217
 */
@Service
public class ClassServiceImpl extends ServiceImpl<ClassMapper, Classtable> implements ClassService {
    @Autowired
    private ClassMapper classMapper;
    @Override
    public List<Classtable> findByTestId(Long testId) {
        return classMapper.findByTestId(testId);
    }
}
