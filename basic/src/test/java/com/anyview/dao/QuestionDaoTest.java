package com.anyview.dao;

import com.anyview.entity.Question;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author fzw
 * @date 2021-11-08 20:18
 */
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class QuestionDaoTest {

    @Autowired
    private QuestionDao questionDao;
    @Test
    public void testUpdate() {
        Question question = new Question();
        question.setId(4530L);
        question.setIsRecursion(0);
        questionDao.update(question);
    }


}
