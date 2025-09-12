package com.anyview.exam.service.Impl;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.*;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.service.*;
import com.anyview.exam.util.Base64Util;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.IterableUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.OutputStream;
import java.util.*;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 练习-service
 * 主要用来写学生端的操作
 *
 * @author Makonike
 * @date 2021-11-21 11:19
 **/
@Service
@Slf4j
public class PracticeExerciseServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeExerciseService {

    @Resource
    private PracticeExerciseDao practiceExerciseDao;

    @Resource
    private ClassService classService;

    @Resource
    private PracticeDao practiceDao;

    @Resource
    private PracticeQuestionService practiceQuestionService;

    @Resource
    private PracticeExerciseScoreDao practiceExerciseScoreDao;

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private LabScoreDao labScoreDao;

    @Resource
    private LabExerciseDao labExerciseDao;

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Resource
    private LabPracticeContentDao labPracticeContentDao;

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    @Resource
    private OptionSelectDao optionSelectDao;

    @Resource
    private FileService fileService;

    @Resource
    private FileExerciseAttachmentDao fileExerciseAttachmentDao;

    @Resource
    private FileInformationDao fileInformationDao;

    @Resource
    private SchemeService schemeService;

    @Resource
    private LabSchemePracticeQuestionFinishTimeDao labSchemePracticeQuestionFinishTimeDao;

    @Resource
    private DetectionService detectionService;

    @Resource(name = "detectionExecutor")
    private ThreadPoolExecutor detectionExecutor;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceExerciseDao;
    }

    /**
     * 学生查找自己的所有练习，可筛选课程和各种字段排序
     * <br/> ==========关于参数 <br/>
     * studentId 学生id 必选  <br/>
     * courseArrangeId 课程编排id 可选  <br/>
     *
     * @param pageable 分页数据  <br/>
     *                 ==========以下为可排序字段 <br/>
     *                 name 练习名  <br/>
     *                 questionNumber 所含问题  <br/>
     *                 submitNumber 提交人数  <br/>
     *                 beginTime 开始时间  <br/>
     *                 finishTime 截至时间  <br/>
     *                 status 状态 0-进行中 1-未进行 2-已结束  <br/>
     * @return 学生自己的所有练习
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        return super.findByPage(pageable);
    }

    @Override
    public PageInfo<?> findStudentPracticeList(AnyviewPageable pageable) {
        PageInfo<Practice> pageInfo = findByPage(pageable);
        List<StudentPracticeListDto> practiceListDtoList = new ArrayList<>(pageInfo.getList().size());
        Long id = ExamApplicationHelper.getCurrentUserInfo().getId();
        for (Practice practice : pageInfo.getList()) {
            AtomicInteger completeNum = new AtomicInteger();
            StudentPracticeListDto practiceListDto = new StudentPracticeListDto();
            // set practice
            practiceListDto.setPractice(practice);
            // 学生题目总分
            practiceListDto.setPointSum(0);
            List<PracticeContent> practiceContents = practiceContentDao.selectByPracticeId(practice.getId());
            // 获取练习总分
            practiceContents.forEach(e -> {
                practiceListDto.setPointSum(e.getPoint() + practiceListDto.getPointSum());
                PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeContentId(id, e.getId());
                if (pqe != null && pqe.getExerciseContent() != null) {
                    if (!PracticeEnum.EMPTY_EXERCISE_CONTENT.equals(pqe.getExerciseContent()) && !PracticeEnum.EMPTY_OPTION_CONTENT.equals(pqe.getExerciseContent())) {
                        completeNum.getAndIncrement();
                    }
                }
            });
            // 获取学生总分
            PracticeExerciseScore score = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practice.getId(), id);
            Integer stuScore = score != null ? score.getScore() : 0;
            practiceListDto.setStudentPoint(stuScore);
            practiceListDto.setIsSubmit(score != null ? score.getIsSubmit() : 0);
            practiceListDto.setCompleteNum(completeNum.get());
            practiceListDtoList.add(practiceListDto);
        }
        return new AnyviewPageInfo<>(practiceListDtoList);
    }

    private List<Practice> findPracticeListByParams(Map<String, Object> params) {
        List<Practice> practices = practiceDao.findByParams(params);
        if (practices.size() == 0) {
            return practices;
        }
        practices.forEach(e -> {
            e.setClassEntities(classService.getByPracticeId(e.getId()));
        });
        return practices;
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId) {
        log.info("学生:'{}'提交练习答案:'{}'", studentId, practiceId);
        Date currentTime = new Date();
        Map<String, Object> map = new HashMap<>(1);
        // TODO: 这里应该限制学生提交能搜索的练习范围
        map.put("id", practiceId);
        List<Practice> practices = findPracticeListByParams(map);
        if (practices.size() == 0) {
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        Practice practice = practices.get(0);
        // 未开始
        if (PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())) {
            return ResultDto.buildSimpleErrorMessage("练习未开始！");
        }
        // 已结束
        if (practice.getFinishTime().before(currentTime) || PracticeEnum.PracticeStatusEnum.end.getValue().equals(practice.getStatus())) {
            return ResultDto.buildSimpleErrorMessage("练习已结束！");
        }


        PracticeExerciseScore exerciseScore = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, studentId);
        if (exerciseScore==null){
            try {
                exerciseScore = new PracticeExerciseScore(studentId,practiceId,true);
                practiceExerciseScoreDao.insert(exerciseScore);
            } catch (Exception e) {
                log.error("practice_exercise_score 表中不存在该学生数据");
                return ResultDto.buildSimpleErrorMessage("数据缺失 请查看日志");
            }

        }

        // 删除上一次的学生答案, 如果是第一次提交就自增提交人数
        List<PracticeQuestionExercise> old = getList(practiceId, studentId);
        Map<Long, Long> dir = new HashMap<>(old.size());
        old.forEach(e -> {
            dir.put(e.getPracticeContentId(), e.getId());
        });
        // 设置
        practiceQuestionExercises.forEach(e -> {
            e.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
            e.setScore(0);
            e.setSubmitTime(currentTime);
            e.setId(dir.get(e.getPracticeContentId()));
            if (e.getExerciseContent() == null) {
                e.setExerciseContent("");
            }
            practiceExerciseDao.updatePracticeExercise(e);
        });

        if (old.get(0).getSubmitTime() == null) {
            practiceDao.increSubmitNumber(practiceId);

            practiceExerciseScoreDao.signSubmit(exerciseScore.getId());
        }
        // 自增提交次数以及修改最后提交时间
        exerciseScore.setSubmitTime(new Date());
        exerciseScore.setUpdatedDate(new Date());
        practiceExerciseScoreDao.increSubmitNumber(exerciseScore);

        return ResultDto.buildSuccessMessage("提交成功！");
    }

    @Override
    public List<PracticeQuestionExercise> getList(Long practiceId, Long studentId) {
        List<PracticeQuestionExercise> pqes = practiceExerciseDao.selectList(practiceId, studentId);
        if (pqes == null) {
            pqes = new ArrayList<>();
        }
        PracticeQuestionInfo qs = practiceQuestionService.getById(practiceId, false);
        List<PracticeQuestionListDto> pql = qs.getPracticeQuestionList();
        if (pqes.size() == pql.size()) {
            for (PracticeQuestionExercise pqe : pqes) {
                pqe.setPracticeContent(practiceContentDao.findByPracticeContentId(pqe.getPracticeContentId()));
            }
        } else {
            // init
            pqes = initExercise(pqes, practiceId, studentId);
        }
        return pqes;
    }

    /**
     * 初始化学生的exercise
     *
     * @param practiceId 练习id
     * @param studentId  学生id
     * @return 学生练习exercise模板
     */
    private List<PracticeQuestionExercise> initExercise(List<PracticeQuestionExercise> pqes, Long practiceId, Long studentId) {
        List<Long> contentCollect = pqes.stream().map(PracticeQuestionExercise::getPracticeContentId).collect(Collectors.toList());
        List<PracticeQuestionExercise> list = new ArrayList<>();
        List<PracticeContent> contents = practiceContentDao.selectByPracticeId(practiceId);
        contents.forEach(e -> {
            // 已经有的就不重复初始化了
            if (!contentCollect.contains(e.getId())) {
                list.add(practiceQuestionService.initSingle(e, studentId));
            }
        });
        practiceExerciseDao.insertExercises(list);
        return list;
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, Error.class})
    public ResultDto<?> submitForLab(UserInfo user, PracticeQuestionExercise pqe) {
        log.info("学生:'{}'提交实验练习题答案:'{}'提交练习题内容:'{}'", user.getId(), pqe.getPracticeQuestionId(),pqe.getExerciseContent());
        boolean isSelect = false;
        int score = 0;
        Date currentTime = new Date();
        // 获取练习答案
        LabExercise labExercise = labExerciseDao.findByPracticeQuestionAndStudentId(pqe.getPracticeQuestionId(), user.getId());
        // 获取相关练习题题目信息
        Integer type = practiceQuestionDao.findType(pqe.getPracticeQuestionId());
        if (labExercise == null || type == null) {
            return ResultDto.buildSimpleErrorMessage("提交失败，请联系教师或管理员！");
        }
        PracticeQuestionExercise old = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), pqe.getPracticeQuestionId());

        // 冗余的懒加载，用于防止一些特殊情况
        // 比如新添加进班级的学生没有初始化该练习...
        if (old == null) {
            old = initLabPracticeExercise(pqe.getPracticeQuestionId(), user);
        }
        if (old.getSubmitTime() != null) {
            return ResultDto.buildSimpleErrorMessage("您已提交过本题答案，不可重复提交！");
        }
        LabSchemePracticeQuestionFinishTime finishTime = labSchemePracticeQuestionFinishTimeDao.findBySchemeIdAndPracticeQuestionId(labExercise.getSchemeId(), pqe.getPracticeQuestionId());
        // 检验截止时间, 如果设置了有截止时间，则不允许提交
        if (finishTime != null && finishTime.getFinishTime() != null && finishTime.getFinishTime().before(new Date())) {
            return ResultDto.buildSimpleErrorMessage("本题答题时间已截止，提交失败！");
        }
        // 如果是选择题则只允许提交一次，且提交后自动判分
        if (QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue().equals(type) || QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue().equals(type)) {
            // 查看是否已存在，存在提交记录就直接返回
            isSelect = true;
        }
        // 校验提交有效性
        if (!isValidSubmit(pqe, isSelect)) {
            return ResultDto.buildSimpleErrorMessage("请确保至少输入了一个非空格字符 or 上传了一张图片 or 上传了一个视频 or 上传了一个附件");
        }
        //代码检测
        Long id = old.getId();
        //题目类型为5并且不是暂存
        if (type == 5&& !pqe.getIsTempSaved()) {
            detectionExecutor.execute(() -> {
                //答案合理性检验，后面可能要优化
                Boolean b = detectionService.isValidDetection(pqe);
                //合理
                if (b) {
                    detectionService.detectPracticeQuestion(pqe, id);
                }
            });
        }
        if (isSelect && !pqe.getIsTempSaved()) {
            // 自动判分
            score = autoEvaluate(pqe);
        }
        // get lab score
        LabScore labScore = labScoreDao.findByLabExerciseIdAndStudentId(labExercise.getId(), user.getId());

        // 提交的时候进行懒加载
        if (labScore == null) {
            labScore = new LabScore();
            labScore.init(labExercise.getId(), user.getId());
            labScoreDao.insert(labScore);
        }
        // 自增提交次数以及修改最后提交时间
        if (!pqe.getIsTempSaved()) {
            labScore.setSubmitTime(new Date());
            pqe.setSubmitTime(currentTime);
        }
        labScore.setUpdateTime(new Date());
        labScore.setUpdatePersonId(user.getId());
        // TODO: 为什么权限id用Long？
        labScore.setUpdatePersonRoleId(user.getRoleId().intValue());
        labScore.setPracticeScore(labScore.getPracticeScore() + score);
        labScore.setSubmitNumber(labScore.getSubmitNumber()+1);
        labScoreDao.update(labScore);
        pqe.setId(old.getId());
        pqe.setStudentId(user.getId());
        pqe.setIsCorrect(isSelect ? PracticeEnum.ExerciseCorrectEnum.correct.getValue() : PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
        pqe.setScore(score);
        // 默认空内容
        if (pqe.getExerciseContent() == null) {
            pqe.setExerciseContent("");
        }
        practiceExerciseDao.updatePracticeExercise(pqe);
        // 返回标准答案
        if (!pqe.getIsTempSaved()) {
            Map<String, Object> params = Collections.singletonMap("practiceQuestionId", pqe.getPracticeQuestionId());
            List<PracticeQuestionSolution> practiceQuestionSolutions = practiceQuestionSolutionDao.findByParams(params);
            if (IterableUtils.isEmpty(practiceQuestionSolutions)) {
                return ResultDto.buildSuccessData(new PracticeQuestionSolution());
            }
            //加密返回的选择题答案
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
            practiceQuestionSolution.setOptionSolutionJson(Base64Util.encode(practiceQuestionSolution.getOptionSolutionJson()));
            return ResultDto.buildSuccessData(practiceQuestionSolution);
        }
        return ResultDto.buildSuccessData("暂存成功！");
    }

    /**
     * 校验练习题提交有效性
     * @param pqe 练习题答案
     * @return 是否有效
     */
    private boolean isValidSubmit(PracticeQuestionExercise pqe, Boolean isSelect) {
        ObjectMapper objectMapper = new ObjectMapper();
        List<Boolean> studentSolutions = new ArrayList<>();
        if (isSelect) {
            // 获取学生答案
            try {
                if (pqe.getExerciseContent() != null && !"".equals(pqe.getExerciseContent())) {
                    // 将json string转为object
                    studentSolutions = objectMapper.readValue(pqe.getExerciseContent(), List.class);
                }
            } catch (JsonProcessingException ex) {
                log.warn(">> json格式转换obj失败！ > exerciseId:{} > optionSolutionJson:{}"
                        , pqe.getId()
                        , pqe.getExerciseContent());
            }
        }
        return  (studentSolutions.stream().filter(e->e.equals(true)).toArray().length > 0)
                || (!isSelect && pqe.getExerciseContent() != null && !"".equals(pqe.getExerciseContent()))
                || !IterableUtils.isEmpty(pqe.getFileWithExerciseAttachments());
    }

    @Override
    public ResultDto<?> getLabPracticeExercises(UserInfo user, Long labExerciseId) {
        Long qId = labExerciseDao.findQuestionIdByLabExerciseId(labExerciseId);
        UserInfo trueUser = ExamApplicationHelper.getCurrentUserInfo();
        boolean isTeacher = !EnumConstants.authorityEnum.student.getValue().equals(trueUser.getRoleId());
        List<LabPracticeContent> contents = labPracticeContentDao.findByLabQuestionId(qId);
        LabExercise labExercise = labExerciseDao.getExerciseByEid(labExerciseId);
        if (labExercise == null) {
            return ResultDto.buildSimpleErrorMessage("获取失败，练习题不存在");
        }
        List<LabSchemePracticeQuestionFinishTime> finishTimeList = labSchemePracticeQuestionFinishTimeDao.findBySchemeIdAndLabQuestionId(labExercise.getSchemeId(), labExercise.getQuestionId());
        Map<Long, Date> dateMap = finishTimeList.stream().collect(
                Collectors.toMap(LabSchemePracticeQuestionFinishTime::getPracticeQuestionId,
                        LabSchemePracticeQuestionFinishTime::getFinishTime));
        contents.forEach(e -> {
            PracticeQuestionListDto pql = new PracticeQuestionListDto();
            PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), e.getPracticeQuestionId());
            // 冗余的懒加载，一般情况下已经初始化完成了
            // 为了防止某些特殊情况
            if (pqe == null) {
                pqe = initLabPracticeExercise(e.getPracticeQuestionId(), user);
            }
            pqe.setIsTempSaved(pqe.getSubmitTime() == null);
            pqe.setExerciseContent(Base64Util.encode(pqe.getExerciseContent()));
            e.setPqe(pqe);
            e.setFinishTime(dateMap.getOrDefault(pqe.getPracticeQuestionId(), null));
            // 如果是已批改的，顺便将正确答案也一并返回
            if (isTeacher || PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(pqe.getIsCorrect()) || !pqe.getIsTempSaved()) {
                // 获取正确答案
                practiceQuestionService.addSolution(pql, e.getPracticeQuestionId());
            } else {
                // todo: 与前端商量
            }
            pql.setSolutionContent(Base64Util.encode(pql.getSolutionContent()));
            pql.setOptionSolutionJson(Base64Util.encode(JSON.toJSONString(pql.getOptionSolution())));
            e.setPqd(pql);
        });
        return ResultDto.buildSuccessData(contents);
    }

    @Override
    public ResultDto<?> getLabPracticeExercisesForOne(UserInfo user, Long questionId) {
        PracticeQuestionExercise exercise = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(user.getId(), questionId);
        // 内部鉴权, 判断学生是否有权限获取该exercise
        List<ClassEntity> classEntities = classService.findByStudentId(user.getId());
        List<Long> schemeIds = new ArrayList<>();
        for (ClassEntity classEntity : classEntities) {
            // 查找对应的题目表
            List<Scheme> schemes = schemeService.findByClassId(classEntity.getId());
            schemeIds.addAll(schemes.stream().map(Scheme::getId).collect(Collectors.toList()));
        }
        Integer check = labPracticeContentDao.checkIfHasQuestion(schemeIds, questionId);
        if (check == null || check == 0) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(), "无权限访问该练习题");
        }
        // 懒加载初始化
        if (exercise == null) {
            exercise = initLabPracticeExercise(questionId, user);
        }
        exercise.setIsTempSaved(exercise.getSubmitTime() == null);
        if (!exercise.getIsTempSaved()) {
            Map<String, Object> params = Collections.singletonMap("practiceQuestionId", exercise.getPracticeQuestionId());
            List<PracticeQuestionSolution> practiceQuestionSolutions = practiceQuestionSolutionDao.findByParams(params);
            if (!IterableUtils.isEmpty(practiceQuestionSolutions)) {
                //加密返回的题解
                PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
                practiceQuestionSolution.setSolutionContent(Base64Util.encode(practiceQuestionSolution.getSolutionContent()));
                practiceQuestionSolution.setOptionSolutionJson(Base64Util.encode(practiceQuestionSolution.getOptionSolutionJson()));
                exercise.setPracticeQuestionSolution(practiceQuestionSolution);
            } else {
                exercise.setPracticeQuestionSolution(new PracticeQuestionSolution());
            }
        }
        //加密学生答案
        exercise.setExerciseContent(Base64Util.encode(exercise.getExerciseContent()));
        return ResultDto.buildSuccessData(exercise);
    }

    /**
     * 初始化实验练习题
     *
     * @param pqId 练习题id
     * @param user 学生
     * @return 练习题答案
     */
    private PracticeQuestionExercise initLabPracticeExercise(Long pqId, UserInfo user) {
        PracticeQuestionExercise pqe = new PracticeQuestionExercise();
        Integer type = practiceQuestionDao.findType(pqId);
        if (pqe.isSelect(type)) {
            // 选择题初始化
            pqe.setExerciseContent(PracticeEnum.EMPTY_OPTION_CONTENT);
        } else {
            pqe.setExerciseContent(PracticeEnum.EMPTY_EXERCISE_CONTENT);
        }
        pqe.setPracticeQuestionId(pqId);
        pqe.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
        pqe.setSubmitTime(null);
        pqe.setScore(0);
        pqe.setStudentId(user.getId());
        practiceExerciseDao.insertExercise(pqe);
        return pqe;
    }

    @Override
    public ResultDto<List<LabPracticeContent>> getLabPracticeQuestions(UserInfo user, Long labQuestionId, Long schemeId) {
        List<LabPracticeContent> contents = labPracticeContentDao.findByLabQuestionId(labQuestionId);
        List<LabSchemePracticeQuestionFinishTime> finishTimeList = labSchemePracticeQuestionFinishTimeDao.findBySchemeIdAndLabQuestionId(schemeId, labQuestionId);
        Map<Long, Date> dateMap = finishTimeList.stream().collect(
                Collectors.toMap(LabSchemePracticeQuestionFinishTime::getPracticeQuestionId,
                        LabSchemePracticeQuestionFinishTime::getFinishTime));

        contents.forEach(e -> {
            PracticeQuestion pq = practiceQuestionDao.find(e.getPracticeQuestionId());
            if (pq != null) {
                // done: 为选择题添加选项
                if (!QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue().equals(pq.getType())) {
                    List<OptionSelect> os = optionSelectDao.findListByLabPracticeQuestionId(pq.getId());
                    pq.setOptionSelects(os);
                }
                e.setPq(pq);
                e.setFinishTime(dateMap.getOrDefault(pq.getId(), null));
            }
        });
        return ResultDto.buildSuccessData(contents);
    }

    @Override
    public Integer autoEvaluate(PracticeQuestionExercise pqe) {
        int score = 0;
        ObjectMapper objectMapper = new ObjectMapper();
        // 存储正确答案
        List<Boolean> solutions = null;
        // 获取学生答案
        List<Boolean> studentSolutions = null;
        try {
            if (pqe.getExerciseContent() != null && !"".equals(pqe.getExerciseContent())) {
                // 将json string转为object
                studentSolutions = objectMapper.readValue(pqe.getExerciseContent(), List.class);
            }
        } catch (JsonProcessingException ex) {
            log.warn(">> json格式转换obj失败！ > exerciseId:{} > optionSolutionJson:{}"
                    , pqe.getId()
                    , pqe.getExerciseContent());
        }
        // 获取答案
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", pqe.getPracticeQuestionId());
        List<PracticeQuestionSolution> practiceQuestionSolutions = practiceQuestionSolutionDao.findByParams(params);
        if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
            if (practiceQuestionSolution.getOptionSolutionJson() != null) {
                try {
                    solutions = objectMapper.readValue(practiceQuestionSolution.getOptionSolutionJson(), List.class);
                } catch (JsonProcessingException ex) {
                    log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionSolutionJson:{}"
                            , pqe.getPracticeQuestionId()
                            , practiceQuestionSolution.getOptionSolutionJson());
                }
            }
        }

        LabPracticeContent lpc = labPracticeContentDao.findByPracticeQuestionId(pqe.getPracticeQuestionId());
        if (lpc != null && studentSolutions != null && solutions !=null) {
            score = PracticeQuestionExercise.calculateScore(studentSolutions, solutions, lpc.getPoint().intValue());
        }
        return score;
    }



    @Override
    public ResultDto<PracticeExerciseScore> getScoreInfo(Long practiceId) {
        return ResultDto.buildSuccessData(practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, ExamApplicationHelper.getCurrentUserInfo().getId()));
    }

    @Override
    public ResultDto<?> getPracticeStatus(Long practiceId) {
        return ResultDto.buildSuccessData(practiceDao.findPracticeStatus(practiceId));
    }

    @Override
    public ResultDto<?> saveAttachmentForContent(Long exerciseId, MultipartFile file, UserInfo user) {
        PracticeQuestion pq = practiceQuestionDao.findByExerciseId(exerciseId);
        UploadArchiveDto ua;
        if (pq == null || pq.getType() == null) {
            return ResultDto.buildSimpleErrorMessage("题目不存在！");
        }
        List<Integer> limitType = new ArrayList<>();
        limitType.add(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
        if (!checkExerciseType(pq.getType(), limitType)) {
            return ResultDto.buildSimpleErrorMessage("只能为解答题添加附件！");
        }
        // 保证该题可以添加附件
        if (SchemeEnum.EnabledSubmitArchiveEnum.no.getValue().equals(pq.getCanSubmitArchive())) {
            return ResultDto.buildSimpleErrorMessage("本题无法上传附件");
        }
        // 保证只能添加一个附件
        if (fileExerciseAttachmentDao.searchArchiveByExerciseId(exerciseId).size() > 0) {
            return ResultDto.buildSimpleErrorMessage("只能添加一个附件！");
        }
        try {
            ua = fileService.saveFile(file, null, SchemeEnum.LimitFileTypeEnum.archive.getValue());
            fileExerciseAttachmentDao.insertWithPracticeExerciseId(ua.getFileInfoId(), exerciseId);
        } catch (Exception e) {
            log.error(e.getMessage());
            return ResultDto.buildSimpleErrorMessage(e.getMessage());
        }
        return ResultDto.buildSuccessData(ua);
    }

    @Override
    public void readFile(String time, String fileName, OutputStream outputStream) {
        fileService.readFile(time, fileName, outputStream);
    }

    @Override
    public ResultDto<?> getArchiveForPractice(Long practiceId, UserInfo userInfo) {
        List<FileWithExerciseAttachment> files = new ArrayList<>();
        List<PracticeQuestionExercise> pqes = practiceExerciseDao.findForTypeForPracticeIdForStudentId(
                QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue(),
                practiceId, userInfo.getId());
        if (pqes != null && pqes.size() != 0) {
            pqes.forEach(e -> {
                FileWithExerciseAttachment f = new FileWithExerciseAttachment();
                f.setExerciseId(e.getId());
                f.setFileInfos(fileExerciseAttachmentDao.searchArchiveByExerciseId(e.getId()));
                files.add(f);
            });
        }
        return ResultDto.buildSuccessData(files);
    }

    @Override
    public ResultDto<?> getArchiveForExercise(Long exerciseId, UserInfo userInfo) {
        FileWithExerciseAttachment f = new FileWithExerciseAttachment();

        // 排除没有pqe的情况
        Integer type = practiceExerciseDao.findTypeByExerciseId(exerciseId);
        if (type == null) {
            return ResultDto.buildSuccessData(f);
        }
        // 校验权限和类型
        List<Integer> typeLimit = new ArrayList<>();
        typeLimit.add(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
        if (!checkExerciseAuth(exerciseId, userInfo)) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(), ResultCodeEnum.NOT_PERMISSION.getMessage());
        }
        f.setExerciseId(exerciseId);
        if (!checkExerciseType(type, typeLimit)) {
            f.setFileInfos(new ArrayList<>());
            return ResultDto.buildSuccessData(f);
        }
        f.setFileInfos(fileExerciseAttachmentDao.searchArchiveByExerciseId(exerciseId));

        return ResultDto.buildSuccessData(f);
    }

    @Override
    public ResultDto<?> deleteArchive(String time, String fileName) {
        // TODO: 需要校验权限
        FileInformation fileInfo = fileInformationDao.findByRealityName(fileName);
        if (fileInfo == null) {
            return ResultDto.buildSimpleErrorMessage("文件不存在！");
        }
        fileService.deleteFile(time, fileName);
        // 删除联系
        fileExerciseAttachmentDao.deleteByFileInfoId(fileInfo.getId());
        // 永远响应成功
        return ResultDto.buildSuccessMessage("删除成功！");
    }

    private boolean checkExerciseType(Integer type, List<Integer> limitType) {
        return limitType.contains(type);
    }

    /**
     * 判断是否有资格获取该附件信息
     * DONE： 将来题目唯一时会用到
     *
     * @param exerciseId 练习答案id
     * @return 是返回true，否返回false
     */
    private boolean checkExerciseAuth(Long exerciseId, UserInfo user) {
        PracticeQuestionExercise e = practiceExerciseDao.findExerciseById(exerciseId);
        // 如果是学生，就要看下是否对应
        if (user != null && EnumConstants.authorityEnum.student.getValue().equals(user.getId())) {
            return e != null && e.getStudentId().equals(user.getId());
        }
        return true;
    }

}
