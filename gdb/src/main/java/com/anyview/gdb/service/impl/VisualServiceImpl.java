package com.anyview.gdb.service.impl;

import com.anyview.dao.VisualizationDao;
import com.anyview.entity.Visualization;
import com.anyview.gdb.service.VisualService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * @author :ShallCanyon
 * @Date: Create in 15:20 2021/11/4
 * @Description: 重构后的可视化表服务实现
 */

@Service
public class VisualServiceImpl implements VisualService{
    private final VisualizationDao visualizationDao;

    @Autowired
    public VisualServiceImpl(VisualizationDao visualizationDao){
        this.visualizationDao = visualizationDao;
    }

    @Override
    public Visualization find(Integer id) {
        return visualizationDao.find(id);
    }

    @Override
    public List<Visualization> findByParams(Map<String, ?> params) {
        return visualizationDao.findByParams(params);
    }

    @Override
    public List<Visualization> findByPage(Map<String, ?> params) {
        return visualizationDao.findByPage(params);
    }

    @Override
    public Long delete(Integer id) {
        return visualizationDao.delete(id);
    }

    @Override
    public Long update(Visualization visual) {
        return visualizationDao.update(visual);
    }

    @Override
    public Long insertAll(List<Visualization> visualList) {
        return visualizationDao.insertAll(visualList);
    }

    @Override
    public Long insert(Visualization visual) {
        return visualizationDao.insert(visual);
    }

    @Override
    public List<Visualization> getAll() {
        return visualizationDao.getAll();
    }

}
