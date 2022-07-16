package com.anyview.scheme.service.knowledgepoint.receiver;

import com.anyview.dao.ChapterDao;
import com.anyview.dao.SystemCourseDao;
import com.anyview.entity.Chapter;
import com.anyview.entity.SystemCourse;
import com.anyview.scheme.service.excel.knowledgepoint.receiver.ChapterReceiver;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author nbzw
 * @date 2021-10-26 16:35
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class ChapterReceiverTest {
    @Autowired
    private SystemCourseDao systemCourseDao;
    @Autowired
    private ChapterDao chapterDao;

    private SystemCourse systemCourse;
    @Before
    public void before(){
        systemCourse = new SystemCourse();
        systemCourse.setName("测试");
        systemCourseDao.insert(systemCourse);
    }

    @Test
    public void testInsert(){
        ChapterReceiver chapter = new ChapterReceiver();
        chapter.setNumber("99999");
        chapter.setSystemCourseId(systemCourse.getId());
        chapter.setRequiredOfMastery(5);
        chapter.setName("测试章");
        chapter.setDegreeOfDifficulty(5);
        chapterDao.insert(chapter);
    }
}
