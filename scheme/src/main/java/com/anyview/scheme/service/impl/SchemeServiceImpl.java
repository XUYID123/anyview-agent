package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionEnum;
import com.anyview.dao.*;
import com.anyview.dto.FileDto;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.*;
import com.anyview.scheme.service.excel.labquestion.LabHtmlFileUtil;
import com.anyview.scheme.util.PublicUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.SchemeFileUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.SchemeXMLUtil;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sun.net.www.protocol.http.HttpCallerInfo;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author author fzw
 */
@Slf4j
@Service
@Transactional
public class SchemeServiceImpl extends BaseServiceImpl<Long, Scheme> implements SchemeService {

    @Resource
    private SchemeDao schemeDao;
    @Resource
    private SchemeAndSchoolDao schemeAndSchoolDao;
    @Resource
    private SchoolDao schoolDao;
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
    @Resource
    private PublicUtil publicUtil;
    @Resource
    private CompleteDao completeDao;
    @Resource
    private LabCompleteDao labCompleteDao;



    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schemeDao;
    }


    @Override
    public Scheme find(Long schemeId) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        Scheme scheme = super.find(schemeId);
        if (scheme.getPublicLevel().equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            //判断是否是教师，且不在该校内，则报错
            if (userInfo.isTeacher() || userInfo.isSchoolManager()) {
                String pattern = "(,)?" + userInfo.getSchoolId().toString() + "(,)?";
                if (!scheme.getSchoolIdsString().matches(pattern)) {
                    throw new RuntimeException("无权限获取该作业表");

                }
            }
        }
        String schoolIdsString = scheme.getSchoolIdsString();
        List<String> stringList = new LinkedList<>();
        if (schoolIdsString != null && !schoolIdsString.equals("")) {
            stringList = Arrays.asList(schoolIdsString.split(","));
        }
        List<Long> schoolIds = new ArrayList<>();
        for (String s : stringList) {
            schoolIds.add(Long.parseLong(s));
        }
        scheme.setSchoolIds(schoolIds);
        boolean isWritable = publicUtil.canWriter(scheme, scheme.getSchoolId());
        scheme.setIsWritable(isWritable);
        return scheme;
    }

    @Override
    public List<Scheme> listSchemesOfHomeWorkByStudentId(Long studentId) {
        List<CourseArrange> courseArranges = courseArrangeDao.listCourseArrangeByStudentId(studentId);
        //遍历所有课程编排，找出在该学期的作业表
        Set<Long> schemeIdsInThisTerm = new HashSet<>();
        for (CourseArrange courseArrange : courseArranges) {
            if (courseArrange.isThisTerm()) {
                schemeIdsInThisTerm.add(courseArrange.getSchemeId());
            }
        }
        //获取codeScheme和labScheme
        List<Scheme> schemes = schemeDao.findCodeSchemesOfHomeworkByStudentId(studentId);
        schemes.addAll(schemeDao.findLabSchemesOfHomeworkByStudentId(studentId));

        return schemes.stream().filter(scheme -> {
            //遍历该学生所处班级的所有课程安排，若有对应的作业表且在本学期的则不过滤且赋值该作业表的完成题目数，否则过滤掉
            Long schemeId = scheme.getId();
            if (schemeIdsInThisTerm.contains(schemeId)) {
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
    public Long insertScheme(Scheme scheme, List<Long> schoolIds) {
        //更新公开信息
        scheme.setPublicLevel(publicUtil.getRealPublicLevel(scheme.getPublicLevel(), schoolIds));
        Long insert = insert(scheme);
        //若部分公开 则添加作业表和大学的中间表关系
        if (Objects.requireNonNull(scheme.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            schemeAndSchoolDao.insertRelBetweenSchemeAndSchools(scheme.getId(), schoolIds);
        }
        //若本校公开 则添加作业表和大学的中间表关系
        if (Objects.requireNonNull(scheme.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            schemeAndSchoolDao.insertRelBetweenSchemeAndSchools(scheme.getId(), Collections.singletonList(scheme.getSchoolId()));
        }
        return insert;
    }

    @Override
    public Long updateScheme(Scheme scheme, List<Long> schoolIds) {
        //更新公开信息
        scheme.setPublicLevel(publicUtil.getRealPublicLevel(scheme.getPublicLevel(), schoolIds));
        Long update = update(scheme);
        //若保密或者完全公开 则删除作业表和大学的中间表关系
        if (Objects.requireNonNull(scheme.getPublicLevel()).equals(EnumConstants.publiclevelEnum.secrecy.getValue())) {
            schemeAndSchoolDao.deleteRelBetweenSchemeAndSchools(scheme.getId());
        }
        if (Objects.requireNonNull(scheme.getPublicLevel()).equals(EnumConstants.publiclevelEnum.openAll.getValue())) {
            schemeAndSchoolDao.deleteRelBetweenSchemeAndSchools(scheme.getId());
        }
        //若部分公开 则添加作业表和大学的中间表关系
        if (Objects.requireNonNull(scheme.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            schemeAndSchoolDao.deleteRelBetweenSchemeAndSchools(scheme.getId());
            schemeAndSchoolDao.insertRelBetweenSchemeAndSchools(scheme.getId(), schoolIds);
        }
        //若本校公开 则添加作业表和大学的中间表关系
        if (Objects.requireNonNull(scheme.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            schemeAndSchoolDao.deleteRelBetweenSchemeAndSchools(scheme.getId());
            schemeAndSchoolDao.insertRelBetweenSchemeAndSchools(scheme.getId(), Collections.singletonList(scheme.getSchoolId()));
        }
        return update;
    }


    @Override
    public JSONObject getCodeExercise(Long exerciseId) throws DocumentException {
        JSONObject jsonObject = new JSONObject();
        Exercise exercise = exerciseService.find(exerciseId);
        // 如果没有删除
        if (exercise.getEnabled()) {
            //获取题目
            Question question = questionService.find(exercise.getPid());
            //获取题目的代码补全
            List<Complete> completes = completeDao.findCompleteByPid(question.getId());

            //配置响应
            jsonObject.put("questionId", exercise.getPid());
            jsonObject.put("questionFullName", "第" + question.getChapter() + "章-" + question.getName());
            jsonObject.put("doc", question.getSubject());
            jsonObject.put("language", question.getLanguage());
            jsonObject.put("completes", completes);
            jsonObject.put("kind", question.getType());
            // 如果该学生做过了这道题目 , 取学生做出来的答案 , 否则 , 取这道题目初始的答案模板
            if (exercise.getContent() == null) {
                //从题目模板中获取，由于python类型答案右前缀后缀，这里去除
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
            //获取题目,并解析出练习题
            LabQuestionDto question = labQuestionService.findLabQuestionDto(exercise.getQuestionId());
            LabHtmlFileUtil.practiceQuestionLabelReplace(question);
            //获取代码补全
            List<LabComplete> labCompletes = labCompleteDao.findByLabQuestionId(question.getId());
            //配置响应
            jsonObject.put("questionId", exercise.getQuestionId());
            jsonObject.put("questionFullName", "第" + question.getChapter() + "章-" + question.getName());
            jsonObject.put("subject", question.getSubject());
            jsonObject.put("beforeClass", question.getBeforeClass());
            jsonObject.put("onClass", question.getOnClass());
            jsonObject.put("afterClass", question.getAfterClass());
            jsonObject.put("language", question.getLanguage());
            jsonObject.put("completes", labCompletes);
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
                    String path = c.getPath();
                    String fileName = SchemeFileUtil.getNameByPath(path);
                    FileDto fileDto = new FileDto(fileName, new Date(), SchemeXMLUtil.exerciseContent(c.getEContent()));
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
        //判断这个角色是否的写
        schemeList.forEach(scheme -> scheme.setIsWritable(publicUtil.canWriter(scheme, scheme.getSchoolId())));
        if (userInfo.isStudent()) {
            //这里，判断是否是学生，如果，
            log.warn("用户:{}，职位:{}，由于不是老师或管理员，无法获取作业表", userInfo.getName(), userInfo.getRoleId());
            throw new RuntimeException("无法获取角色，或者角色是学生");
        }
        return schemePageInfo;
    }


}
