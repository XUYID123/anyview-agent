package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.PracticeEnum;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.constants.PracticeConstants;
import com.anyview.exam.service.ClassService;
import com.anyview.exam.service.FileService;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.OutputStream;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 练习-service
 * 主要用来写学生端的操作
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
    private PracticeExerciseScoreDao practiceExerciseScoreDao;

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private FileService fileService;

    @Resource
    private FileExerciseAttachmentDao fileExerciseAttachmentDao;

    @Resource
    private FileInformationDao fileInformationDao;

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceExerciseDao;
    }

    /**
     * 学生查找自己的所有练习，可筛选课程和各种字段排序
     *  <br/> ==========关于参数 <br/>
     * studentId 学生id 必选  <br/>
     * courseArrangeId 课程编排id 可选  <br/>
     * @param pageable 分页数据  <br/>
     * ==========以下为可排序字段 <br/>
     * name 练习名  <br/>
     * questionNumber 所含问题  <br/>
     * submitNumber 提交人数  <br/>
     * beginTime 开始时间  <br/>
     * finishTime 截至时间  <br/>
     * status 状态 0-进行中 1-未进行 2-已结束  <br/>
     * @return 学生自己的所有练习
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        return super.findByPage(pageable);
    }

    /**
     * 封装分页查询结果列表
     * @param pageable 分页数据
     * @return 分页查询结果
     */
    @Override
    public PageInfo<?> findStudentPracticeList(AnyviewPageable pageable){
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
                    if (!PracticeConstants.EMPTY_EXERCISE_CONTENT.equals(pqe.getExerciseContent()) && !PracticeConstants.EMPTY_OPTION_CONTENT.equals(pqe.getExerciseContent())) {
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

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId) {
        log.info("学生:'{}'提交练习答案:'{}'", studentId, practiceId);
        Date currentTime = new Date();
        Map<String, Object> map = new HashMap<>(1);
        // TODO: 这里应该限制学生提交能搜索的练习范围
        map.put("id", practiceId);
        List<Practice> practices = findPracticeListByParams(map);
        if(practices.size() == 0){
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        Practice practice = practices.get(0);
        // 未开始
        if(PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())){
            return ResultDto.buildSimpleErrorMessage("练习未开始!");
        }
        // 已结束
        if(practice.getFinishTime().before(currentTime) || PracticeEnum.PracticeStatusEnum.end.getValue().equals(practice.getStatus())){
            return ResultDto.buildSimpleErrorMessage("练习已结束!");
        }

        PracticeExerciseScore exerciseScore = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, studentId);
        // 删除上一次的学生答案, 如果是第一次提交就自增提交人数
        List<PracticeQuestionExercise> old = getList(practiceId, studentId);
        Map<Long, Long> dir = new HashMap<>(old.size());
        old.forEach(e -> {
            dir.put(e.getId(), e.getPracticeContentId());
        });
        // 设置
        practiceQuestionExercises.forEach(e -> {
            e.setStudentId(studentId);
            e.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
            e.setScore(0);
            e.setSubmitTime(currentTime);
            e.setId(dir.get(e.getPracticeContentId()));
            practiceExerciseDao.updatePracticeExercise(e);
        });

        if(old.get(0).getSubmitTime() == null){
            practiceDao.increSubmitNumber(practiceId);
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
        if (pqes != null && pqes.size() != 0) {
            for (PracticeQuestionExercise pqe : pqes) {
                pqe.setPracticeContent(practiceContentDao.findByPracticeContentId(pqe.getPracticeContentId()));
            }
        } else {
            // init
            pqes = initExercise(practiceId, studentId);
        }
        return pqes;
    }

    /**
     * 初始化学生的exercise
     * @param practiceId 练习id
     * @param studentId  学生id
     * @return 学生练习exercise模板
     */
    private List<PracticeQuestionExercise> initExercise(Long practiceId, Long studentId){
        ObjectMapper objectMapper = new ObjectMapper();
        List<PracticeQuestionExercise> list = new ArrayList<>();
        List<PracticeContent> contents = practiceContentDao.selectByPracticeId(practiceId);
        contents.forEach(e -> {
            PracticeQuestionExercise pqe = new PracticeQuestionExercise();
            Integer type = practiceQuestionDao.findType(e.getPracticeQuestionId());
            if (Integer.valueOf(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue()).equals(type)) {
                // 填空题初始化
                pqe.setExerciseContent(PracticeConstants.EMPTY_EXERCISE_CONTENT);
            } else {
                // 选择题初始化
                PracticeQuestion pq = practiceQuestionDao.find(e.getPracticeQuestionId());
                if(pq != null){
                    // 转换题干和选项 json为obj
                    try {
                        pq.setOptions(objectMapper.readValue(pq.getOptionsJson(), List.class));
                        pqe.setExerciseContent(objectMapper.writeValueAsString(new boolean[pq.getOptions().size()]));
                    } catch (JsonProcessingException ex) {
                        log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionJson:{}", e.getId(), pq.getOptionsJson());
                    }
                }
            }
            pqe.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.notCorrect.getValue());
            // 前端通过这个来判断状态 null-未提交 其他-已完成
            pqe.setSubmitTime(null);
            pqe.setPracticeContent(e);
            pqe.setPracticeContentId(e.getId());
            pqe.setScore(0);
            pqe.setStudentId(studentId);
            list.add(pqe);
        });
        practiceExerciseDao.insertExercise(list);
        return list;
    }

    private List<Practice> findPracticeListByParams(Map<String, Object> params){
        List<Practice> practices = practiceDao.findByParams(params);
        if(practices.size() == 0){
            return practices;
        }
        practices.forEach(e -> {
            e.setClassEntities(classService.getByPracticeId(e.getId()));
        });
        return practices;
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
    public ResultDto<?> saveAttachmentForContent(Long contentId, MultipartFile file, UserInfo user) {
        PracticeContent content = practiceContentDao.findByPracticeContentId(contentId);
        UploadArchiveDto ua;
        if (content == null) {
            return ResultDto.buildSimpleErrorMessage("题目不存在！");
        }
        if (!checkExerciseType(content.getPracticeQuestionId(), SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())) {
            return ResultDto.buildSimpleErrorMessage("只能为解答题添加附件！");
        }
        try {
            ua = fileService.saveFile(file, SchemeEnum.LimitFileTypeEnum.archive.getValue());
            fileExerciseAttachmentDao.insertWithContentId(ua.getFileInfoId(), contentId, user.getId());
        } catch (Exception e) {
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
                SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue(),
                practiceId, userInfo.getId());
        if (pqes != null && pqes.size() != 0) {
            pqes.forEach(e -> {
                FileWithExerciseAttachment f = new FileWithExerciseAttachment();
                f.setExerciseId(e.getId());
                f.setFileInfos(fileExerciseAttachmentDao.findForContentId(e.getPracticeContentId(), userInfo.getId()));
                files.add(f);
            });
        }
        return ResultDto.buildSuccessData(files);
    }

    @Override
    public ResultDto<?> getArchiveForExercise(Long contentId, UserInfo userInfo) {
        FileWithExerciseAttachment f = new FileWithExerciseAttachment();
        PracticeContent content = practiceContentDao.findByPracticeContentId(contentId);
        if (content == null) {
            return ResultDto.buildSuccessData(f);
        }
        // 排除没有pqe的情况
        PracticeQuestionExercise pqe = practiceExerciseDao.findTypeForContentIdAndStudentId(contentId, userInfo.getId());
        if (pqe == null) {
            return ResultDto.buildSuccessData(f);
        }
        // 校验权限和类型
        if (!checkExerciseAuth(contentId, userInfo.getId()) || !checkExerciseType(content.getPracticeQuestionId(),
                                              SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(), ResultCodeEnum.NOT_PERMISSION.getMessage());
        }
        f.setExerciseId(pqe.getId());
        f.setFileInfos(fileExerciseAttachmentDao.findForContentId(contentId, userInfo.getId()));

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

    /**
     * 检查练习题是否是限定类型
     * @param pqId 练习题id
     * @param type 限定类型
     * @return 正确返回true，否则返回false
     */
    private boolean checkExerciseType(Long pqId, Integer type){
        Integer type1 = practiceQuestionDao.findType(pqId);
        if (type1 != null) {
            return type.equals(type1);
        }
        return false;
    }

    /**
     * 判断是否有资格获取该附件信息
     * TODO： 将来题目唯一时会用到
     * @param exerciseId 练习答案id
     * @return 是返回true，否返回false
     */
    private boolean checkExerciseAuth(Long exerciseId){
        PracticeQuestionExercise e = practiceExerciseDao.findExerciseById(exerciseId);
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        // 如果是学生，就要看下是否对应
        if (user != null && !EnumConstants.authorityEnum.student.getValue().equals(user.getId())) {
            return e != null && e.getStudentId().equals(user.getId());
        }
        return true;
    }

    /**
     * 判断是否有资格获取该附件信息
     * @param contentId 练习答案id
     * @return 是返回true，否返回false
     */
    private boolean checkExerciseAuth(Long contentId, Long stuId){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        PracticeQuestionExercise pqe = practiceExerciseDao.findTypeForContentIdAndStudentId(contentId, stuId);
        // 如果是学生，就要看下是否对应
        if (!EnumConstants.authorityEnum.student.getValue().equals(user.getId())) {
            return pqe != null && pqe.getStudentId().equals(user.getId());
        }
        return true;
    }

}
