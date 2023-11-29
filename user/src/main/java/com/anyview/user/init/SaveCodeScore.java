package com.anyview.user.init;

import com.anyview.dao.ScoreTableDao;
import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.ScoreTable;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.service.ScoreTableService;
import com.anyview.user.utils.ApplicationHelper;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author hjq
 * @date 2023/11/29 0:02
 */
public class SaveCodeScore extends ScoreInit {
    private List<Long> schemeIds;

    private List<CourseArrangeAndScheme> list;

    private List<ClassAndStudent> classAndStudents;

    /**
     * 编程题每个作业表有一个对应的scoreTable
     */
    @Override
    public void run() {
        Date currentTime = new Date();
        ScoreTableService scoreTableService =BeanProvider.scoreTableService;
        //过滤不是编程题的作业表
        //过滤非历史时期作业表
        //收集作业表id
        schemeIds = list.stream()
                .filter(courseArrangeAndScheme -> BeanProvider.schemeService.find(courseArrangeAndScheme.getSchemeId()).getQuestionType() == 1)
                .filter(courseArrangeAndScheme -> !BeanProvider.courseArrangeService.find(courseArrangeAndScheme.getCourseArrangeId()).isPastTerm())
                .map(CourseArrangeAndScheme::getSchemeId)
                .collect(Collectors.toList());
        //遍历学生添加数据
        classAndStudents.forEach(classAndStudent -> {
            Long studentId = classAndStudent.getSid();
            Long classId = classAndStudent.getCid();
            //获取已经添加的scoreTable
            Map<String, Long> param = new HashMap<>(2);
            param.put(ScoreTableDao.PARAM_SID, studentId);
            param.put(ScoreTableDao.PARAM_CID, classId);
            //set的contain是O(1)
            Set<Long> existedSchemeIds = scoreTableService.findByParams(param).stream().map(ScoreTable::getVid).collect(Collectors.toSet());
            schemeIds.forEach(schemeId ->{
                if (!existedSchemeIds.contains(schemeId)){
                    ScoreTable scoreTable = new ScoreTable(studentId, schemeId, classId,
                            0f, 0f, 0f, 0, 0, 0L, 0, null, currentTime, null,
                            currentTime, true);
                    Integer practiceProportion = scoreTableService.findPracticeProportion(schemeId, classId);
                    Integer processProportion = scoreTableService.findProcessProportion(schemeId, classId);
                    scoreTable.setPracticeProportion(practiceProportion == null ? 0 : practiceProportion);
                    scoreTable.setProcessProportion(processProportion == null ? 30 : processProportion);
                    scoreTableService.insert(scoreTable);
                }
            });
        });


    }

    @Override
    public void reloadOneStudentScore(Long studentId) {
        list = BeanProvider.courseArrangeAndSchemeService.findByStudentId(studentId);
        if (!list.isEmpty()) {
            classAndStudents = BeanProvider.classAndStudentService.findByStudentId(studentId);
        } else {
            classAndStudents = Collections.emptyList();
        }
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(this);
    }

    @Override
    public void reloadOneClassScore(Long classId) {
        list = BeanProvider.courseArrangeAndSchemeService.findByClassId(classId);
        if (!list.isEmpty()){
            classAndStudents = BeanProvider.classAndStudentService.findByClassId(classId);
        }else {
            classAndStudents = Collections.emptyList();
        }
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(this);
    }
}
