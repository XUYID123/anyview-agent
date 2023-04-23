package com.anyview.user.service.impl;

import com.anyview.dao.ScoreTableDao;
import com.anyview.entity.ScoreTable;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.ScoreTableService;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * @author hjq
 * @date 2023/4/20 20:52
 */
@Service

public class ScoreTableServiceImpl extends BaseServiceImpl<Long, ScoreTable> implements ScoreTableService {
    @Resource
    private ScoreTableDao scoreTableDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao=scoreTableDao;
    }

    @Override
    public List<ScoreTable> findByParams(Map<String, ?> param) {
        return scoreTableDao.findByParams(param);
    }

    @Override
    public Integer findPracticeProportion(Long schemeId, Long classId) {
        return scoreTableDao.findPracticeProportion(schemeId,classId);
    }

    @Override
    public Integer findProcessProportion(Long schemeId, Long classId) {
        return scoreTableDao.findProcessProportion(schemeId,classId);
    }
}
