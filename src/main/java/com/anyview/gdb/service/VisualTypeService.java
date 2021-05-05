package com.anyview.gdb.service;

import com.anyview.entity.VisualType;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author: permission
 * @Description:
 * @Date: Create in 12:10 2020/1/13
 * @Modified By:
 */
@Service
public interface VisualTypeService {
    VisualType getByID(String id);

    List<VisualType> getAll();
}
