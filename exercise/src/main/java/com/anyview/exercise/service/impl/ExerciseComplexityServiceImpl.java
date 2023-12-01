package com.anyview.exercise.service.impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.entity.Exercise;
import com.anyview.exercise.dao.ExerciseComplexityDao;
import com.anyview.exercise.entity.ExerciseComplexity;
import com.anyview.exercise.service.ExerciseComplexityService;
import com.anyview.exercise.util.XmlUtil;
import com.anyview.exercise.util.complexityCalculations.SoftwareComplexity;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

@Service
@Slf4j
public class ExerciseComplexityServiceImpl implements ExerciseComplexityService {

    @Resource
    private ExerciseDao exerciseDao;

    @Resource
    private ExerciseComplexityDao exerciseComplexityDao;

    @Override
    public void calculateComplexity(Long eid) {

        //避免重复消费
        if (Objects.nonNull(exerciseComplexityDao.findByEid(eid))){
            return;
        }

        Exercise exercise = exerciseDao.getExerciseContent(eid);
        String code = null;
        try {
            code = XmlUtil.exerciseContent(exercise.getFirstPastCode());
        } catch (DocumentException e) {
            log.error("学生代码xml解析失败：eid:{}", eid);
        }
        ExerciseComplexity ec = new ExerciseComplexity();
        ec.setCid(exercise.getCid());
        ec.setEid(exercise.getEid());
        ec.setSid(exercise.getSid());
        ec.setVid(exercise.getVid());
        ec.setPid(exercise.getPid());

        SoftwareComplexity softwareComplexity = null;
        //软件复杂度
        try {
            softwareComplexity = new SoftwareComplexity(code);
        } catch (Exception exception) {
            log.error("学生代码复杂度解析失败：eid:{} ,使用默认复杂度添加",eid);
            softwareComplexity = SoftwareComplexity.defaultComplexity();
        }
        ec.setCyclomaticComplexity(softwareComplexity.getCyclomaticComplexity());
        ec.setDataStructureComplexity(softwareComplexity.getDataStructureComplexity());
        ec.setHalsteadComplexity(softwareComplexity.getHalsteadComplexity());
        ec.setFaninFanoutComplexity(softwareComplexity.getFaninFanoutComplexity());
        ec.setNestedComplexity(softwareComplexity.getNestedComplexity());

        //TODO 空间和时间复杂度

        exerciseComplexityDao.insert(ec);
        log.info("学生代码复杂度解析完成：eid:{}",eid);

    }
}
