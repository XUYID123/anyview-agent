package util;

import com.anyview.dto.User;
import com.anyview.entity.*;

import javax.xml.crypto.Data;
import java.util.Date;

/**
 * 获取一个简单的对象
 * 用于测试
 * @author nbzw
 * @date 2021-10-17 20:34
 */
public class SimpleObjectFactory {

    public static KnowledgePoint getKnowledgePoint() {
        KnowledgePoint knowledgePoint = new KnowledgePoint();
        knowledgePoint.setName("测试知识点");
        knowledgePoint.setNumber("9999");
        knowledgePoint.setDefinition("测试知识点的定义");
        knowledgePoint.setRemark("测试知识点的评论");
        knowledgePoint.setAnotherName("测试知识点其他名称");
        knowledgePoint.setRequiredOfMastery(1);
        knowledgePoint.setDegreeOfDifficulty(1);
        return knowledgePoint;
    }

    public static Section getSection() {
        Section section = new Section();
        section.setName("测试section");
        section.setNumber("9999");
        section.setDegreeOfDifficulty(1);
        section.setRequiredOfMastery(1);
        return section;
    }

    public static Chapter getChapter() {
        Chapter chapter = new Chapter();
        chapter.setName("测试chapter");
        chapter.setNumber("9999");
        chapter.setDegreeOfDifficulty(1);
        chapter.setRequiredOfMastery(1);
        return chapter;
    }

    public static Question getQuestion() {
        Question question = new Question();
        question.setName("测试题目");
        question.setLanguage(1);
        question.setPublicLevel(1);
        question.setDifficulty(1);
        question.setContent("题目内容");
        question.setStuAnswer("学生答题模板");
        question.setCreatedDate(new Date());
        question.setUpdatedDate(new Date());
        question.setCreatePersonId(1L);
        question.setUpdatePersonId(1L);
        question.setCreatePersonRoleId(1L);
        question.setUpdatePersonRoleId(1L);
        question.setCreatedDate(new Date());
        question.setChapter(4);
        question.setIsRecursion(1);
        question.setEnabled(true);
        return question;
    }

    public static SystemCourse getSystemCourse() {
        SystemCourse systemCourse = new SystemCourse();
        systemCourse.setName("测试课程");
        return systemCourse;
    }

    public static QuestionBank getQuestionBank() {
        QuestionBank questionBank = new QuestionBank();
        questionBank.setName("测试题库");
        questionBank.setCreatedDate(new Date());
        questionBank.setUpdatedDate(new Date());
        questionBank.setPublicLevel(1);
        questionBank.setCreatePersonId(1L);
        questionBank.setCreatePersonRoleId(1L);
        questionBank.setUpdatePersonId(1L);
        questionBank.setUpdatePersonRoleId(1L);
        questionBank.setEnabled(true);
        return questionBank;
    }

}
