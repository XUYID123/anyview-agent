package com.anyview.exam.service.Impl;

import com.anyview.constants.*;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.dao.DelayEventDao;
import com.anyview.exam.dto.StuInfoAndContent;
import com.anyview.exam.dto.StuPracticeVisualDto;
import com.anyview.exam.service.*;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.exam.util.RedisUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.qrcode.CodeUtil;
import com.anyview.utils.qrcode.qrcodegen.QrCode;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import io.lettuce.core.RedisException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.util.Strings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author zxd
 * @date 2021-11-13 16:35
 **/
@Service
@Slf4j
public class PracticeServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeService {

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    @Resource
    private DelayEventDao delayEventDao;

    @Resource
    private PracticeDao practiceDao;

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private PracticeExerciseDao practiceExerciseDao;

    @Resource
    private ClassService classService;

    @Resource
    private StudentDao studentDao;

    @Resource
    private PracticeExerciseScoreDao practiceExerciseScoreDao;

    @Resource
    private PracticeQuestionService practiceQuestionService;

    @Resource
    private CourseDao courseDao;

    @Resource
    private FileService fileService;

    @Resource
    private PracticeQrCodeDao practiceQrCodeDao;

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Resource
    private OptionSelectDao optionSelectDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceDao;
    }

    /**
     * 分页查找练习列表
     *
     * @param pageable 分页的东西,包装成一个对象
     * @return 分页的练习列表
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        PageInfo<Practice> practicePageInfo = super.findByPage(pageable);
        practicePageInfo.getList().forEach(e -> {
            e.setClassEntities(classService.getByPracticeId(e.getId()));
        });
        return practicePageInfo;
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> addPractice(Practice practice) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Date currentTime = new Date();

        practice.setUpdatedDate(currentTime);
        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());
        practice.setCreatedDate(currentTime);
        practice.setIdOfCreatedBy(user.getId());
        practice.setRoleIdOfCreatedBy(user.getRoleId());
        practice.setModifyTime(new Date());

        if (checkNameIsSimilar(practice, 0)) {
            return ResultDto.buildSimpleErrorMessage("该练习名已存在，请重新输入！");
        }
        if (practice.getPracticeContents() == null || practice.getPracticeContents().size() == 0) {
            return ResultDto.buildSimpleErrorMessage("请至少添加一道题目！");
        }
        // 防止恶意数据
        practice.setStatus(PracticeEnum.PracticeStatusEnum.notStarted.getValue());
        practice.setBeginTime(null);
        practice.setFinishTime(null);
        practice.setDuration(null);
        practice.setSubmitNumber(0);
        practice.setQuestionNumber(practice.getPracticeContents().size());

        Long insert = practiceDao.insert(practice);


        if (insert > 0) {
            // 插入班级联系
            practiceDao.insertPracticeClass(practice.getId(), practice.getClassIds());
            practice.getPracticeContents().forEach(e -> {
                e.setPracticeId(practice.getId());
                PracticeQuestion practiceQuestion = practiceQuestionDao.find(e.getPracticeQuestionId());
                // 获取题目所属题库id，如果题库id为空说明是立即添加的题目，不需要拷贝。
                // 如果题库id不为空，说明是题库中选题的，需要进行拷贝。拷贝逻辑里面需要将需要拷贝的练习题的题库id设置为空以后在insert
                if (practiceQuestion.getBankId() != null) {
                    // 先获取所有题目详情，复制拷贝一份，再插入
                    Long destId = practiceQuestionService.copy(e.getPracticeQuestionId());
                    e.setPracticeQuestionId(destId);
                } else {
                    practiceQuestionDao.insert(practiceQuestion);
                    // 获取答案
                    Map<String, Object> params = Collections.singletonMap("practiceQuestionId", practiceQuestion.getId());
                    List<PracticeQuestionSolution> list =  practiceQuestionSolutionDao.findByParams(params);
                    if (list != null && list.size() == 1) {
                        PracticeQuestionSolution pqs = list.get(0);
                        pqs.setPracticeQuestionId(practiceQuestion.getId());
                        pqs.setId(null);
                        practiceQuestionSolutionDao.insert(pqs);
                    }
                }
            });
            // 插入题目联系
            practiceContentDao.insert(practice.getPracticeContents());
            return ResultDto.buildSuccessData(practice.getId());
        }
        return ResultDto.buildSimpleErrorMessage("添加练习:'" + practice.getName() + "'失败！");
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> updatePractice(Practice practice) {
        Practice oldPractice = getOnePractice(practice.getId());
        boolean isFinished = false;
        if (oldPractice == null) {
            return ResultDto.buildSimpleErrorMessage("找不到该练习!");
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Date currentTime = new Date();
        practice.setUpdatedDate(currentTime);
        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());
        // 练习名查重
        if (!practice.getName().equals(oldPractice.getName())) {
            oldPractice.setName(practice.getName());
            if (checkNameIsSimilar(oldPractice, 1)) {
                return ResultDto.buildSimpleErrorMessage("该练习名已存在，请重新输入！");
            }
            Practice changeName = new Practice();
            changeName.setId(practice.getId());
            changeName.setName(practice.getName());
            changeName.setUpdatedDate(currentTime);
            changeName.setIdOfUpdatedBy(user.getId());
            changeName.setRoleIdOfUpdatedBy(user.getRoleId());
            changeName.setStatus(-1);
            practiceDao.update(changeName);
        }
        if (practice.getPracticeContents() == null || practice.getPracticeContents().size() == 0) {
            return ResultDto.buildSimpleErrorMessage("请至少添加一道题目！");
        }
        if (PracticeEnum.PracticeStatusEnum.end.getValue().equals(oldPractice.getStatus())) {
            isFinished = true;
        }
        if (PracticeEnum.PracticeStatusEnum.starting.getValue().equals(oldPractice.getStatus())) {
            log.info("已进行的练习:'{}'将被修改", practice.getId());
        }
        // 旧的题目id数组。用于判断是否需要新增
        List<Long> oldPracticeQuestionIds = new ArrayList<>();
        // 新的题目id数组.用于判断是否需要删除题目
        List<Long> newPracticeQuestionIds = new ArrayList<>();
        // 映射修改和删除
        Map<Long, PracticeContent> maybeNeedModifyMap = new HashMap<>(5);
        // 需要新增的题目
        List<PracticeContent> needAddList = new ArrayList<>();
        // 旧的班级
        List<Long> oldClassIds = new ArrayList<>();
        // 需要新增的班级
        List<Long> newClassIds = new ArrayList<>();
        List<PracticeContent> oldPracticeContents = practiceContentDao.selectByPracticeId(practice.getId());
        oldPracticeContents.forEach(e -> {
            oldPracticeQuestionIds.add(e.getPracticeQuestionId());
            maybeNeedModifyMap.put(e.getPracticeQuestionId(), e);
        });
        // update in 6.19 老师说已结束的练习延长后还可以修改题目分数
        if (oldPractice.getCanModify() == 0 || isFinished) {
            log.info("已结束过的练习将被修改:'{}'", oldPractice.getId());
            practice.getPracticeContents().forEach(e -> {
                PracticeContent practiceContent = maybeNeedModifyMap.get(e.getPracticeQuestionId());
                // 如果不同则修改
                if (!practiceContent.getPoint().equals(e.getPoint()) || practiceContent.getOrder() == null || !practiceContent.getOrder().equals(e.getOrder())) {
                    PracticeContent needModify = new PracticeContent();
                    needModify.setId(practiceContent.getId());
                    needModify.setPoint(e.getPoint());
                    needModify.setOrder(e.getOrder());
                    practiceContentDao.update(needModify);
                    log.info("修改练习:'{}'修改题目:'{}'", practice.getId(), e.getPracticeQuestionId());
                }
            });
            return ResultDto.buildSuccessMessage("已结束的练习修改题目分数成功！");
        }
        // 防止修改
        practice.setDuration(null);
        practice.setStatus(-1);
        practice.setBeginTime(null);
        practice.setFinishTime(null);

        List<ClassSelectDto> oldClassSelectList = classService.getByPracticeId(practice.getId());
        oldClassSelectList.forEach(e -> oldClassIds.add(e.getClassId()));
        practice.getClassIds().forEach(e -> {
            if (!oldClassIds.contains(e)) {
                // 不存在的才需要新增
                newClassIds.add(e);
            }
        });
        // 更新修改时间
        practice.setModifyTime(new Date());
        // !!!关于班级，考虑与修改题目一样的思路
        List<Long> needDeleteClassIdsList = subList(oldClassIds, practice.getClassIds());
        // 删除班级的放在了最后边
        // 插入新的班级关系
        if (newClassIds.size() > 0) {
            List<PracticeExerciseScore> practiceExerciseScores = new ArrayList<>();
            practiceDao.insertPracticeClass(practice.getId(), newClassIds);
            log.info("===补充初始化班级:'{}'学生练习'{}'分数表===", newClassIds, practice.getId());
            for (Long newClassId : newClassIds) {
                practiceExerciseScores.addAll(initScoreTable(practice.getId(), newClassId));
            }
            // 批量插入分数表
            boolean isSuccess = practiceExerciseScoreDao.insertBatchExerciseScore(practiceExerciseScores) > 0;
            if (isSuccess) {
                log.info("===补充初始化班级:'{}'学生练习'{}'分数表完成！===", newClassIds, practice.getId());
            } else {
                log.error("===补充初始化班级:'{}'学生练习'{}'分数表失败！===", newClassIds, practice.getId());
            }
        }

        practice.getPracticeContents().forEach(e -> {
            e.setPracticeId(practice.getId());
            /*  修改题目思路
                以新接受到的题目id数组A作为基本，对原有的题目id数组B的联系作修改
                    ⅰ. 对于A中有，B没有的（差集）
                      1. 是新增的
                        a. 新增
                    ⅱ. 对于A中有的，B中也有的（未修改任何地方或已经修改过题目，不做更改）(交集)
                    ⅲ. 对于A中没有的，B中有的（差集）
                      1. 是删除的
                        a. 删除
             */
            // i.1.a 新增集合new-old，这里可以直接不包含的就是新增的
            if (!oldPracticeQuestionIds.contains(e.getPracticeQuestionId())) {
                needAddList.add(e);
                log.info("修改练习:'{}'添加题目:'{}'", practice.getId(), e.getPracticeQuestionId());
            } else {
                // DONE: 已经存在的（交集），查看是否需要更新point
                // 获取旧的, 重新查库
                PracticeContent practiceContent = maybeNeedModifyMap.get(e.getPracticeQuestionId());
                // 如果不同则修改
                if (!practiceContent.getPoint().equals(e.getPoint()) || practiceContent.getOrder() == null || !practiceContent.getOrder().equals(e.getOrder())) {
                    PracticeContent needModify = new PracticeContent();
                    needModify.setId(practiceContent.getId());
                    needModify.setPoint(e.getPoint());
                    needModify.setOrder(e.getOrder());
                    practiceContentDao.update(needModify);
                    log.info("修改练习:'{}'修改题目:'{}'", practice.getId(), e.getPracticeQuestionId());
                }
            }
            newPracticeQuestionIds.add(e.getPracticeQuestionId());
        });
        // 获取差集 B-A
        List<Long> needDeleteList = subList(oldPracticeQuestionIds, newPracticeQuestionIds);
        // 删除需要删除的题目联系(删除)
        needDeleteList.forEach(e -> {
            practiceContentDao.delete(e, practice.getId());
            PracticeContent practiceContent = maybeNeedModifyMap.get(e);
            // 删除学生答案
            practiceExerciseDao.deleteByPracticeContentId(practiceContent.getId());
            // 练习还未结束，暂时没有出分，因此不需要去修改分数
            // DONE: 此处并没考虑练习结束，然后被延时修改 为进行中，再修改练习（或许可以标记，已结束过的练习即使是被延时还是怎样的，都不允许再次修改练习）
            log.info("修改练习:'{}'删除题目:'{}'", practice.getId(), e);
        });
        // 插入新的题目联系(新增)
        if (needAddList.size() != 0) {
            practiceContentDao.insert(needAddList);
        }

        // 删除需要删除的班级关系
        List<PracticeContent> newPracticeContents = practiceContentDao.selectByPracticeId(practice.getId());
        for (PracticeContent practiceContent : newPracticeContents) {
            for (Long aClassId : needDeleteClassIdsList) {
                practiceDao.deletePracticeClass(practice.getId(), aClassId);
                // 同时还需要将该学生的练习答案一并删除
                practiceExerciseDao.deleteByPracticeClassId(practiceContent.getId(), aClassId);
            }
        }
        // 删除分数表
        for (Long aClassId : needDeleteClassIdsList) {
            List<Long> studentIds = studentDao.selectAllStudentIdByClassId(aClassId);
            studentIds.forEach(e -> {
                practiceExerciseScoreDao.deleteByStudentIdAndPracticeId(practice.getId(), e);
            });
        }

        Integer questionNumber = getQuestionNumber(practice.getId());
        // 重置题目数
        practice.setQuestionNumber(questionNumber);
        log.info("练习:'{}'被修改, 操作人:'{}'", practice.getId(), user.getId());
        return update(practice) > 0 ? ResultDto.buildSuccessMessage("修改练习:'" + practice.getName() + "'成功!")
                : ResultDto.buildSimpleErrorMessage("修改练习:'" + practice.getName() + "'失败，请联系相关管理员!");
    }

    /**
     * 差集(基于常规解法）优化解法 适用于中等数据量
     * 求List1中有的但是List2中没有的元素
     * 空间换时间降低时间复杂度
     * 时间复杂度O(Max(list1.size(),list2.size()))
     */
    private List<Long> subList(List<Long> list1, List<Long> list2) {
        //空间换时间 降低时间复杂度
        Map<Long, Long> tempMap = new HashMap<>();
        for (Long str : list2) {
            tempMap.put(str, str);
        }
        //LinkedList 频繁添加删除 也可以ArrayList容量初始化为List1.size(),防止数据量过大时频繁扩容以及数组复制
        List<Long> resList = new LinkedList<>();
        for (Long str : list1) {
            if (!tempMap.containsKey(str)) {
                resList.add(str);
            }
        }
        return resList;
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public void incrSubmitNumber(Long practiceId) {
        practiceDao.increSubmitNumber(practiceId);
    }

    @Override
    public Integer getQuestionNumber(Long practiceId) {
        return practiceDao.selectQuestionNumber(practiceId);
    }

    @Override
    public boolean checkNameIsSimilar(Practice practice, Integer num) {
        Map<String, Object> param = new HashMap<>(4);
        param.put("name", practice.getName());
        param.put("createPersonId", practice.getIdOfCreatedBy());
        param.put("createPersonRoleId", practice.getRoleIdOfCreatedBy());
        // 添加练习只能是为当前学期课程编排添加
        param.put("courseId", practice.getCourseId());
        List<Practice> byParams = practiceDao.findByCheckNameSimilar(param);
        // 添加练习的练习名查重不允许有相同名的练习存在
        if (num == 0) {
            return byParams.size() > num;
        }
        // modify
        if (byParams.size() == 1) {
            return byParams.get(0).getId().equals(practice.getId());
        }
        return false;
    }

    @Override
    public List<Practice> findByParams(Map<String, ?> params) {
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
    public ResultDto<?> deletePractice(Long id, Boolean isDeleteStarting) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Date currentTime = new Date();
        Practice practice = getOnePractice(id);

        if (practice == null) {
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        if (!isDeleteStarting && !PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())) {
            return ResultDto.buildSimpleErrorMessage("已进行的练习无法被删除！");
        }
        Map<String, Object> params = new HashMap<>(4);
        params.put("id", id);
        params.put("updatedDate", currentTime);
        params.put("idOfUpdatedBy", user.getId());
        params.put("roleIdOfUpdatedBy", user.getRoleId());
        log.info("练习:'{}'被删除, 操作人:'{}'", practice.getId(), user.getId());
        return practiceDao.deletePractice(params) > 0 ? ResultDto.buildSuccessMessage("删除练习'" + practice.getName() + "'成功!")
                : ResultDto.buildSimpleErrorMessage("删除练习'" + practice.getName() + "'失败，请联系相关管理员!");
    }

    @Override
    public ResultDto<?> getOne(Long id) {
        return ResultDto.buildSuccessData(getOnePractice(id));
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> publishPractice(Practice practice) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Practice oldPractice = getOnePractice(practice.getId());
        if (oldPractice == null) {
            return ResultDto.buildSimpleErrorMessage("未找到该练习!");
        }
        if (!PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(oldPractice.getStatus())) {
            return ResultDto.buildSimpleErrorMessage("已进行的练习无法再次发布!");
        }
        oldPractice.setPracticeContents(practiceContentDao.selectByPracticeId(oldPractice.getId()));
        if (oldPractice.getPracticeContents() == null || oldPractice.getPracticeContents().size() == 0) {
            return ResultDto.buildSimpleErrorMessage("请至少添加一道题目！");
        }
        Date currentTime = new Date();
        if (practice.getFinishTime().before(currentTime)) {
            return ResultDto.buildSimpleErrorMessage("练习截止时间不得晚于当前时间!");
        }
        // 计算练习持续时长
        Duration between = Duration.between(currentTime.toInstant(), practice.getFinishTime().toInstant());
        oldPractice.setDuration((int) between.toMinutes());
        // 练习开始时间
        oldPractice.setBeginTime(currentTime);
        // 练习结束时间
        oldPractice.setFinishTime(practice.getFinishTime());
        oldPractice.setStatus(PracticeEnum.PracticeStatusEnum.starting.getValue());
        oldPractice.setIdOfUpdatedBy(user.getId());
        oldPractice.setRoleIdOfUpdatedBy(user.getRoleId());
        oldPractice.setUpdatedDate(currentTime);
        // 记录一下结束通知事件
        delayEventDao.insert(new DelayEvent(null
                , practice.getFinishTime().getTime()
                , EventEnum.DelayEventEnum.practiceFinish.getValue()
                , practice.getId().toString()));
        try {
            RedisUtil.zSet(RedisConstants.Z_SET_KEY_FOR_PRACTICE, practice.getId()
                    , new Long(practice.getFinishTime().getTime()).doubleValue());
        } catch (RedisException e) {
            e.printStackTrace();
        }
        log.info("练习:'{}'被发布, 操作人:'{}'", practice.getId(), user.getId());
        // 初始化分数表
        createScoreTable(practice.getId());
        return update(oldPractice) > 0 ? ResultDto.buildSuccessMessage("发布练习:'" + oldPractice.getName() + "'成功！")
                : ResultDto.buildSimpleErrorMessage("发布练习:'" + oldPractice.getName() + "'失败, 请联系相关管理员!");
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> finishPractice(Long practiceId) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Practice practice = getOnePractice(practiceId);

        if (practice == null) {
            return ResultDto.buildSimpleErrorMessage("未找到该练习!");
        }

        if (!PracticeEnum.PracticeStatusEnum.starting.getValue().equals(practice.getStatus())) {
            return ResultDto.buildSimpleErrorMessage("该练习未开始或已结束!");
        }

        Date currentTime = new Date();
        practice.setCanModify(0);
        // 练习结束时间
        practice.setFinishTime(currentTime);
        // 计算练习时长
        Duration between = Duration.between(practice.getBeginTime().toInstant(), practice.getFinishTime().toInstant());
        practice.setDuration((int) between.toMinutes());
        practice.setStatus(PracticeEnum.PracticeStatusEnum.end.getValue());

        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());
        practice.setUpdatedDate(currentTime);
        // 手动结束的话就不用再记录了，直接删除
        delayEventDao.delete(new QueryWrapper<DelayEvent>()
                .eq("member", practiceId.toString())
                .eq("type", EventEnum.DelayEventEnum.practiceFinish.getValue()));
        try {
            RedisUtil.zSetRemove(RedisConstants.Z_SET_KEY_FOR_PRACTICE, practiceId);
        } catch (RedisException e) {
            e.printStackTrace();
        }
        log.info("练习:'{}'被手动结束, 操作人:'{}'", practice.getId(), user.getId());
        if (update(practice) > 0) {
            autoEvaluatePractice(practiceId);
            return ResultDto.buildSuccessMessage("结束练习:'" + practice.getName() + "'成功!");
        }
        return ResultDto.buildSimpleErrorMessage("结束练习:'" + practice.getName() + "'失败，请联系相关管理员！");
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> delayPractice(Practice practice) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Practice oldPractice = getOnePractice(practice.getId());
        Date currentTime = new Date();
        int time = 0;
        if (oldPractice == null) {
            return ResultDto.buildSimpleErrorMessage("练习不存在!");
        }
        if (PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(oldPractice.getStatus())) {
            return ResultDto.buildSimpleErrorMessage("练习未开始!");
        }
        if (practice.getFinishTime().before(currentTime)) {
            return ResultDto.buildSimpleErrorMessage("练习截止时间不得晚于当前时间!");
        }
        Duration nowBetween = Duration.between(currentTime.toInstant(), practice.getFinishTime().toInstant());
        oldPractice.setUpdatedDate(currentTime);
        oldPractice.setIdOfUpdatedBy(user.getId());
        oldPractice.setRoleIdOfUpdatedBy(user.getRoleId());
        if (PracticeEnum.PracticeStatusEnum.starting.getValue().equals(oldPractice.getStatus())) {
            // 更改练习截至时间，计算练习持续时长
            Duration oldBetween = Duration.between(oldPractice.getBeginTime().toInstant(), oldPractice.getFinishTime().toInstant());
            Duration between = Duration.between(oldPractice.getBeginTime().toInstant(), practice.getFinishTime().toInstant());
            time = ((int) between.toMinutes() - (int) oldBetween.toMinutes());
            oldPractice.setDuration(oldPractice.getDuration() + time);

        } else if (PracticeEnum.PracticeStatusEnum.end.getValue().equals(oldPractice.getStatus())) {
            // 重新修改为进行中
            oldPractice.setStatus(PracticeEnum.PracticeStatusEnum.starting.getValue());
            time = ((int) nowBetween.toMinutes());
            oldPractice.setDuration(oldPractice.getDuration() + time);
        }
        delayEventDao.insert(new DelayEvent(null, practice.getFinishTime().getTime()
                , EventEnum.DelayEventEnum.practiceFinish.getValue()
                , practice.getId().toString()));
        try {
            RedisUtil.zSet(RedisConstants.Z_SET_KEY_FOR_PRACTICE, practice.getId()
                    , new Long(practice.getFinishTime().getTime()).doubleValue());
        } catch (RedisException e) {
            e.printStackTrace();
        }
        if (time < 0) {
            time = 0;
        }
        oldPractice.setFinishTime(practice.getFinishTime());
        log.info("练习:'{}'被手动延时'{}'分钟, 操作人:{}'", practice.getId(), time, user.getId());
        return update(oldPractice) > 0 ? ResultDto.buildSuccessMessage("练习延长'" + time + "'分钟!")
                : ResultDto.buildSimpleErrorMessage("延长练习失败, 请联系相关管理员!");
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public void changeStatusToFinish(Long practiceId) {
        Practice practice = find(practiceId);
        if (practice != null && !PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())) {
            // change practice status
            practice.setStatus(PracticeEnum.PracticeStatusEnum.end.getValue());
            practice.setUpdatedDate(new Date());
            practice.setCanModify(0);
            update(practice);
            log.info("练习:'{}'已结束, 最后操作人:'{}'", practice.getId(), practice.getIdOfUpdatedBy());
        }
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> updatePracticeScore(PracticeScoreDto practiceScoreDto) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        PracticeQuestionExercise practiceExercise = getPracticeExerciseForQuestionId(practiceScoreDto.getStudentId()
                , practiceScoreDto.getPracticeQuestionId());
        // 缺交练习，这种情况和测验缺考差不多
        if (practiceExercise == null) {
            return ResultDto.buildSimpleErrorMessage("该学生缺交练习，无法赋分!");
        }
        // 分值小于0或超过题目最大分值
        if (practiceScoreDto.getScore() < 0
                || practiceScoreDto.getScore() > practiceExercise.getPracticeContent().getPoint()) {
            return ResultDto.buildSimpleErrorMessage("评分失败，所赋分值不合理!");
        }
        PracticeExerciseScore exerciseScore = practiceExerciseScoreDao.findByPracticeIdAndStudentId(
                practiceExercise.getPracticeContent().getPracticeId(),
                practiceScoreDto.getStudentId());
        // 已批改的话先把原有批改分值减去
        if (PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(practiceExercise.getIsCorrect())) {
            exerciseScore.setScore(exerciseScore.getScore() - practiceExercise.getScore());
        }
        practiceExercise.setScore(practiceScoreDto.getScore());
        practiceExercise.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.correct.getValue());
        practiceExercise.setCorrectTime(new Date());
        // 修改总分数记录
        exerciseScore.setScore(exerciseScore.getScore() + practiceScoreDto.getScore());
        exerciseScore.setUpdatedDate(new Date());
        exerciseScore.setIdOfUpdatedBy(user.getId());
        exerciseScore.setRoleIdOfUpdatedBy(user.getRoleId());
        practiceExerciseScoreDao.updateScore(exerciseScore);
        boolean isCorrectSuccessfully = practiceExerciseDao.updateEvaluateResult(practiceExercise);
        if (isCorrectSuccessfully) {
            log.info("修改学生'{}':题目'{}'为'{}'分成功！", practiceScoreDto.getStudentId()
                    , practiceExercise.getPracticeContent().getPracticeQuestionId()
                    , practiceExercise.getScore());
            return ResultDto.buildSuccessMessage("修改成功！");
        }
        return ResultDto.buildSimpleErrorMessage("修改失败，请联系管理员！");
    }

    @Override
    public ResultDto<?> getCorrectList(Long practiceId, String sortPropertyName, String sortRule) {

        Map<String, Object> result = new HashMap<>(2);
        Practice practice = getOnePractice(practiceId);
        if (practice == null) {
            return ResultDto.buildSimpleErrorMessage("找不到该练习!");
        }
        practice.setCourseName(courseDao.find(practice.getCourseId()).getName());
        // 学生的做题数据
        List<PracticeStudentCorrect> studentDataList = new ArrayList<>();
        // practice data (contains class data)
        for (ClassSelectDto aClass : practice.getClassEntities()) {
            List<Student> students = studentDao.findByClassId(aClass.getClassId());
            students.forEach(e -> {
                // student data (contain score and exercise)
                PracticeExerciseScore practiceExerciseScore =
                        practiceExerciseScoreDao.findByPracticeIdAndStudentId(practice.getId(), e.getId());
                if (practiceExerciseScore == null) {
                    practiceExerciseScore = new PracticeExerciseScore();
                }
                List<PracticeQuestionExercise> practiceQuestionExercises =
                        getPracticeQuestionExerciseList(practice.getId(), e.getId());
                int completeNum = 0;
                for (PracticeQuestionExercise pqe : practiceQuestionExercises) {
                    if (pqe != null && pqe.getExerciseContent() != null) {
                        if (!PracticeEnum.EMPTY_EXERCISE_CONTENT.equals(pqe.getExerciseContent())
                                && !PracticeEnum.EMPTY_OPTION_CONTENT.equals(pqe.getExerciseContent())) {
                            completeNum++;
                        }
                    }
                }
                practiceQuestionExercises.sort((o1, o2) -> {
                    if (o1.getPracticeContent().getOrder() != null && o2.getPracticeContent() != null) {
                        return o1.getPracticeContent().getOrder() - o2.getPracticeContent().getOrder();
                    }
                    return 0;
                });
                // 封装成要展示的table
                PracticeStudentCorrect practiceStudentCorrect = new PracticeStudentCorrect(
                        e.getId(), aClass.getClassId(), aClass.getClassName(), e.getUsername(), e.getName(),
                        e.getSex(), practiceExerciseScore, completeNum, practiceQuestionExercises);

                if (!studentDataList.contains(practiceStudentCorrect)) {
                    studentDataList.add(practiceStudentCorrect);
                }
            });
        }
        List<PracticeQuestionListDto> practiceQuestionList =
                practiceQuestionService.getById(practiceId, false).getPracticeQuestionList();
        // add solution
        for (PracticeQuestionListDto practiceQuestionListDto : practiceQuestionList) {
            practiceQuestionListDto.setType(practiceQuestionListDto.getPracticeQuestion().getType());
            practiceQuestionService.addSolution(practiceQuestionListDto, practiceQuestionListDto.getPracticeQuestion().getId());
        }
        result.put("questionList", practiceQuestionList);
        result.put("studentDataList", studentDataList);
        // 排序
        if (sortPropertyName != null) {
            // 顺序为true。逆序为false
            boolean flag = !"DESC".equals(Strings.toUpperCase(sortRule));

            // 指定字段排序
            switch (sortPropertyName) {
                // 根据班级名排序 ？这有什么好排序的
                case "className": {
                    result.put("studentDataList", studentDataList.stream()
                            .sorted((o1, o2) -> flag ?
                                    o1.getClassName().compareTo(o2.getClassName())
                                    : o2.getClassName().compareTo(o1.getClassName()))
                            .collect(Collectors.toList()));
                    break;
                }
                // 根据学号排序
                case "studentNo": {
                    result.put("studentDataList", studentDataList.stream()
                            .sorted((o1, o2) -> flag ?
                                    o1.getStudentNo().compareTo(o2.getStudentNo())
                                    : o2.getStudentNo().compareTo(o1.getStudentNo()))
                            .collect(Collectors.toList()));
                    break;

                }
                // 根据学生姓名排序
                case "studentName": {
                    result.put("studentDataList", studentDataList.stream()
                            .sorted((o1, o2) -> flag ?
                                    o1.getStudentName().compareTo(o2.getStudentName())
                                    : o2.getStudentName().compareTo(o1.getStudentName()))
                            .collect(Collectors.toList()));
                    break;
                }
                // 根据完成题目数排序
                case "completeNumber": {
                    result.put("studentDataList", studentDataList.stream()
                            .sorted(new Comparator<PracticeStudentCorrect>() {
                                @Override
                                public int compare(PracticeStudentCorrect o1, PracticeStudentCorrect o2) {
                                    if (flag) {
                                        return o1.getCompleteNum() - o2.getCompleteNum();
                                    }
                                    return o2.getCompleteNum() - o1.getCompleteNum();
                                }
                            })
                            .collect(Collectors.toList()));
                    break;
                }
                // 根据总分排序
                case "score": {
                    result.put("studentDataList", studentDataList.stream()
                            .sorted(new Comparator<PracticeStudentCorrect>() {
                                @Override
                                public int compare(PracticeStudentCorrect o1, PracticeStudentCorrect o2) {
                                    if (o1.getPracticeExerciseScore().getScore() == null) {
                                        return flag ? -1 : 1;
                                    } else if (o2.getPracticeExerciseScore().getScore() == null) {
                                        return flag ? 1 : -1;
                                    }

                                    if (flag) {
                                        return o1.getPracticeExerciseScore().getScore() - o2.getPracticeExerciseScore().getScore();
                                    }
                                    return o2.getPracticeExerciseScore().getScore() - o1.getPracticeExerciseScore().getScore();
                                }
                            })
                            .collect(Collectors.toList()));
                    break;
                }
                // 默认就不处理呗
                default: {
                    break;
                }
            }
            // 如果是要排序某个题的分值不能直接switch, 得单独抽出来比较整个长度
            if (StringUtils.startsWithIgnoreCase(sortPropertyName, "question:")) {
                // 截取question: 共九个字符
                int questionIndex = Integer.parseInt(sortPropertyName.substring(9));
                questionIndex--;
                // 第一个题就是1，第二个就是2 以此类推
                int finalQuestionIndex = questionIndex;
                result.put("studentDataList", studentDataList.stream()
                        .sorted(new Comparator<PracticeStudentCorrect>() {
                            @Override
                            public int compare(PracticeStudentCorrect o1, PracticeStudentCorrect o2) {
                                // 需要注意有一些是没有Exercises的
                                if (o1.getPracticeQuestionExercises() == null || o1.getPracticeQuestionExercises().size() == 0 || o1.getPracticeQuestionExercises().size() <= finalQuestionIndex || o1.getPracticeQuestionExercises().get(finalQuestionIndex).getExerciseContent() == null) {
                                    return flag ? -1 : 1;
                                } else if (o2.getPracticeQuestionExercises() == null || o2.getPracticeQuestionExercises().size() == 0 || o2.getPracticeQuestionExercises().size() <= finalQuestionIndex || o2.getPracticeQuestionExercises().get(finalQuestionIndex).getExerciseContent() == null) {
                                    return flag ? 1 : -1;
                                }
                                if (flag) {
                                    return o1.getPracticeQuestionExercises().get(finalQuestionIndex).getScore() - o2.getPracticeQuestionExercises().get(finalQuestionIndex).getScore();
                                }
                                return o2.getPracticeQuestionExercises().get(finalQuestionIndex).getScore() - o1.getPracticeQuestionExercises().get(finalQuestionIndex).getScore();
                            }
                        })
                        .collect(Collectors.toList()));
            }
        }
        result.put("practice", practice);
        return ResultDto.buildSuccessResult(OperateMessage.OPERATE_SUCCESS, result);
    }

    private List<PracticeQuestionExercise> getPracticeQuestionExerciseList(Long pId, Long sId) {
        List<PracticeQuestionExercise> practiceQuestionExercises = practiceExerciseDao.selectList(pId, sId);
        for (PracticeQuestionExercise pqe : practiceQuestionExercises) {
            if (pqe != null) {
                if (pqe.getPracticeQuestionId() == null && pqe.getPracticeContentId() != null) {
                    pqe.setPracticeContent(practiceContentDao.findByPracticeContentId(pqe.getPracticeContentId()));
                } else {
                    pqe.setPracticeContent(practiceContentDao.findByPracticeIdAndPracticeQuestionId(pId, pqe.getPracticeQuestionId()));
                }
            }
        }
        return practiceQuestionExercises;
    }

    private PracticeQuestionExercise getPracticeExerciseForExerciseId(Long sId, Long pcId) {
        PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeContentId(sId, pcId);
        if (pqe != null) {
            pqe.setPracticeContent(practiceContentDao.findByPracticeContentId(pcId));
        }
        return pqe;
    }

    private PracticeQuestionExercise getPracticeExerciseForQuestionId(Long sId, Long pqId) {
        PracticeQuestionExercise pqe = practiceExerciseDao.findByStudentIdAndPracticeQuestionId(sId, pqId);
        if (pqe != null) {
            if (pqe.getPracticeQuestionId() == null && pqe.getPracticeContentId() != null) {
                pqe.setPracticeContent(practiceContentDao.findByPracticeContentId(pqe.getPracticeContentId()));
            } else {
                pqe.setPracticeContent(practiceContentDao.findByPracticeIdAndPracticeQuestionId(
                        pqe.getPracticeContent().getPracticeId(),
                        pqe.getPracticeQuestionId()));
            }
        }
        return pqe;
    }

    /**
     * 获取单个练习
     *
     * @param practiceId 练习id
     * @return 练习
     */
    private Practice getOnePractice(Long practiceId) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Practice practice = getPracticeWithoutCheck(practiceId);
        if (user.getRoleId().equals(EnumConstants.authorityEnum.teacher.getValue())) {
            if (practice != null && !user.getId().equals(practice.getIdOfCreatedBy())) {
                return null;
            }
        }
        return practice;
    }

    @Override
    public Practice getPracticeWithoutCheck(Long practiceId) {
        Map<String, Object> map = new HashMap<>(1);
        map.put("id", practiceId);
        List<Practice> practices = this.findByParams(map);
        if (practices == null || practices.size() == 0) {
            return null;
        }
        return practices.get(0);
    }

    @Override
    public Practice find(Long aLong) {
        Practice practice = super.find(aLong);
        practice.setClassEntities(classService.getByPracticeId(practice.getId()));
        return practice;
    }

    /**
     * 初始化学生练习分数表
     *
     * @param practiceId 练习id
     */
    private void createScoreTable(Long practiceId) {
        log.info("===初始化学生练习'{}'分数表===", practiceId);
        List<ClassSelectDto> classSelects = classService.getByPracticeId(practiceId);
        List<PracticeExerciseScore> practiceExerciseScores = new ArrayList<>();
        classSelects.forEach(e -> {
            practiceExerciseScores.addAll(initScoreTable(practiceId, e.getClassId()));
        });
        // 批量插入分数表
        boolean isSuccess = practiceExerciseScoreDao.insertBatchExerciseScore(practiceExerciseScores) > 0;
        if (isSuccess) {
            log.info("===初始化学生练习'{}'分数表完成！===", practiceId);
        } else {
            log.warn("===初始化学生练习'{}'分数表失败！===", practiceId);
        }
    }

    /**
     * 初始化一个班级某次练习的分数表
     *
     * @param practiceId 练习作业id
     * @param classId    班级id
     * @return 分数表的列表
     */
    private List<PracticeExerciseScore> initScoreTable(Long practiceId, Long classId) {
        // DONE: 多个班级存在同一个人时，一个人会有多个分数表
        List<PracticeExerciseScore> practiceExerciseScores = new ArrayList<>();
        List<Long> studentIds = studentDao.selectAllStudentIdByClassId(classId);
        studentIds.forEach(e -> {
            PracticeExerciseScore exerciseScore = new PracticeExerciseScore(e, practiceId, 0, 0, 0);
            exerciseScore.setIsSubmit(PracticeEnum.ExerciseSubmitEnum.notSubmit.getValue());
            exerciseScore.setCreatedDate(new Date());
            exerciseScore.setUpdatedDate(new Date());
            exerciseScore.setIdOfCreatedBy(e);
            exerciseScore.setIdOfUpdatedBy(e);
            exerciseScore.setRoleIdOfCreatedBy(EnumConstants.authorityEnum.student.getValue());
            exerciseScore.setRoleIdOfUpdatedBy(EnumConstants.authorityEnum.student.getValue());
            exerciseScore.setEnabled(true);
            practiceExerciseScores.add(exerciseScore);
        });
        return practiceExerciseScores;
    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public boolean autoEvaluatePractice(Long practiceId) {
        ObjectMapper objectMapper = new ObjectMapper();
        // 存储正确答案
        Map<Long, List<Boolean>> solutionsMap = new HashMap<>(5);
        // 获取练习
        Practice practice = getPracticeWithoutCheck(practiceId);
        if (practice == null || !PracticeEnum.PracticeStatusEnum.end.getValue().equals(practice.getStatus())) {
            return false;
        }
        // 获取练习的问题
        List<PracticeQuestionListDto> questionList = practiceQuestionService.getById(practiceId, true).getPracticeQuestionList();
        // 获取正确答案
        questionList.forEach(e -> {
            PracticeQuestion practiceQuestion = e.getPracticeQuestion();
            // 过滤掉选择题以外的题目
            if (QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue() != practiceQuestion.getType()) {
                Map<String, Object> params = Collections.singletonMap("practiceQuestionId", practiceQuestion.getId());
                List<PracticeQuestionSolution> practiceQuestionSolutions = practiceQuestionSolutionDao.findByParams(params);
                if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
                    PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
                    if (practiceQuestionSolution.getOptionSolutionJson() != null) {
                        try {
                            solutionsMap.put(practiceQuestion.getId(), objectMapper.readValue(practiceQuestionSolution.getOptionSolutionJson(), List.class));
                        } catch (JsonProcessingException ex) {
                            log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionSolutionJson:{}"
                                    , practiceQuestion.getId()
                                    , practiceQuestionSolution.getOptionSolutionJson());
                        }
                    }
                }
            }
        });
        // 是选择题的练习题id
        Set<Long> keySet = solutionsMap.keySet();
        // 获取参与练习的班级id集合
        List<ClassSelectDto> classes = classService.getByPracticeId(practice.getId());
        for (ClassSelectDto aClass : classes) {
            // 获取所有学生id
            List<Long> studentIds = studentDao.selectAllStudentIdByClassId(aClass.getClassId());
            studentIds.forEach(id -> {
                List<PracticeQuestionExercise> exercises = getPracticeQuestionExerciseList(practiceId, id);
                PracticeExerciseScore exerciseScore = findInitByPracticeIdAndStudentId(practiceId, id);
                // TODO: 防止缺考者
                if (exercises != null && exercises.size() > 0) {
                    exercises.forEach(exercise -> {
                        // 遍历检查答案的循环变量
                        int i = 0;
                        // 如果是选择题, 遍历查看是否正确并给分
                        if (exercise != null && keySet.contains(exercise.getPracticeContent().getPracticeQuestionId())) {
                            // 学生答案的json形式
                            String exerciseContent = exercise.getExerciseContent();
                            List<Boolean> studentSolutions = null;
                            try {
                                if (exerciseContent != null && !"".equals(exerciseContent)) {
                                    // 将json string转为object
                                    studentSolutions = objectMapper.readValue(exerciseContent, List.class);
                                }
                            } catch (JsonProcessingException ex) {
                                log.warn(">> json格式转换obj失败！ > exerciseId:{} > optionSolutionJson:{}"
                                        , exercise.getId()
                                        , exerciseContent);
                            }
                            List<Boolean> solutions = solutionsMap.get(exercise.getPracticeContent().getPracticeQuestionId());
                            if (studentSolutions != null) {
                                for (i = 0; i < solutions.size() && i < studentSolutions.size(); i++) {
                                    if (!solutions.get(i).equals(studentSolutions.get(i))) {
                                        break;
                                    }
                                }
                            }
                            // 已批改的重新批改
                            if (PracticeEnum.ExerciseCorrectEnum.correct.getValue().equals(exercise.getIsCorrect())) {
                                exerciseScore.setScore(exerciseScore.getScore() - exercise.getScore());
                            }
                            // 全对给满分, 少选漏选错选通通0分
                            if (i == solutions.size()) {
                                exercise.setScore(exercise.getPracticeContent().getPoint());
                                exerciseScore.setScore(exerciseScore.getScore() + exercise.getScore());
                            }
                            // 一律设置为批改过
                            exercise.setIsCorrect(PracticeEnum.ExerciseCorrectEnum.correct.getValue());
                            exercise.setCorrectTime(new Date());
                            practiceExerciseDao.updateEvaluateResult(exercise);
                        }
                    });
                }
                // 修改总分数表
                exerciseScore.setUpdatedDate(new Date());
                practiceExerciseScoreDao.updateScore(exerciseScore);
            });
        }
        return true;
    }

    private PracticeExerciseScore findInitByPracticeIdAndStudentId(Long practiceId, Long id) {
        PracticeExerciseScore exerciseScore = practiceExerciseScoreDao.findByPracticeIdAndStudentId(practiceId, id);
        // 后加入班级的人，没有经过publish阶段，因此没有初始化exerciseScore。这里补充
        if (exerciseScore == null) {
            exerciseScore = new PracticeExerciseScore(id, practiceId, 0, 0, 0);
            exerciseScore.setIsSubmit(PracticeEnum.ExerciseSubmitEnum.notSubmit.getValue());
            exerciseScore.setCreatedDate(new Date());
            exerciseScore.setUpdatedDate(new Date());
            exerciseScore.setIdOfCreatedBy(id);
            exerciseScore.setIdOfUpdatedBy(id);
            exerciseScore.setRoleIdOfCreatedBy(EnumConstants.authorityEnum.student.getValue());
            exerciseScore.setRoleIdOfUpdatedBy(EnumConstants.authorityEnum.student.getValue());
            exerciseScore.setEnabled(true);
            List<PracticeExerciseScore> res = new ArrayList<>(1);
            res.add(exerciseScore);
            practiceExerciseScoreDao.insertBatchExerciseScore(res);
        }
        return exerciseScore;
    }

    @Override
    public List<Map<String, Object>> solveExcelData(List<ExamCorrectExcelDataDto> practiceCorrectExcelDataDtoList, int flag) {
        // 先根据班级id获取学生数据，再结合学生数据和练习id去获取分数表，封装即可
        // 班级名、学号、学生姓名、各个练习名、各学生的练习分数
        // 每个班级分一个sheet
        List<Map<String, Object>> res = Collections.synchronizedList(new ArrayList<>(2));

        List<Long> classIds = new ArrayList<>();
        // 获取班级
        for (ExamCorrectExcelDataDto dataDto : practiceCorrectExcelDataDtoList) {
            dataDto.getClassIds().forEach(e -> {
                if (!classIds.contains(e)) {
                    classIds.add(e);
                }
            });
        }
        // 按班级来分装数据
        for (Long e : classIds) {
            Map<String, Object> trueRes = new HashMap<>(1);
            Map<Long, Practice> practiceMap = new HashMap<>(2);
            Map<Long, PracticeCorrectDto> studentData = new HashMap<>(50);
            ClassEntity classEntity = classService.find(e);
            List<Student> students = studentDao.findByClassId(e);
            // 封装练习
            for (ExamCorrectExcelDataDto dataDto : practiceCorrectExcelDataDtoList) {
                if (!dataDto.getClassIds().contains(e)) {
                    continue;
                }
                Long epId = dataDto.getEpId();
                practiceMap.put(epId, getPracticeWithoutCheck(epId));
            }

            students.forEach(s -> {
                if (!studentData.containsKey(s.getId())) {
                    List<String> className = new ArrayList<>();
                    className.add(classEntity.getName());
                    // 初始化info
                    PracticeCorrectDto pcd = new PracticeCorrectDto();
                    pcd.setStudentNo(s.getUsername());
                    pcd.setStudentName(s.getName());
                    pcd.setClassName(className);
                    pcd.setScore(new HashMap<>(1));
                    studentData.put(s.getId(), pcd);
                } else {
                    // 有的话要检查一下是否有班级名没加到里面
                    PracticeCorrectDto pcd = studentData.get(s.getId());
                    if (!pcd.getClassName().contains(classEntity.getName())) {
                        pcd.getClassName().add(classEntity.getName());
                    }
                    studentData.put(s.getId(), pcd);
                }
                // 封装分数,如果是按完成题目数导出，则为 完成题目数/总题目数
                int totalScore = 0;
                for (ExamCorrectExcelDataDto dataDto : practiceCorrectExcelDataDtoList) {
                    if (!dataDto.getClassIds().contains(e)) {
                        continue;
                    }
                    Long epId = dataDto.getEpId();
                    // 结合学生数据和练习id去获取分数表
                    PracticeCorrectDto pcd = studentData.get(s.getId());
                    Map<Long, String> score = pcd.getScore();
                    if (flag == 0) {
                        PracticeExerciseScore pes = practiceExerciseScoreDao.findByPracticeIdAndStudentId(epId, s.getId());
                        if (!score.containsKey(epId)) {
                            // 还有什么情况是缺失分数表或是分数的？
                            if (pes == null || pes.getScore() == null) {
                                score.put(epId, String.valueOf(0));
                            } else {
                                score.put(epId, String.valueOf(pes.getScore()));
                                totalScore += pes.getScore();
                            }
                        }
                    } else if (flag == 1) {
                        List<PracticeQuestionExercise> pqeList = practiceExerciseDao.selectList(epId, s.getId());
                        if (!score.containsKey(epId)) {
                            long count = pqeList.stream().filter(pqe -> StringUtils.isNotBlank(pqe.getExerciseContent())).count();
                            score.put(epId, count + "/" + practiceMap.get(epId).getQuestionNumber());
                            totalScore += count;
                        }
                    }
                    studentData.put(s.getId(), pcd);
                }
                //设置总成绩
                studentData.get(s.getId()).setTotalScore(flag == 0 ? String.valueOf(totalScore) : totalScore + "/" + practiceMap.values().stream().mapToInt(Practice::getQuestionNumber).sum());
            });

            trueRes.put("practiceName", practiceMap.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getName())));
            trueRes.put("studentData", studentData);
            trueRes.put("className", classEntity.getName());
            res.add(trueRes);
        }
        return res;
    }

    @Override
    public void getQrCode(String prefixUrl, Long practiceId, OutputStream outputStream) {
        // check if exists
        String content = prefixUrl;
        String fileName = "practice-" + practiceId + ".png";
        String realityName = null;
        PracticeQrCode content1 = practiceQrCodeDao.selectOne(new QueryWrapper<PracticeQrCode>().eq("content", content));
        if (content1 == null) {
            try {
                QrCode.Ecc errCorLvl = QrCode.Ecc.LOW;
                QrCode qr = QrCode.encodeText(content, errCorLvl);
                BufferedImage img = CodeUtil.toImage(qr, 10, 4);
                File imgFile = new File(fileName);
                ImageIO.write(img, "png", imgFile);
                MultipartFile file = CodeUtil.getMultipartFile(imgFile);
                UploadArchiveDto uploadArchiveDto = fileService.saveFile(file, "practice-pic", SchemeEnum.LimitFileTypeEnum.picture.getValue());
                practiceQrCodeDao.insert(new PracticeQrCode(null, practiceId, uploadArchiveDto.getFileRealName(), prefixUrl, content));
                realityName = uploadArchiveDto.getFileRealName();
            } catch (Exception e) {
                e.printStackTrace();
                log.warn("保存'{}'图片失败！", content);
            }
        } else {
            realityName = content1.getRealityName();
        }
        // read file
        fileService.readFile("practice-pic", realityName, outputStream);
    }

    @Override
    public ResultDto<?> getPrSubmitInfo(Long practiceId, Long[] classIds, Long practiceQuestionId) {
        Integer type = practiceQuestionDao.findType(practiceQuestionId);

        //1.practice_class_table查询practice对应的班级，过滤前端传来的不合理数据
        List<Long> list = practiceDao.selectPracticeClasses(practiceId);
        List<Long> classList = Arrays.stream(classIds).filter(list::contains).collect(Collectors.toList());

        //2.根据练习内容id获取所有学生该练习的答案List<PracticeQuestionExercise> -> Map<studentId,pqe>
        List<PracticeQuestionExercise> pqeList = practiceExerciseDao.findByPracticeContentId(practiceContentDao.findByPracticeIdAndPracticeQuestionId(practiceId, practiceQuestionId).getId());
        Map<Long, PracticeQuestionExercise> pqeMap = pqeList.stream().collect(Collectors.toMap(PracticeQuestionExercise::getStudentId, pqe -> pqe));

        //3.根据班级id查询学生部分信息
        List<Student> stuList = new LinkedList<>();
        classList.forEach(classId -> stuList.addAll(studentDao.findByClassId(classId)));
        List<StuInfoAndContent> stuInfoAndContentList = stuList.stream().map(student -> new StuInfoAndContent(student.getId(), student.getName(), student.getUsername(), student.getLoginStatus(), null)).collect(Collectors.toList());

        int submitNum = 0, unSubmitNum = 0;
        Map<String, Object> resultMap = new HashMap<>();

        //4.填空题
        if (!QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue().equals(type) && !QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue().equals(type)) {
            List<StuInfoAndContent> unSubmitStuList = new LinkedList<>();
            List<StuInfoAndContent> submitStuList = new LinkedList<>();
            for (StuInfoAndContent student :
                    stuInfoAndContentList) {
                if (pqeMap.get(student.getStudentId()) == null) {
                    unSubmitNum++;
                    unSubmitStuList.add(student);
                } else {
                    if (pqeMap.get(student.getStudentId()).getExerciseContent().isEmpty()) {
                        unSubmitNum++;
                        unSubmitStuList.add(student);
                    } else {
                        submitNum++;
                        student.setExerciseContent(pqeMap.get(student.getStudentId()).getExerciseContent());
                        submitStuList.add(student);
                    }
                }
            }
            resultMap.put("unSubmitNum", unSubmitNum);
            resultMap.put("unSubmitStuList", unSubmitStuList);
            resultMap.put("submitNum", submitNum);
            resultMap.put("submitStuList", submitStuList);
            return ResultDto.buildSuccessData(resultMap);
        }

        //选择题 for each List<PracticeQuestionExercise> 解析json , 选项+1 , 根据学生id到map查询学生信息 , 添加到选项选择人数
        int size = optionSelectDao.findOptionsNumberByQuestionId(practiceQuestionId);
        int[] optionNum = new int[size];
        Map<Integer, List<StuInfoAndContent>> selectOptionStuMap = new HashMap<>(size);
        for (int i = 0; i < size; i++) {
            selectOptionStuMap.put(i, new LinkedList<>());
        }
        List<StuInfoAndContent> unSubmitStuList = new LinkedList<>();
        ObjectMapper objectMapper = new ObjectMapper();
        for (StuInfoAndContent student :
                stuInfoAndContentList) {
            if (pqeMap.get(student.getStudentId()) == null) {
                unSubmitNum++;
                unSubmitStuList.add(student);
            } else {
                List<Boolean> studentSolutions = null;
                PracticeQuestionExercise pqe = pqeMap.get(student.getStudentId());
                try {
                    studentSolutions = objectMapper.readValue(pqe.getExerciseContent(), List.class);
                    student.setExerciseContent(pqe.getExerciseContent());
                } catch (JsonProcessingException ex) {
                    log.warn(">> json格式转换obj失败！ > PracticeQuestionExerciseId:{} > ExerciseContent:{}"
                            , pqe.getId()
                            , pqe.getExerciseContent());
                }
                if (studentSolutions.size() < size) {
                    unSubmitNum++;
                    unSubmitStuList.add(student);
                } else {
                    submitNum++;
                    for (int i = 0; i < size; i++) {
                        if (studentSolutions.get(i).equals(true)) {
                            optionNum[i]++;
                            selectOptionStuMap.get(i).add(student);
                        }
                    }
                }
            }
        }

        List<Map<String, Object>> submitStuList = new LinkedList<>();
        for (int i = 0; i < size; i++) {
            Map<String, Object> optionResult = new HashMap<>();
            optionResult.put("selectNum", optionNum[i]);
            optionResult.put("selectStudents", selectOptionStuMap.get(i));
            submitStuList.add(optionResult);
        }
        resultMap.put("unSubmitNum", unSubmitNum);
        resultMap.put("unSubmitStuList", unSubmitStuList);
        resultMap.put("submitNum", submitNum);
        resultMap.put("submitStuList", submitStuList);
        return ResultDto.buildSuccessData(resultMap);
    }

    @Override
    public ResultDto<?> getPracticePercentage(Long practiceId, Long[] classIds) {
        if (classIds.length == 0) {
            classIds = practiceDao.selectPracticeClasses(practiceId).toArray(new Long[0]);
        }
        int submitNum = 0, unSubmitNum = 0;
        for (Long classId :
                classIds) {
            List<PracticeExerciseScore> pesList = practiceExerciseScoreDao.findByPracticeIdAndCid(practiceId, classId);
            for (PracticeExerciseScore pes :
                    pesList) {
                if (pes.getIsSubmit() == 1) {
                    submitNum++;
                } else {
                    unSubmitNum++;
                }
            }
        }
        Map<String, Integer> resultMap = new HashMap<>(2);
        resultMap.put("submitNum", submitNum);
        resultMap.put("unSubmitNum", unSubmitNum);
        return ResultDto.buildSuccessData(resultMap);
    }

    @Override
    public ResultDto<?> getStudentExerciseData(Long courseId, Long[] classIds, String term) {
        if (classIds.length == 0) {
            classIds = classService.getSelect(courseId, term).stream().map(ClassSelectDto::getClassId).toArray(Long[]::new);
        }
        Map<Long, StuPracticeVisualDto.StudentData> studentDataMap = new HashMap<>();
        for (Long classId :
                classIds) {
            //查询学生并初始化该班级的学生的StudentData
            List<Student> studentList = studentDao.findByClassId(classId);
            studentList.forEach(student -> studentDataMap.put(student.getId(), new StuPracticeVisualDto.StudentData(student.getId(), student.getName(), student.getUsername(), 0)));
            List<Practice> practiceList = practiceDao.selectPracticeByCId(classId);
            //遍历该班级下的练习
            for (Practice practice :
                    practiceList) {
                List<PracticeQuestionExercise> pqeList = practiceExerciseDao.selectListByCId(practice.getId(), classId);
                //分组Map<studentId, pqe>
                Map<Long, List<PracticeQuestionExercise>> pqeMap = pqeList.stream().collect(Collectors.groupingBy(PracticeQuestionExercise::getStudentId));
                for (Student student :
                        studentList) {
                    StuPracticeVisualDto.StudentData studentData = studentDataMap.get(student.getId());
                    List<PracticeQuestionExercise> practiceQuestionExercises = pqeMap.get(student.getId());
                    //判断该学生是否完成该练习(所有题目均完成)
                    boolean flag = true;
                    //学生完成的题目时
                    int questionFinishCount = 0;
                    //学生没有点入书面作业就会是null
                    if (practiceQuestionExercises != null){
                        for (PracticeQuestionExercise pqe :
                                practiceQuestionExercises) {
                            // 均与默认答案不相等
                            if (!PracticeEnum.EMPTY_EXERCISE_CONTENT.equals(pqe.getExerciseContent())
                                    && !PracticeEnum.EMPTY_OPTION_CONTENT.equals(pqe.getExerciseContent())) {
                                questionFinishCount++;
                            } else {
                                flag = false;
                            }
                        }
                    }
                    if (flag && practiceQuestionExercises != null) {
                        studentData.setFinishCount(studentData.getFinishCount() + 1);
                    }
                    studentData.putPracticeData(practice.getId(), practice.getName(), questionFinishCount);
                    studentDataMap.put(student.getId(), studentData);
                }
            }
        }
        return ResultDto.buildSuccessData(studentDataMap.values());

    }

    @Override
    public ResultDto<?> getPracticeExerciseData(Long courseId, Long[] classIds, String term) {
        if (classIds.length == 0) {
            classIds = classService.getSelect(courseId, term).stream().map(ClassSelectDto::getClassId).toArray(Long[]::new);
        }
        //获取到所有练习
        Set<Practice> practiceSet = new HashSet<>();
        for (Long classId :
                classIds) {
            practiceSet.addAll(practiceDao.selectPracticeByCId(classId));
        }
        List<StuPracticeVisualDto.PracticeData> practiceDataList = new ArrayList<>();
        //遍历practiceSet, 获取PracticeData数据
        for (Practice practice :
                practiceSet) {
            StuPracticeVisualDto.PracticeData practiceData = new StuPracticeVisualDto.PracticeData(practice.getId(), practice.getName(), 0);
            Map<Long, Integer> questionCount = new HashMap<>();
            List<PracticeQuestion> pqList = practiceQuestionDao.findByPracticeId(practice.getId());
            pqList.forEach(pq -> questionCount.put(pq.getId(), 0));
            for (Long classId :
                    classIds) {
                List<PracticeQuestionExercise> pqeList = practiceExerciseDao.selectListByCId(practice.getId(), classId);
                //分组Map<studentId, pqe>
                Map<Long, List<PracticeQuestionExercise>> pqeMap = pqeList.stream().collect(Collectors.groupingBy(PracticeQuestionExercise::getStudentId));
                for (Long studentId :
                        pqeMap.keySet()) {
                    List<PracticeQuestionExercise> practiceQuestionExercises = pqeMap.get(studentId);
                    //判断该学生是否完成该练习(所有题目均完成)
                    boolean flag = true;
                    for (PracticeQuestionExercise pqe :
                            practiceQuestionExercises) {
                        // 均与默认答案不相等
                        if (!PracticeEnum.EMPTY_EXERCISE_CONTENT.equals(pqe.getExerciseContent())
                                && !PracticeEnum.EMPTY_OPTION_CONTENT.equals(pqe.getExerciseContent())) {
                            questionCount.put(pqe.getPracticeQuestionId(), questionCount.get(pqe.getPracticeQuestionId()) + 1);
                        } else {
                            flag = false;
                        }
                    }
                    if (flag) {
                        practiceData.setFinishCount(practiceData.getFinishCount() + 1);
                    }
                }
            }
            pqList.forEach(pq -> practiceData.putPracticeQuestionData(pq.getId(), pq.getName(), questionCount.getOrDefault(pq.getId(),0)));
            practiceDataList.add(practiceData);
        }
        return ResultDto.buildSuccessData(practiceDataList);
    }
}
