package com.anyview.exercise.service.impl;

import com.anyview.dao.ScoreTableDao;
import com.anyview.entity.ScoreTable;
import com.anyview.exercise.service.ScoreTableService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;

@Service
public class ScoreTableServiceImpl extends BaseServiceImpl<Long, ScoreTable> implements ScoreTableService {

    @Autowired
    private ScoreTableDao scoreTableDao;

    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao = scoreTableDao;
    }

    @Override
    public ScoreTable findBySVC(Long studentId,Long schemeId,Long classId){
        HashMap<String,Object> map = new HashMap<>();
        map.put("sid",studentId);
        map.put("vid",schemeId);
        map.put("cid",classId);
        return find(map);
    }

    @Override
    public List<ScoreTable> findByVidAndCid(Long vid, Long cid) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("vid",vid);
        map.put("cid",cid);
        return findList(map);
    }

    @Override
    public void updateAll(List<ScoreTable> scoreTables) {
        for (ScoreTable scoreTable : scoreTables) {
            scoreTableDao.update(scoreTable);
        }
    }
}
