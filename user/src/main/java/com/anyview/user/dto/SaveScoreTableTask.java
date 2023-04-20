package com.anyview.user.dto;

import com.anyview.dao.ScoreTableDao;
import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.ScoreTable;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.service.ScoreTableService;
import com.anyview.user.utils.ApplicationHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 初始化scoreTable的task
 *
 * @author hjq
 * @date 2023/4/3 18:33
 */
public class SaveScoreTableTask implements Runnable {

    private List<Long> VIDS;

    private List<ClassAndStudent> classAndStudents;


    /**
     * 异步初始化
     *
     * @param studentId 学生id
     */
    public void reloadOneStudentScoreTableByAsync(Long studentId) {
        classAndStudents=BeanProvider.classAndStudentService.findByStudentId(studentId);
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(this);
    }

    /**
     * 异步初始化
     *
     * @param classId 班级id
     */
    public void reloadOneClassScoreTableByAsync(Long classId) {
        classAndStudents = BeanProvider.classAndStudentService.findByClassId(classId);
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(this);
    }

    @Override
    public void run() {
        ScoreTableService scoreTableService =BeanProvider.scoreTableService;
        //初始化scoreTable
        classAndStudents.forEach(student -> {
            Long studentId = student.getSid();
            Long classId = student.getCid();
//            这学期这个班全部作业表
            VIDS = BeanProvider.courseArrangeAndSchemeService.findByClassId(classId).stream()
//                    过滤，保留当前学期作业表
                    .filter(courseArrangeAndScheme -> BeanProvider.courseArrangeService.find(courseArrangeAndScheme.getCourseArrangeId()).isThisTerm())
                    .map(CourseArrangeAndScheme::getSchemeId).collect(Collectors.toList());
            //学生在这个班已添加的scoreTable
            Map<String, Long> param = new HashMap<>(2);
            param.put(ScoreTableDao.PARAM_SID, studentId);
            param.put(ScoreTableDao.PARAM_CID, classId);
            List<Long> existedVids = scoreTableService.findByParams(param).stream().map(ScoreTable::getVid).collect(Collectors.toList());
//            需要添加的
            List<ScoreTable> needInsert =VIDS.stream().filter(id -> !existedVids.contains(id)).map(schemeId -> {
                Integer practiceProportion = scoreTableService.findPracticeProportion(schemeId, classId);
                Integer processProportion = scoreTableService.findProcessProportion(schemeId, classId);
                ScoreTable scoreTable = new ScoreTable();
                scoreTable.setPassNum(0);
                scoreTable.setCorrectFlag(0);
                scoreTable.setTotalTime(0L);
                scoreTable.setSid(studentId);
                scoreTable.setCid(classId);
                scoreTable.setVid(schemeId);
                scoreTable.setPracticeProportion(practiceProportion == null ? 0 : practiceProportion);
                scoreTable.setProcessProportion(processProportion == null ? 30 : processProportion);
                return scoreTable;
            }).collect(Collectors.toList());

            for (ScoreTable scoreTable : needInsert) {
                scoreTableService.insert(scoreTable);
            }
        });
    }
}
