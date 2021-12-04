package com.anyview.exam.service.Impl;

import com.anyview.dao.ScoreTableDao;
import com.anyview.entity.Exercise;
import com.anyview.entity.SchemeContentTable;
import com.anyview.entity.ScoreTable;
import com.anyview.exam.service.ExerciseService;
import com.anyview.exam.service.SchemeContentService;
import com.anyview.exam.service.ScoreTableService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Author CZM
 * @create 2020/11/8
 */
@Service
public class ScoreTableServiceImpl extends BaseServiceImpl<Long, ScoreTable> implements ScoreTableService {

    @Autowired
    private ScoreTableDao scoreTableDao;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private SchemeContentService schemeContentService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = scoreTableDao;
    }

    @Override
    public Long update(ScoreTable entity) {
        ScoreTable scoreTable = findBySVC(entity.getSid(), entity.getVid(), entity.getCid());
        if (scoreTable == null) {
            return 0L;
        }
        //题目对应分数
        Map<Long, Float> scoreMap = schemeContentService.getContentBySchemeId(entity.getVid())
                .stream().collect(Collectors.toMap(SchemeContentTable::getPid, SchemeContentTable::getScore));
        entity.setUpdater("student_" + entity.getSid());
        Date time = new Date();
        entity.setUpdateTime(time);
        Map<String, Object> params = new HashMap<>(4);
        params.put("vid", entity.getVid());
        params.put("sid", entity.getSid());
        params.put("cid", entity.getCid());
        //筛选出已经通过的做题答案
        params.put("exerciseStatus", 2);
        List<Exercise> exerciseList = exerciseService.findList(params);
        long totalTime = 0L;
        float totalScore = 0f;
        for (Exercise exercise : exerciseList) {
            totalTime += exercise.getAccumTime() == null ? 0 : exercise.getAccumTime();
            //已通过就得分
            totalScore += scoreMap.get(exercise.getPid());
        }
        entity.setTotalTime(totalTime);
        //设置已完成的题目数
        entity.setPassNum(exerciseList.size());
        if(entity.getScore() != null) {
            entity.setScore(totalScore);
        }
        return super.update(entity);
    }

    @Override
    public ScoreTable findBySVC(Long sid, Long vid, Long cid) {
        Map<String, Object> params = new HashMap<>(3);
        params.put("sid", sid);
        params.put("vid", vid);
        params.put("cid", cid);
        return find(params);
    }

    @Override
    public void createScoreTable(Long userId, Long vId, Long classId) {
        Date currentTime = new Date();
        ScoreTable scoreTable = findBySVC(userId, vId, classId);
        if(scoreTable == null){
            // 非常冗余的初始化属性<3
            ScoreTable newScoreTable = new ScoreTable(userId, vId, classId);
            newScoreTable.setCreateTime(currentTime);
            newScoreTable.setCreater("student_" + userId);
            newScoreTable.setUpdateTime(currentTime);
            newScoreTable.setUpdater("student_" + userId);
            newScoreTable.setScore(0f);
            newScoreTable.setPassNum(0);
            newScoreTable.setTotalTime(0L);
            newScoreTable.setAttitudeScore(0f);
            newScoreTable.setPaperScore(0f);
            newScoreTable.setIsCommitted(0);
            newScoreTable.setCorrectFlag(0);
            newScoreTable.setRank(0);
            newScoreTable.setEnabled(true);
            insert(newScoreTable);
        }

    }
}
