package com.anyview.exam.service.Impl;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.StudentDao;
import com.anyview.dto.StudentExercise;
import com.anyview.entity.ScoreTable;
import com.anyview.entity.Student;
import com.anyview.exam.service.ScoreTableService;
import com.anyview.exam.service.StudentService;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/6
 */
@Service
public class StudentServiceImpl extends BaseServiceImpl<Long, Student> implements StudentService {

    @Resource
    private StudentDao studentDao;

    @Autowired
    private ScoreTableService scoreTableService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = studentDao;
    }

    @Override
    public List<Student> findByClassId(Long classId) {
        return studentDao.findByClassId(classId);
    }

    /**
     * 通过学生id查询所有的班级id
     * @param sId 学生id
     * @return
     */
    @Override
    public List<Long> findClassBySid(Long sId) {
        return studentDao.findClassBySid(sId);
    }

    /**
     * 通过学生id查询该生当前学期所在班级的班级id
     * @param sId 学生id
     * @return
     */
    @Override
    public List<Long> findCurrentClassBySid(Long sId) {
        return studentDao.findCurrentClassBySid(sId, AnyviewSystemUtil.getThisTerm());
    }

    @Override
    public List<StudentExercise> findStudentExercisesByClassId(Long classId, Long VID) {
        List<StudentExercise> studentExercises = studentDao.findStudentExercisesByClassId(classId);
        studentExercises.forEach(e -> {
            ScoreTable scoreTable = scoreTableService.findBySVC(e.getId(), VID, classId);
            if(scoreTable != null){
                if (scoreTable.getIsCommitted() == 1) {
                    // 已提交
                    e.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.submit.getValue());
                } else {
                    if(e.getLoginStatus() == 0){
                        // 测验进行中离线（掉线）
                        e.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.offLine.getValue());
                    } else {
                        // 进行中
                        e.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.starting.getValue());
                    }
                }
            } else {
                if (e.getLoginStatus() == null) {
                    e.setLoginStatus(0);
                }
                if(e.getLoginStatus() == 0){
                    // 离线（缺考离线）
                    e.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.offLine.getValue());
                } else {
                    // 缺考
                    e.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.absent.getValue());
                }
            }
        });
        return studentExercises;
    }
}
