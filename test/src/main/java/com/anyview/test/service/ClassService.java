package com.anyview.test.service;

import com.anyview.test.entity.Classtable;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * @author 23217
 */
public interface ClassService extends IService<Classtable> {
    List<Classtable> findByTestId(Long testId);
}
