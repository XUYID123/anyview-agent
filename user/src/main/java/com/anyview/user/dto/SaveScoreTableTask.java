package com.anyview.user.dto;

import com.anyview.dao.ScoreTableDao;
import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.ScoreTable;
import com.anyview.user.provider.BeanProvider;
import com.anyview.user.service.ClassAndStudentService;
import com.anyview.user.utils.ApplicationHelper;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 初始化scoreTable的task
 *
 * @author hjq
 * @date 2023/4/3 18:33
 */
public class SaveScoreTableTask implements Runnable {
    @Resource
    private ScoreTableDao scoreTableDao;

    @Resource
    private ClassAndStudentService classAndStudentService;

    private List<Long> VIDS;

    private List<ClassAndStudent> classAndStudents;


    /**
     * 异步初始化
     *
     * @param studentId 学生id
     */
    public void reloadOneStudentScoreTableByAsync(Long studentId) {
        classAndStudents = classAndStudentService.findByStudentId(studentId);
        SaveScoreTableTask task = new SaveScoreTableTask();
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
    }

    /**
     * 异步初始化
     *
     * @param classId 班级id
     */
    public void reloadOneClassScoreTableByAsync(Long classId) {
        classAndStudents = classAndStudentService.findByClassId(classId);
        SaveScoreTableTask task = new SaveScoreTableTask();
        ApplicationHelper.SCHEDULED_THREAD_POOL.execute(task);
    }

    @Override
    public void run() {
        //初始化scoreTable
        classAndStudents.forEach(student -> {
            Long studentId = student.getSid();
//            这学期全部作业表
            VIDS = BeanProvider.courseArrangeAndSchemeService.findByStudentId(studentId).stream()
//                    过滤，保留当前学期作业表
                    .filter(courseArrangeAndScheme -> BeanProvider.courseArrangeService.find(courseArrangeAndScheme.getCourseArrangeId()).isThisTerm())
                    .map(CourseArrangeAndScheme::getSchemeId).collect(Collectors.toList());
            //            已添加（包含以前学期的）
            HashMap<String, Long> param = new HashMap<>(2);
            param.put(ScoreTableDao.PARAM_SID, studentId);
            List<Long> existedVids = scoreTableDao.findByParams(param).stream().map(ScoreTable::getVid).collect(Collectors.toList());
//            需要添加的
            List<ScoreTable> needInsert = VIDS.stream().filter(id -> !existedVids.contains(id)).map(schemeId -> {
                Long classId = student.getCid();
                Integer practiceProportion = scoreTableDao.findPracticeProportion(schemeId, classId);
                Integer processProportion = scoreTableDao.findProcessProportion(schemeId, classId);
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

            if (needInsert.size() > 0) {
                scoreTableDao.insertAll(needInsert);
            }
        });
    }
}
