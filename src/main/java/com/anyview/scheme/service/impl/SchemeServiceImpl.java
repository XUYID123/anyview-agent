package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionEnum;
import com.anyview.dao.*;
import com.anyview.dto.FileDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.*;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.SchemeXMLUtil;
import com.github.pagehelper.PageInfo;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author author fzw
 */
@Service
@Transactional
public class SchemeServiceImpl extends BaseServiceImpl<Long, Scheme> implements SchemeService {

    @Resource
    private SchemeDao schemeDao;
    @Resource
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;
    @Resource
    private ExerciseDao exerciseDao;
    @Resource
    private CourseArrangeDao courseArrangeDao;
    @Resource
    private ExerciseService exerciseService;
    @Resource
    private QuestionService questionService;
    @Resource
    private LabQuestionService labQuestionService;
    @Resource
    private LabExerciseDao labExerciseDao;
    @Resource
    private CodeContentDao codeContentDao;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schemeDao;
    }


    @Override
    public List<Scheme> listSchemesOfHomeWorkByStudentId(Long studentId) {
        List<CourseArrange> courseArranges = courseArrangeDao.listCourseArrangeByStudentId(studentId);
        //获取codeScheme和labScheme
        List<Scheme> schemes = schemeDao.findCodeSchemesOfHomeworkByStudentId(studentId);
        schemes.addAll(schemeDao.findLabSchemesOfHomeworkByStudentId(studentId));

        return schemes.stream().filter(scheme -> {
            //遍历该学生所处班级的所有课程安排，若有对应的作业表且在本学期的则不过滤且赋值该作业表的完成题目数，否则过滤掉
            for (CourseArrange courseArrange : courseArranges) {
                Long schemeId = scheme.getId();
                if (courseArrange.isThisTerm() && courseArrange.getSchemeId().equals(schemeId)) {
                    if (QuestionEnum.questionKind.CODE_QUESTION.getValue().equals(scheme.getQuestionType())) {
                        //通过的题目数量
                        scheme.setPassNum(exerciseDao.countPassExerciseNum(schemeId, studentId, scheme.getClassId()));
                        //该作业表是否有新评语,即评语数量
                        scheme.setNewCommentNum(exerciseDao.countNewCommentByVs(schemeId, studentId));
                    } else {
                        scheme.setNewCommentNum(labExerciseDao.countNewCommentByVs(schemeId, studentId));
                    }
                    return true;
                }
            }
            return false;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Scheme> findByIds(List<Long> schemeIds) {
        HashMap<String, Object> map = new HashMap<>(1);
        map.put("ids", schemeIds);
        return schemeDao.findByParams(map);
    }

    @Override
    public List<Scheme> findByClassId(Long classId) {
        return schemeDao.findByClassId(classId);
    }

    @Override
    public List<Scheme> findByCourseArrangeId(Long courseArrangeId) {
        return schemeDao.findSchemesOfHomeworkByCourseArrangeId(courseArrangeId);
    }

    @Override
    public List<Scheme> findByParams(Map<String, Object> params) {
        return schemeDao.findByParams(params);
    }

    @Override
    public JSONObject getCodeExercise(Long exerciseId) throws DocumentException {
        JSONObject jsonObject = new JSONObject();
        Exercise exercise = exerciseService.find(exerciseId);
        // 如果没有删除
        if (exercise.getEnabled()) {
            //获取题目答案
            Question question = questionService.find(exercise.getPid());
            //配置响应
            jsonObject.put("questionFullName", "第" + question.getChapter() + "章-" + question.getName());
            jsonObject.put("doc", question.getSubject());
            jsonObject.put("language", question.getLanguage());
            // 如果该学生做过了这道题目 , 取学生做出来的答案 , 否则 , 取这道题目初始的答案模板
            if (exercise.getContent() == null) {
                //从题目模板中获取
                String studentAnswer = question.getStuAnswer().replaceAll("[\\w\\W]*####AV_DisplayArea_BEGIN:?\\d*-*\n?", "");
                studentAnswer = studentAnswer.replaceAll("\n?####AV_DisplayArea_END[\\w\\W]*", "");
                //保存到数据库
                jsonObject.put("stuCode", studentAnswer);
            } else {
                jsonObject.put("stuCode", SchemeXMLUtil.exerciseContent(exercise.getContent()));
            }
        }
        return jsonObject;
    }

    @Override
    public JSONObject getLabExercise(Long exerciseId) throws DocumentException {
        JSONObject jsonObject = new JSONObject();
        LabExercise exercise = labExerciseDao.find(exerciseId);
        // 如果没有删除
        if (exercise != null) {
            //获取题目答案
            LabQuestionDto question = labQuestionService.findLabQuestionDto(exercise.getQuestionId());
            //配置响应
            jsonObject.put("questionFullName", "第" + question.getChapter() + "章-" + question.getName());
            jsonObject.put("subject", question.getSubject());
            jsonObject.put("beforeClass",question.getBeforeClass());
            jsonObject.put("onClass",question.getOnClass());
            jsonObject.put("afterClass",question.getAfterClass());
            jsonObject.put("language", question.getLanguage());
            // 如果该学生做过了这道题目 , 取学生做出来的答案 , 否则 , 取这道题目初始的答案模板
            List<CodeContent> codeContents = codeContentDao.queryAllCodeContentByLabExerciseId(exerciseId);
            if (codeContents == null || codeContents.size() == 0) {
                //从题目模板中获取
                // TODO: python是否有实验题
//                String studentAnswer = question.getQuestionContent().replaceAll("[\\w\\W]*####AV_DisplayArea_BEGIN:?\\d*-*\n?", "");
//                studentAnswer = studentAnswer.replaceAll("\n?####AV_DisplayArea_END[\\w\\W]*", "");
                //保存到数据库
                List<FileDto> files = question.getFiles();
                files.forEach(e -> {
                    if (e.getFilename().endsWith(".o")) {
                        e.setFileValue("");
                    }
                });
                jsonObject.put("stuCode", files);
            } else {
                List<FileDto> list = new ArrayList<>();
                for (CodeContent c : codeContents) {
                    FileDto fileDto = new FileDto(c.getFileName(), new Date(), SchemeXMLUtil.exerciseContent(c.getEContent()));
                    if (fileDto.getFilename().endsWith(".o")) {
                        fileDto.setFileValue("");
                    }
                    list.add(fileDto);
                }
                jsonObject.put("stuCode", list);
            }
        }
        return jsonObject;
    }


    @Override
    public Long deleteAll(List<Long> longs) {
        return super.deleteAll(longs);
    }

    @Override
    public void checkBeforeDelete(Long pk) {
        if (courseArrangeAndSchemeService.findBySchemeId(pk).size() > 0) {
            throw new RuntimeException("请先删除与" + find(pk).getName() + "的所有课程编排！");
        }
    }

    @Override
    public PageInfo<Scheme> findByPage(
            Integer pageNumber,
            Integer pageSize,
            Map<String, Object> params
    ) {
        PageInfo<Scheme> schemePageInfo = super.findByPage(pageNumber, pageSize, params);
        List<Scheme> schemeList = schemePageInfo.getList();
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        if (userInfo.isSchoolManager()) {
            //校级管理员可以管理自己的以及本校教师的类型为作业题的作业表，对于其他可见的作业表，则显示查看
            schemeList.forEach(scheme -> scheme.setManageable(Objects.equals(scheme.getIdOfCreatedBy(), userInfo.getId())
                    || Objects.equals(scheme.getRoleIdOfCreatedBy(), EnumConstants.authorityEnum.teacher.getValue())));
        } else if (userInfo.isTeacher()) {
            schemeList.forEach(scheme -> scheme.setManageable(Objects.equals(scheme.getIdOfCreatedBy(), userInfo.getId())));
        } else if (userInfo.isSuperManager()) {
            //超级管理员可以管理类型为作业题的任何作业表
            schemeList.forEach(scheme -> scheme.setManageable(true));
        }
        return schemePageInfo;
    }
}
