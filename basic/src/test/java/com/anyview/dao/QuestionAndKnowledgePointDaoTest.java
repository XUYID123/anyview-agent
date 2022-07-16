package com.anyview.dao;

import com.anyview.entity.*;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;
import util.SimpleObjectFactory;

/**
 * @author nbzw
 * @see QuestionAndKnowledgePointDao
 * @date 2021-10-17 20:27
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class QuestionAndKnowledgePointDaoTest {

    @Autowired
    private QuestionAndKnowledgePointDao questionAndKnowledgePointDao;
    @Autowired
    private KnowledgePointDao knowledgePointDao;
    @Autowired
    private QuestionDao questionDao;
    @Autowired
    private ChapterDao chapterDao;
    @Autowired
    private SectionDao sectionDao;
    @Autowired
    private SystemCourseDao systemCourseDao;
    @Autowired
    private QuestionBankDao questionBankDao;

    private QuestionAndKnowledgePoint questionAndKnowledgePoint;
    @Before
    public void before() {
        //添加知识点
        SystemCourse systemCourse = SimpleObjectFactory.getSystemCourse();
        Chapter chapter = SimpleObjectFactory.getChapter();
        Section section = SimpleObjectFactory.getSection();
        KnowledgePoint knowledgePoint = SimpleObjectFactory.getKnowledgePoint();
        QuestionBank questionBank = SimpleObjectFactory.getQuestionBank();
        Question question = SimpleObjectFactory.getQuestion();

        systemCourseDao.insert(systemCourse);
        chapter.setSystemCourseId(systemCourse.getId());
        chapterDao.insert(chapter);
        section.setChapterId(chapter.getId());
        sectionDao.insert(section);
        knowledgePoint.setSectionId(section.getId());
        knowledgePointDao.insert(knowledgePoint);
        questionBankDao.insert(questionBank);
        question.setBankId(questionBank.getId());
        questionDao.insert(question);

        questionAndKnowledgePoint = new QuestionAndKnowledgePoint();
        questionAndKnowledgePoint.setKid(knowledgePoint.getId());
        questionAndKnowledgePoint.setPid(question.getId());
        questionAndKnowledgePointDao.insert(questionAndKnowledgePoint);
    }
    @Test
    public void  testCountRelationNum() {
        Integer count = questionAndKnowledgePointDao.countRelationNum(questionAndKnowledgePoint.getKid());
        Assert.assertEquals(new Integer(1),  count);

        count = questionAndKnowledgePointDao.countRelationNum(null);
        Assert.assertEquals(new Integer(0), count);
    }

}
