package com.anyview.dao;

import com.anyview.entity.Chapter;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Section;
import com.anyview.entity.SystemCourse;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;
import util.SimpleObjectFactory;

import java.util.*;
import java.util.stream.Collectors;

/**
 *
 * @author nbzw
 * @see KnowledgePointDao
 * @date 2021-10-16 11:17
 */

@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class KnowledgePointDaoTest {

    private KnowledgePoint knowledgePoint;
    private Chapter chapter;
    private Section section;
    @Autowired
    private KnowledgePointDao knowledgePointDao;
    @Autowired
    private ChapterDao chapterDao;
    @Autowired
    private SystemCourseDao systemCourseDao;
    @Autowired
    private SectionDao sectionDao;

    @Before
    public void before(){
        //添加知识点
        knowledgePoint = SimpleObjectFactory.getKnowledgePoint();
        //添加section
        section = SimpleObjectFactory.getSection();
        //添加chapter
        chapter = SimpleObjectFactory.getChapter();
        //添加systemCourse
        SystemCourse systemCourse = new SystemCourse();
        systemCourse.setName("测试题库");
        systemCourseDao.insert(systemCourse);
        chapter.setSystemCourseId(systemCourse.getId());
        chapterDao.insert(chapter);
        section.setChapterId(chapter.getId());
        sectionDao.insert(section);
        knowledgePoint.setSectionId(section.getId());
        knowledgePointDao.insert(knowledgePoint);
        //添加KnowledgePoint
    }

    @Test
    public void testFindByPage() {
        //空参数测试
        Map<String, Object> paramsMap = new HashMap<>(10);
        List<KnowledgePoint> knowledgePoints = knowledgePointDao.findByPage(paramsMap);
        System.out.println(knowledgePoints);
        //根据所有来查询
        paramsMap.put("name", knowledgePoint.getName());
        paramsMap.put("number", knowledgePoint.getNumber());
        paramsMap.put("anotherName", knowledgePoint.getAnotherName());
        paramsMap.put("chapterId", knowledgePoint.getChapterId());
        paramsMap.put("sectionId", knowledgePoint.getSectionId());
        paramsMap.put("id", knowledgePoint.getId());
        paramsMap.put("definition", knowledgePoint.getDefinition());
        paramsMap.put("degreeOfDifficulty", knowledgePoint.getDegreeOfDifficulty());
        paramsMap.put("requiredOfMastery", knowledgePoint.getRequiredOfMastery());
        paramsMap.put("sortPropertyName", "name");
        paramsMap.put("sortRule", "desc");
        knowledgePoints = knowledgePointDao.findByPage(paramsMap);
        Assert.assertEquals(1, knowledgePoints.size());
        Assert.assertEquals(knowledgePoint.getName(), knowledgePoints.get(0).getName());
        //测试排序
        Map<String, Object> params = new HashMap<>(10);
        params.put("sortPropertyName", "number");
        params.put("sortRule", "desc");
        knowledgePoints = knowledgePointDao.findByPage(params);
        for(int i = 0; i < knowledgePoints.size() - 1; i++){
            boolean flag = knowledgePoints.get(i).getNumber().compareTo(knowledgePoints.get(i + 1).getNumber()) >= 0;
            Assert.assertTrue(flag);
        }
    }

    @Test
    public void testFindBySectionId(){
        //测试有
        List<KnowledgePoint> knowledgePoints = knowledgePointDao.findBySectionId(knowledgePoint.getSectionId());
        for (KnowledgePoint k : knowledgePoints) {
            Assert.assertEquals(knowledgePoint.getSectionId(), k.getSectionId());
        }
        //测试无
        knowledgePoints = knowledgePointDao.findBySectionId(null);
        Assert.assertEquals(0, knowledgePoints.size());
    }

    @Test
    public void testFindByChapterNumbers() {
        List<String> list = new ArrayList<>();
        List<KnowledgePoint> knowledgePoints = knowledgePointDao.findByChapterNumbers(list);
        Assert.assertEquals(0, knowledgePoints.size());

        list.add(chapter.getNumber());
        list.add("00101");
        list.add("00102");
        knowledgePoints = knowledgePointDao.findByChapterNumbers(list);
        Assert.assertTrue(knowledgePoints.size() > 0);
        //判断是否查询到chapterNumber所关联的知识点
        int index =  knowledgePoints.stream()
                .map(KnowledgePoint::getName)
                .collect(Collectors.toList())
                .indexOf(knowledgePoint.getName());
        Assert.assertNotEquals(-1, index);
    }

    @Test
    public void testFindBySectionNumbers() {
        List<String> sectionNumbers = new LinkedList<>();
        List<KnowledgePoint> knowledgePoints = knowledgePointDao.findBySectionNumbers(sectionNumbers);
        Assert.assertEquals(0, knowledgePoints.size());
        sectionNumbers.add(section.getNumber());
        sectionNumbers.add("0010101");
        sectionNumbers.add("0010102");
        knowledgePoints = knowledgePointDao.findBySectionNumbers(sectionNumbers);
        Assert.assertTrue(knowledgePoints.size() > 0);
        //判断是否查询到sectionNumber所关联的知识点
        int index = knowledgePoints.stream()
                .map(KnowledgePoint::getName)
                .collect(Collectors.toList())
                .indexOf(knowledgePoint.getName());
        Assert.assertNotEquals(-1, index);
    }

    @Test
    public void testFindSectionIdByKnowledgePointId() {
        Long sectionId = knowledgePointDao.findSectionIdByKnowledgePointId(knowledgePoint.getId());
        Assert.assertEquals(section.getId(), sectionId);
        sectionId = knowledgePointDao.findSectionIdByKnowledgePointId(null);
        Assert.assertNull(sectionId);
    }

    @Test
    public void testFindKnowledgePointIdBySectionId() {
        List<Long> knowledgePointIds = knowledgePointDao.findKnowledgePointIdBySectionId(section.getId());
        Assert.assertEquals(1, knowledgePointIds.size());
        Assert.assertEquals(knowledgePoint.getId(), knowledgePointIds.get(0));
        knowledgePointIds = knowledgePointDao.findKnowledgePointIdBySectionId(null);
        Assert.assertEquals(0, knowledgePointIds.size());
    }


}
