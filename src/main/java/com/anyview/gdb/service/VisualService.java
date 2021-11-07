package com.anyview.gdb.service;

import com.anyview.entity.Visualization;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @author ShallCanyon
 * @Date 2021/11/4 15:20
 * @Description 重构后的可视化表服务
 */

public interface VisualService {
    Visualization find(Integer id);
    List<Visualization> findByParams(Map<String, ?> params);
    List<Visualization> findByPage(Map<String, ?> params);
    Long delete(Integer id);
    Long update(@Param("visual") Visualization visual);
    Long insertAll(List<Visualization> visualList);
    Long insert(@Param("visual") Visualization visual);
    List<Visualization> getAll();
}
