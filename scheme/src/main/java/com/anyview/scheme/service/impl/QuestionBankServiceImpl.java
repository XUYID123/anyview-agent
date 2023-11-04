package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionEnum;
import com.anyview.constants.QuestionRedisConstants;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.entity.SaveQuestionsObj;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.*;
import com.anyview.scheme.service.excel.codequestion.CodeQuestionBankUtil;
import com.anyview.scheme.service.excel.coursedesignquestion.CourseDesignQuestionBankUtil;
import com.anyview.scheme.service.excel.labquestion.LabQuestionBankUtil;
import com.anyview.scheme.util.PublicUtil;
import com.anyview.scheme.util.RedisUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.pagehelper.PageHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author dada fzw
 * @date 2020/11/18-23:08
 */
@Slf4j
@Service
@Transactional
public class QuestionBankServiceImpl extends BaseServiceImpl<Long, QuestionBank> implements QuestionBankService {
    @Resource
    private QuestionBankDao questionBankDao;
    @Resource
    private QuestionDao questionDao;
    @Resource
    private QuestionBankAndSchoolDao questionBankAndSchoolDao;
    @Resource
    private SchemeContentTableDao schemeContentTableDao;
    @Resource
    private ExerciseDao exerciseDao;
    @Resource
    private PracticeQuestionService practiceQuestionService;
    @Resource
    private PracticeQuestionDao practiceQuestionDao;
    @Resource
    private QuestionService questionService;
    @Resource
    private LabQuestionService labQuestionService;
    @Resource
    private CourseDesignQuestionService courseDesignQuestionService;
    @Resource
    private LabQuestionDao labQuestionDao;
    @Resource
    private PublicUtil publicUtil;
    @Resource
    private RedisUtil redisUtil;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = questionBankDao;
    }

    @Override
    public AnyviewPageInfo<QuestionBank> findByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        List<QuestionBank> questionBanks;
        //判断是否要进行分页
        if (pageNumber != null && pageSize != null) {
            PageHelper.startPage(pageNumber, pageSize);
        }
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        params.put("user", userInfo);
        questionBanks = questionBankDao.findByPage(params);

        //判断这个角色是否的写
        questionBanks.forEach(questionBank -> questionBank.setIsWritable(publicUtil.canWriter(questionBank, questionBank.getSchoolId())));
        if (userInfo.isStudent()) {
            //这里，判断是否是学生，如果，
            log.warn("用户:{}，职位:{}，由于不是老师或管理员，无法获取题库", userInfo.getName(), userInfo.getRoleId());
            throw new RuntimeException("无法获取角色，或者角色是学生");
        }
        return new AnyviewPageInfo<>(questionBanks);
    }

    @Override
    public String insertQuestionBank(File zip, QuestionBank questionBank, UserInfo userInfo, List<Long> schoolIds) {
        questionBank.setSchoolId(userInfo.getSchoolId());
        try {
            //判断是否允许保存题目 判断重名现象
            judgeIfRepeatQuestionBankName(questionBank.getName(), questionBank.getId());
            //根据schoolIds的长度修改题库中公开程度
            questionBank.setPublicLevel(publicUtil.getRealPublicLevel(questionBank.getPublicLevel(), schoolIds));
            //设置题库中的基本信息
            questionBank.setCreatedUserData(userInfo);
            questionBank.setUpdatedUserData(userInfo);
            //添加题库入数据库
            questionBankDao.insert(questionBank);
            //添加公开学校
            insertPublicSchool(questionBank, schoolIds, userInfo);
            if (Objects.isNull(zip)) {
                return "添加成功";
            }
            //判断是否符合编程题库和和练习题库的规则，练习题库不需要添加zip
            return parseZipAndSaveQuestions(questionBank, zip, schoolIds, userInfo);
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统异常");
        }
    }

    @Override
    public String updateQuestionBank(File zip, QuestionBank questionBank, UserInfo userInfo, List<Long> schoolIds) {
        try {
            questionBank.setSchoolId(userInfo.getSchoolId());
            Long questionBankId = questionBank.getId();
            //判断是否允许保存题目 判断重名现象
            judgeIfRepeatQuestionBankName(questionBank.getName(), questionBankId);
            //根据schoolIds的长度修改题库中公开程度
            questionBank.setPublicLevel(publicUtil.getRealPublicLevel(questionBank.getPublicLevel(), schoolIds));
            questionBank.setUpdatedUserData(userInfo);
            //题库类型不可改变
            questionBank.setKind(null);
            questionBankDao.update(questionBank);
            //先删除该所有原先有的关联信息 再根据公开程度判断修改中间表信息
            questionBankAndSchoolDao.deleteRelBetweenBankAndSchools(questionBankId);
            //部分公开的时候添加单一关系
            insertPublicSchool(questionBank, schoolIds, userInfo);
            if (Objects.isNull(zip)) {
                return "更新成功";
            }

            QuestionBank checkBank = questionBankDao.find(questionBank.getId());
            //更新题目
            return parseZipAndSaveQuestions(checkBank, zip, schoolIds, userInfo);
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统异常");
        }
    }

    private String parseZipAndSaveQuestions(QuestionBank questionBank, File zip, List<Long> schoolIds, UserInfo userInfo) throws IOException {
        //更新题目
        if (questionBank.getKind().equals(QuestionEnum.questionKind.CODE_QUESTION.getValue())) {
            //获取题目列表
            List<Question> questions = CodeQuestionBankUtil.getQuestionsFromMultipartFile(zip, questionBank);
            //检测题目重名问题
            checkRepeatCodeQuestionName(questions.stream().map(Question::getName).collect(Collectors.toList()));
            //并添加入数据库 并返回数据
            return saveCodeQuestions(questionBank, schoolIds, questions);
        }
        if (questionBank.getKind().equals(QuestionEnum.questionKind.LAB_QUESTION.getValue())) {
            //解析实验题列表
            List<LabQuestionDto> labQuestionDtos = LabQuestionBankUtil.getQuestionsFromMultipartFile(zip, questionBank);
            checkRepeatCodeQuestionName(labQuestionDtos.stream().map(LabQuestionDto::getName).collect(Collectors.toList()));
            return saveLabQuestions(questionBank, schoolIds, labQuestionDtos);
        }
        if (questionBank.getKind().equals(QuestionEnum.questionKind.Course_Design_QUESTION.getValue())) {
            // 目前大致同实验题
            // 根据excel和html 解析课程设计题
            List<CourseDesignQuestionDto> courseDesignQuestionDtos = CourseDesignQuestionBankUtil.getQuestionsFromMultipartFile(zip, questionBank);
            //检测题目重名问题
            checkRepeatCodeQuestionName(courseDesignQuestionDtos.stream().map(CourseDesignQuestionDto::getName).collect(Collectors.toList()));
            return saveCourseDesignQuestions(questionBank, schoolIds, courseDesignQuestionDtos);
        }
        return "该题库类型无需添加压缩包";
    }

    /**
     * 批量删除题目注意返回的是删除的题目数量
     *
     * @param ids 题库id
     * @return 删除的题目数量
     */
    @Override
    public Long deleteAll(List<Long> ids) {
        //判断测试表和作业表中是否有使用中的题库
        Long count = 0L;
        for (Long id : ids) {
            QuestionBank questionBank = questionBankDao.find(id);
            //如果是练习题库，那么需要手动删除关联信息，和练习题之间无外键
            if (questionBank.getKind().equals(QuestionEnum.questionKind.PRACTICE_QUESTION.getValue())) {
                //删除题库获取题库下的练习题
                List<Long> practiceQuestionIds = practiceQuestionDao.findIdByQuestionBankId(id);
                practiceQuestionService.deletes(practiceQuestionIds);
                //删除练习题库
                int i = questionBankDao.delete(id).intValue();
                count += i;
            }
            if (questionBank.getKind().equals(QuestionEnum.questionKind.CODE_QUESTION.getValue())) {
                if (exerciseDao.countExercisesByQuestionIdOrBankId(null, id) != 0 ||
                        schemeContentTableDao.countSchemeByQuestionIdOrBankId(null, id) != 0) {
                    QuestionBank bank = questionBankDao.find(id);
                    throw new RuntimeException("题库[" + bank.getName() + "]中包含题目正在被使用正在被使用中，不能删除！");
                }
                count += questionDao.deleteByBankId(id);
            }
        }
        super.deleteAll(ids);
        return count;
    }

    void insertPublicSchool(QuestionBank questionBank, List<Long> schoolIds, UserInfo userInfo) {
        Long questionBankId = questionBank.getId();
        //部分公开的时候添加单一关系
        if (questionBank.getPublicLevel().equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            //添加题库和题目关联信息
            questionBankAndSchoolDao.insertRelBetweenBankAndSchools(questionBankId, schoolIds);
        }
        //本校公开的时候添加单一关系
        if (questionBank.getPublicLevel().equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            //判断是否是超级管理员，如果是超级管理员则没有本校公开
            questionBankAndSchoolDao.insertRelBetweenBankAndSchools(questionBankId, Collections.singletonList(userInfo.getSchoolId()));
        }
    }

    /**
     * 保存题目
     *
     * @param questions    解析获取的题目列表
     * @param questionBank 题目对应的题库
     * @param schoolIds    题目对应部分公开的大学id
     * @return 用于传给前端的字符串内容
     */
    private String saveCodeQuestions(QuestionBank questionBank, List<Long> schoolIds, List<Question> questions) {
        SaveQuestionsObj saveQuestionsObj = questionService.saveQuestions(questionBank, schoolIds, questions);
        Integer updateNum = saveQuestionsObj.getUpdateNum();
        List<Question> updateQuestionList = saveQuestionsObj.getUpdateQuestionList();
        StringBuilder stringBuilder = new StringBuilder("题库导入成功，共导入" + questions.size() + "道题目（其中更新了" + updateNum + "道题目）");
        if (updateQuestionList != null && updateQuestionList.size() != 0) {
            stringBuilder.append("，需要更新的题目有");
        }
        updateQuestionList.forEach(updateQuestion -> {
            stringBuilder.append(" " + updateQuestion.getName());
        });
        return stringBuilder.toString();
    }

    /**
     * 保存实验题目
     */
    private String saveLabQuestions(QuestionBank questionBank, List<Long> schoolIds, List<LabQuestionDto> questions) throws JsonProcessingException {
        Integer updateNum = labQuestionService.saveQuestions(questionBank, schoolIds, questions);
        return "题库导入成功，共导入" + questions.size() + "道题目（其中更新了" + updateNum + "道题目）";
    }

    /**
     * 保存课程设计题目
     *
     * @param questions    解析获取的题目列表
     * @param questionBank 题目对应的题库
     * @param schoolIds    题目对应部分公开的大学id
     * @return 用于传给前端的字符串内容
     */
    private String saveCourseDesignQuestions(QuestionBank questionBank, List<Long> schoolIds, List<CourseDesignQuestionDto> questions) {
        Integer updateNum = courseDesignQuestionService.saveQuestions(questionBank, schoolIds, questions);
        return "题库导入成功，共导入" + questions.size() + "道题目（其中更新了" + updateNum + "道题目）";
    }

    /**
     * 检测解析生成的题目中是否出现同名现象
     */
    private void checkRepeatCodeQuestionName(List<String> names) {
        //判断生成的题目中是否出现重名题目
        int questionSize = names.size();
        for (int i = 0; i < questionSize; i++) {
            String questionName = names.get(i);
            for (int j = i + 1; j < questionSize; j++) {
                if (names.get(j).equals(questionName)) {
                    throw new RuntimeException("解析生成的题目中出现重名题目[" + questionName + "]");
                }
            }
        }
    }


    /**
     * 判断题库名称是否重复
     *
     * @param bankName 题库名称
     * @param bankId   题库id
     */
    @Override
    public Boolean ifQuestionBankNameContain(String bankName, Long bankId) {
        QuestionBank findBank = super.find("name", bankName);
        //找不到说明没有对应题库
        if (findBank == null) {
            return false;
        }
        //找到了对应题库其对应的id与传入id不相同，则说明有冲突（更新冲突和添加冲突）
        return !findBank.getId().equals(bankId);
    }

    /**
     * 判断题库名称是否重复 重复则抛出异常
     *
     * @param bankName 题库名称
     * @param bankId   题库id
     */
    private void judgeIfRepeatQuestionBankName(String bankName, Long bankId) {
        if (ifQuestionBankNameContain(bankName, bankId)) {
            throw new RuntimeException("已存在同名题库");
        }
    }


    @Override
    public QuestionBank findDetailQuestionBank(Long id) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        QuestionBank questionBank = super.find(id);
        //获取公开学校
        if (questionBank.getPublicLevel().equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            //判断是否是教师，且不在该校内，则报错
            if (userInfo.isTeacher() || userInfo.isSchoolManager()) {
                String pattern = "(,)?" + userInfo.getSchoolId().toString() + "(,)?";
                if (!questionBank.getSchoolIdsString().matches(pattern)) {
                    throw new RuntimeException("无权限获取该题库");

                }
            }
        }
        String schoolIdsString = questionBank.getSchoolIdsString();
        List<String> stringList = new LinkedList<>();
        if (schoolIdsString != null) {
            stringList = Arrays.asList(schoolIdsString.split(","));
        }
        List<Long> schoolIds = new ArrayList<>();
        for (String s : stringList) {
            schoolIds.add(Long.parseLong(s));
        }
        //判断是否可写
        questionBank.setIsWritable(publicUtil.canWriter(questionBank, questionBank.getSchoolId()));
        questionBank.setSchoolIds(schoolIds);
        return questionBank;
    }


    @Override
    public void deleteCache(Long questionBankId) {
        //检验题库类型
        QuestionBank questionBank = questionBankDao.find(questionBankId);
        if (QuestionEnum.questionKind.LAB_QUESTION.getValue().equals(questionBank.getKind())) {
            //获取所有题目
            List<Long> labQuestionIds = labQuestionDao.findIdByBankId(questionBankId);
            for (Long questionId : labQuestionIds) {
                //更新需要删除练习题缓存
                redisUtil.hDelByKeyAndPreHkey(QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE, questionId + "_");
                log.info("已删除实验题[" + questionId + "]缓存");
            }
        }
    }

}
