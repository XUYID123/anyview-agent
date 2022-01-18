package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.PracticeContentDao;
import com.anyview.dao.PracticeDao;
import com.anyview.dao.PracticeExerciseDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.PracticeScoreDto;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.service.ClassService;
import com.anyview.exam.service.PracticeService;
import com.anyview.exam.service.RedisService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.exam.util.RedisUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.time.Duration;
import java.util.*;

/**
 * @author zxd
 * @date 2021-11-13 16:35
 **/
@Service
@Slf4j
public class PracticeServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeService {

    @Resource
    private PracticeDao practiceDao;

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private PracticeExerciseDao practiceExerciseDao;

    @Resource
    private ClassService classService;

    @Resource
    private RedisService redisService;

    @Resource
    private RedisUtil redisUtil;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceDao;
    }

    /**
     * 分页查找练习列表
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

        if (checkNameIsSimilar(practice)) {
            return ResultDto.buildSimpleErrorMessage("该练习名已存在，请重新输入！");
        }
        // 防止恶意数据
        practice.setStatus(1);
        practice.setBeginTime(null);
        practice.setFinishTime(null);
        practice.setDuration(null);
        practice.setSubmitNumber(0);
        practice.setQuestionNumber(practice.getPracticeContents().size());
        Long insert = practiceDao.insert(practice);
        practice.getPracticeContents().forEach(e -> e.setPracticeId(practice.getId()));
        if(insert > 0){
            // 插入班级联系
            practiceDao.insertPracticeClass(practice.getId(), practice.getClassIds());
            // 插入题目联系
            practiceContentDao.insert(practice.getPracticeContents());
            return ResultDto.buildSuccessMessage("添加练习:'" + practice.getName() + "'成功！");
        }
        return ResultDto.buildSimpleErrorMessage("添加练习:'" + practice.getName() + "'失败！");
    }

    /**
     * 更新练习，包括修改班级关系、课程编排关系和题目关系
     * @param practice 练习实体
     */
    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> updatePractice(Practice practice) {
        Practice oldPractice = getOnePractice(practice.getId());

        if(oldPractice == null){
            return ResultDto.buildSimpleErrorMessage("找不到该练习!");
        }
        if(oldPractice.getStatus() != 1){
            return ResultDto.buildSimpleErrorMessage("已进行的练习无法被更改！");
        }
        // 练习名查重
        if(!practice.getName().equals(oldPractice.getName())){
            oldPractice.setName(practice.getName());
            if (checkNameIsSimilar(oldPractice)) {
                return ResultDto.buildSimpleErrorMessage("该练习名已存在，请重新输入！");
            }
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Date currentTime = new Date();
        // 防止修改
        practice.setUpdatedDate(currentTime);
        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());
        practice.setDuration(null);
        practice.setStatus(1);
        practice.setBeginTime(null);
        practice.setFinishTime(null);
        // 删除原有班级关系
        practiceDao.deleteAllPracticeClass(practice.getId());
        // 重新插入班级关系
        practiceDao.insertPracticeClass(practice.getId(), practice.getClassIds());

        practice.getPracticeContents().forEach(e -> e.setPracticeId(practice.getId()));
        // 删除所有题目联系
        practiceContentDao.deleteAllByPracticeId(practice.getId());
        // 插入新的题目联系
        practiceContentDao.insert(practice.getPracticeContents());
        Integer questionNumber = getQuestionNumber(practice.getId());
        // 重置题目数
        practice.setQuestionNumber(questionNumber);
        log.info("练习:'{}'被修改, 操作人:'{}'", practice.getId(), user.getId());
        return update(practice) > 0 ? ResultDto.buildSuccessMessage("修改练习:'" + practice.getName() + "'成功!")
                : ResultDto.buildSimpleErrorMessage("修改练习:'" + practice.getName() + "'失败，请联系相关管理员!");
    }

    /**
     * 有人交卷时自增提交人数
     * @param practiceId 练习id
     */
    @Override
    public void incrSubmitNumber(Long practiceId) {
        practiceDao.increSubmitNumber(practiceId);
    }

    /**
     * 获取某练习的题目数
     * @param practiceId 练习id
     * @return 某练习的题目数
     */
    @Override
    public Integer getQuestionNumber(Long practiceId) {
        return practiceDao.selectQuestionNumber(practiceId);
    }

    @Override
    public boolean checkNameIsSimilar(Practice practice) {
        Map<String, Object> param = new HashMap<>(3);
        param.put("name", practice.getName());
        param.put("createPersonId", practice.getIdOfCreatedBy());
        param.put("createPersonRoleId", practice.getRoleIdOfCreatedBy());

        List<Practice> byParams = practiceDao.findByParams(param);
        return byParams.size() > 0;
    }

    @Override
    public List<Practice> findByParams(Map<String, ?> params) {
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
    public ResultDto<?> deletePractice(Long id) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Date currentTime = new Date();
        Practice practice = getOnePractice(id);

        if(practice == null){
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        if(practice.getStatus() != 1){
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
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public ResultDto<?> publishPractice(Practice practice){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Practice oldPractice = getOnePractice(practice.getId());
        if(oldPractice == null){
            return ResultDto.buildSimpleErrorMessage("未找到该练习!");
        }
        if(oldPractice.getStatus() != 1){
            return ResultDto.buildSimpleErrorMessage("已进行的练习无法再次发布!");
        }

        Date currentTime = new Date();
        if(practice.getFinishTime().before(currentTime)){
            return ResultDto.buildSimpleErrorMessage("练习截止时间不得晚于当前时间!");
        }
        // 计算练习持续时长
        Duration between = Duration.between(currentTime.toInstant(), practice.getFinishTime().toInstant());
        oldPractice.setDuration((int) between.toMinutes());
        // 练习开始时间
        oldPractice.setBeginTime(currentTime);
        // 练习结束时间
        oldPractice.setFinishTime(practice.getFinishTime());
        oldPractice.setStatus(0);
        oldPractice.setIdOfUpdatedBy(user.getId());
        oldPractice.setRoleIdOfUpdatedBy(user.getRoleId());
        oldPractice.setUpdatedDate(currentTime);
        redisService.setIfAbsent(RedisConstants.PRACTICE_STATUS_PREFIX_KEY + practice.getId(),
                         RedisConstants.LOCK_KEY_VALUE, between.toMillis() / 1000);
        log.info("练习:'{}'被发布, 操作人:'{}'", practice.getId(), user.getId());
        return update(oldPractice) > 0 ? ResultDto.buildSuccessMessage("发布练习:'" + oldPractice.getName() + "'成功！")
                : ResultDto.buildSimpleErrorMessage("发布练习:'" + oldPractice.getName() + "'失败, 请联系相关管理员!");
    }

    /**
     * 手动结束练习
     * @param practiceId 练习id
     * @return 成功 > 0
     */
    @Override
    public ResultDto<?> finishPractice(Long practiceId) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Practice practice = getOnePractice(practiceId);

        if(practice == null){
            return ResultDto.buildSimpleErrorMessage("未找到该练习!");
        }

        if(practice.getStatus() != 0){
            return ResultDto.buildSimpleErrorMessage("该练习未开始或已结束!");
        }

        Date currentTime = new Date();
        // 练习结束时间
        practice.setFinishTime(currentTime);
        // 计算练习时长
        Duration between = Duration.between(practice.getBeginTime().toInstant(), practice.getFinishTime().toInstant());
        practice.setDuration((int) between.toMinutes());
        practice.setStatus(2);

        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());
        practice.setUpdatedDate(currentTime);
        redisService.delete(RedisConstants.PRACTICE_STATUS_PREFIX_KEY + practiceId);
        log.info("练习:'{}'被手动结束, 操作人:'{}'", practice.getId(), user.getId());

        return update(practice) > 0 ? ResultDto.buildSimpleErrorMessage("结束练习:'" + practice.getName() + "'成功!")
                : ResultDto.buildSimpleErrorMessage("结束练习:'" + practice.getName() + "'失败，请联系相关管理员！");
    }

    @Override
    public ResultDto<?> delayPractice(Practice practice) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Practice oldPractice = getOnePractice(practice.getId());
        Date currentTime = new Date();
        int time = 0;
        if(oldPractice == null){
            return ResultDto.buildSimpleErrorMessage("练习不存在!");
        }
        if(oldPractice.getStatus() == 1){
            return ResultDto.buildSimpleErrorMessage("练习未开始!");
        }
        if(practice.getFinishTime().before(currentTime)){
            return ResultDto.buildSimpleErrorMessage("练习截止时间不得晚于当前时间!");
        }
        Duration nowBetween = Duration.between(currentTime.toInstant(), practice.getFinishTime().toInstant());
        oldPractice.setUpdatedDate(currentTime);
        oldPractice.setIdOfUpdatedBy(user.getId());
        oldPractice.setRoleIdOfUpdatedBy(user.getRoleId());
        if(oldPractice.getStatus() == 0){
            // 更改练习截至时间，计算练习持续时长
            Duration oldBetween = Duration.between(oldPractice.getBeginTime().toInstant(), oldPractice.getFinishTime().toInstant());
            Duration between = Duration.between(oldPractice.getBeginTime().toInstant(), practice.getFinishTime().toInstant());
            time = ((int)between.toMinutes() - (int)oldBetween.toMinutes());
            oldPractice.setDuration(oldPractice.getDuration() + time);
            redisService.expire(RedisConstants.PRACTICE_STATUS_PREFIX_KEY + practice.getId(), nowBetween.toMillis() / 1000);
        }else if(oldPractice.getStatus() == 2){
            // 重新修改为进行中
            oldPractice.setStatus(0);
            time = ((int)nowBetween.toMinutes());
            oldPractice.setDuration(oldPractice.getDuration() + time);

            redisUtil.set(RedisConstants.PRACTICE_STATUS_PREFIX_KEY + practice.getId(), RedisConstants.LOCK_KEY_VALUE, nowBetween.toMillis() / 1000);
        }
        if(time < 0){
            time = 0;
        }
        oldPractice.setFinishTime(practice.getFinishTime());
        log.info("练习:'{}'被手动延时'{}'分钟, 操作人:{}'", practice.getId(), time, user.getId());
        return update(oldPractice) > 0 ? ResultDto.buildSuccessMessage("练习延长'" + time +"'分钟!")
                : ResultDto.buildSimpleErrorMessage("延长练习失败, 请联系相关管理员!");
    }

    @Override
    public void changeStatusToFinish(Long practiceId) {
        Practice practice = find(practiceId);
        if(practice != null && practice.getStatus() != 1){
            // change practice status
            practice.setStatus(2);
            update(practice);
            log.info("练习:'{}'已结束, 最后操作人:'{}'", practice.getId(), practice.getIdOfUpdatedBy());
        }
    }

    /**
     * 更新练习分数和教师评论
     * @param practiceScoreDto 包含批改数据的传输对象
     * @return resultDto
     */
    @Override
    public ResultDto<?> updatePracticeScore(PracticeScoreDto practiceScoreDto) {
        PracticeQuestionExercise practiceExercise = practiceExerciseDao.findByStudentIdAndPracticeContentId(practiceScoreDto.getStudentId()
                , practiceScoreDto.getPracticeContentId());
        // 缺交练习，这种情况和测验缺考差不多
        if(practiceExercise == null){
            return ResultDto.buildSimpleErrorMessage("评分失败，所赋分值不合理!");
        }
        // 分值小于0或超过题目最大分值
        if(practiceScoreDto.getScore() < 0 || practiceScoreDto.getScore() > practiceExercise.getPracticeContent().getPoint()){
            return ResultDto.buildSimpleErrorMessage("评分失败，所赋分值不合理!");
        }
        practiceExercise.setScore(practiceScoreDto.getScore());
        practiceExercise.setIsCorrect(1);
        practiceExercise.setCorrectTime(new Date());
        boolean isCorrectSuccessfully = practiceExerciseDao.updateEvaluateResult(practiceExercise);
        if(isCorrectSuccessfully){
            log.info("修改学生'{}':题目'{}'为'{}'分成功！", practiceScoreDto.getStudentId()
                    , practiceExercise.getPracticeContent().getPracticeQuestionId()
                    , practiceExercise.getScore());
            return ResultDto.buildSuccessMessage("修改成功！");
        }
        return ResultDto.buildSimpleErrorMessage("修改失败，请联系管理员！");
    }

    private Practice getOnePractice(Long practiceId){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Map<String, Object> map = new HashMap<>(1);
        map.put("id", practiceId);
        List<Practice> practices = this.findByParams(map);
        if(practices == null || practices.size() == 0){
            return null;
        }
        Practice practice = practices.get(0);

        if(user.getRoleId().equals(EnumConstants.authorityEnum.teacher.getValue())){
            if(!user.getId().equals(practice.getIdOfCreatedBy())){
                return null;
            }
        }
        return practice;
    }

    @Override
    public Practice find(Long aLong) {
        Practice practice = super.find(aLong);
        practice.setClassEntities(classService.getByPracticeId(practice.getId()));
        return practice;
    }
}
