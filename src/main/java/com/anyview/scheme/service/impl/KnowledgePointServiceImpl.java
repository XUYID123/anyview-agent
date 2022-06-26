package com.anyview.scheme.service.impl;

import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.KnowledgePointRelationDto;
import com.anyview.scheme.model.map.KnowledgePointEdge;
import com.anyview.scheme.model.map.KnowledgePointMapDto;
import com.anyview.scheme.model.map.KnowledgePointNode;
import com.anyview.scheme.service.ChapterService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.SectionService;
import com.anyview.scheme.service.SystemCourseService;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.dozer.DozerBeanMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author pyc fzw
 * @date 2020/11/7 17:45
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class KnowledgePointServiceImpl extends BaseServiceImpl<Long, KnowledgePoint> implements KnowledgePointService {

	@Resource
	private KnowledgePointDao knowledgePointDao;
    @Resource
    private QuestionAndKnowledgePointDao questionAndKnowledgePointDao;
    @Resource
    private SectionDao sectionDao;
    @Resource
    private ChapterDao chapterDao;
	@Resource
	private SystemCourseService systemCourseService;
	@Resource
	private ChapterService chapterService;
	@Resource
	private SectionService sectionService;
	@Resource
	private KnowledgePointRelationDao knowledgePointRelationDao;



	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = knowledgePointDao;
	}

    /**
     * 重写findByPage
     * 需要向查询到的知识点中添加知识点关联的题目的数量
     */
	@Override
    public PageInfo<KnowledgePoint> findByPage(AnyviewPageable anyviewPageable){
	    //判断是否可分页
		if (anyviewPageable.isPageable()) {
			PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
		}
		//获取知识点
		PageInfo<KnowledgePoint> page = new AnyviewPageInfo<>(knowledgePointDao.findByPage(anyviewPageable.getParams()));
		//向知识点中添加关联的题目数量，和先修知识点名称
		for(KnowledgePoint knowledgePoint : page.getList()){
			knowledgePoint.setRelationNum(questionAndKnowledgePointDao.countRelationNum(knowledgePoint.getId()));
            List<String> beforeLearnNames = knowledgePointRelationDao.findBeforeLearnKnowledgePointNames(knowledgePoint.getId());
            knowledgePoint.setBeforeLearnKnowledgePointNames(beforeLearnNames);
		}
		return page;
	}

	@Override
	public List<KnowledgePoint> findBySectionId(Long sectionId) {
		return knowledgePointDao.findBySectionId(sectionId);
	}

    @Override
    public String deletes(Long[] knowledgePointIds) {
	    //检测是否有被题库关联
	    checkIsByCited(knowledgePointIds);
        //没有关联就删除
        Set<Long> sectionIds = new HashSet<>();
        for (Long knowledgePointId : knowledgePointIds) {
            //找到对应的节id
            sectionIds.add(knowledgePointDao.findSectionIdByKnowledgePointId(knowledgePointId));
            knowledgePointDao.delete(knowledgePointId);
        }
        //判断节下面有没有知识点，如果没有就把该节删除
        Set<Long> chapterIds = new HashSet<>();
        for (Long sectionId : sectionIds) {
            if (knowledgePointDao.findKnowledgePointIdBySectionId(sectionId).size() == 0){
                chapterIds.add(sectionDao.findChapterIdBySectionId(sectionId));
                sectionService.delete(sectionId);
            }
        }
        //判断这些章下面又没有节，如果没有则删除该章
        for (Long chapterId : chapterIds) {
            if (sectionDao.findSectionIdByChapterId(chapterId).size() == 0) {
                chapterDao.delete(chapterId);
            }
        }
        return "删除成功";
    }

    /**
     * 检测知识点是否被引用
     */
    private void checkIsByCited(Long[] knowledgePointIds){
        for (Long id : knowledgePointIds) {
            Integer relationNum = questionAndKnowledgePointDao.countRelationNum(id);
            //判断是否存在题目引用了该知识点
            if (relationNum != null && relationNum > 0) {
                //查找该知识点具体信息
                KnowledgePoint knowledgePoint = find(id);
                String msg = "请先删除使用了编号为" + knowledgePoint.getNumber() + "的知识点: " + knowledgePoint.getName() + " 的所有题目";
                throw new RuntimeException(msg);
            }
        }
    }

    @Override
	public List<Map<String,Object>> getKnowledgePointTree() {
		//获取所有的课程
		List<SystemCourse> courses = systemCourseService.findAll();
		//获取所有的章
		List<Chapter> chapters = chapterService.findAll();
		//获取所有的节
		List<Section> sections = sectionService.findAll();
		//获取所有的知识点
		List<KnowledgePoint> knowledgePoints = this.findAll();

		//由课程-章-节-知识点 逐步填充
		List<Map<String,Object>> courseMaps = new LinkedList<>();
		for (SystemCourse course : courses) {
			Map<String,Object> courseMap = new HashMap<>(2);
			courseMaps.add(courseMap);

			courseMap.put("name",course.getName());

			List<Map<String,Object>> chapterMaps = new LinkedList<>();
			courseMap.put("chapters",chapterMaps);
			//获取对应课程id的章
			for (Chapter chapter : chapters) {
				if (chapter.getSystemCourseId().equals(course.getId())) {
					Map<String,Object> chapterMap = new HashMap<>(2);
					chapterMaps.add(chapterMap);

					chapterMap.put("name",chapter.getName());

					List<Map<String,Object>> sectionMaps = new LinkedList<>();
					chapterMap.put("sections",sectionMaps);
					//获取对应章id的节
					for (Section section : sections) {
						if (section.getChapterId().equals(chapter.getId())) {
							Map<String,Object> sectionMap = new HashMap<>(2);
							sectionMaps.add(sectionMap);

							sectionMap.put("name",section.getName());
							List<Map<String,Object>> knowledgePointsMaps = new LinkedList<>();
							sectionMap.put("knowledgePoints",knowledgePointsMaps);

							//获取对应节id的知识点
							for (KnowledgePoint knowledgePoint : knowledgePoints) {
								if (knowledgePoint.getSectionId().equals(section.getId())) {
									Map<String,Object> knowledgePointMap = new HashMap<>(3);
									knowledgePointsMaps.add(knowledgePointMap);

									knowledgePointMap.put("id",knowledgePoint.getId());
									knowledgePointMap.put("name",knowledgePoint.getName());
									knowledgePointMap.put("number",knowledgePoint.getNumber());
								}
							}

						}
					}
				}
			}
		}
		return courseMaps;
	}

    @Override
    public KnowledgePointMapDto getKnowledgePointMapBySystemCourseIds(List<Long> systemCourseIds) {
        //获取所有的知识点边
        DozerBeanMapper mapper = new DozerBeanMapper();
        List<KnowledgePointRelation> knowledgePointRelations = knowledgePointRelationDao.findBySystemCourseIds(systemCourseIds);
        List<KnowledgePointEdge> edges = knowledgePointRelations.stream()
                .map(x -> mapper.map(x, KnowledgePointEdge.class))
                .collect(Collectors.toList());
        //获取知识点节点
        List<KnowledgePoint> knowledgePoints = new LinkedList<>();
        for (Long systemCourseId:systemCourseIds) {
            Map<String, Object> params = Collections.singletonMap("systemCourseId", systemCourseId);
            knowledgePoints.addAll(knowledgePointDao.findByParams(params));
        }
        List<KnowledgePointNode> nodes = knowledgePoints.stream().map(x -> mapper.map(x,KnowledgePointNode.class)).collect(Collectors.toList());
        return new KnowledgePointMapDto(nodes, edges);
    }

    @Override
    public KnowledgePointRelationDto getRelationKnowledgePoint(Long id) {
        List<KnowledgePoint> beforeLearnKnowledgePoints = knowledgePointDao.findBeforeLearnKnowledgePoint(id);
        List<KnowledgePoint> afterLearnKnowledgePoints = knowledgePointDao.findAfterLearnKnowledgePoint(id);
        return new KnowledgePointRelationDto(beforeLearnKnowledgePoints, afterLearnKnowledgePoints);
    }

    @Override
    public String updateBeforeLearn(Long id, Long oldBeforeLearnId, Long newBeforeLearnId) {
        //判断要更新的知识点后修是否存在
        KnowledgePointRelation knowledgePointRelation = new KnowledgePointRelation();
        knowledgePointRelation.setAfterLearnId(id);
        knowledgePointRelation.setBeforeLearnId(newBeforeLearnId);
        int count = knowledgePointRelationDao.count(knowledgePointRelation);
        if (count > 0) {
            return "该先修关系已存在";
        }
        //更新先修
        int updateSize = knowledgePointRelationDao.updateBeforeLearn(id, oldBeforeLearnId, newBeforeLearnId);
        if (updateSize > 0) {
            return "更新先修成功";
        } else {
            return "更新失败";
        }
    }

    @Override
    public String updateAfterLearn(Long id, Long oldAfterLearnId, Long newAfterLearnId) {
        KnowledgePointRelation knowledgePointRelation = new KnowledgePointRelation();
        knowledgePointRelation.setAfterLearnId(newAfterLearnId);
        knowledgePointRelation.setBeforeLearnId(id);
        int count = knowledgePointRelationDao.count(knowledgePointRelation);
        if (count > 0) {
            return "该后修关系已存在";
        }
        //更新后修
        int updateSize = knowledgePointRelationDao.updateAfterLearn(id, oldAfterLearnId, newAfterLearnId);
        if (updateSize > 0) {
            return "更新后修成功";
        } else {
            return "更新失败";
        }
    }

    @Override
    public String deleteRelation(Long beforeLearnId, Long afterLearnId) {
        KnowledgePointRelation knowledgePointRelation = new KnowledgePointRelation();
        knowledgePointRelation.setBeforeLearnId(beforeLearnId);
        knowledgePointRelation.setAfterLearnId(afterLearnId);
        int count = knowledgePointRelationDao.delete(knowledgePointRelation);
        if (count > 0) {
            return "删除成功";
        } else {
            return "删除失败";
        }
    }

    @Override
    public String insertBeforeLearn(Long id, List<Long> beforeLearnIds) {
        int c = knowledgePointRelationDao.countBeforeLearns(id, beforeLearnIds);
        if (c > 0) {
            return "数据库中已含有该关系";
        }
        int count = knowledgePointRelationDao.insertBeforeLearns(id, beforeLearnIds);
        if (count > 0) {
            return "添加成功";
        } else {
            return "添加失败";
        }
    }

    @Override
    public String insertAfterLearn(Long id, List<Long> afterLearnIds) {
        int c = knowledgePointRelationDao.countAfterLearns(id, afterLearnIds);
        if (c > 0) {
            return "数据库中已还含有该关系";
        }
        int count = knowledgePointRelationDao.insertAfterLearns(id, afterLearnIds);
        if (count > 0) {
            return "添加成功";
        } else {
            return "添加失败";
        }
    }

    @Override
    public void knowledgePointsIsExist (List<KnowledgePoint> knowledgePoints) {
        boolean flag = true;
        StringBuilder massage = new StringBuilder();
        //判断知识点集合是否存在
        //判断是否存在的知识点集合
        for (KnowledgePoint knowledgePoint : knowledgePoints) {
            Map<String,Object> map = new HashMap<>(2);
            map.put("number", knowledgePoint.getNumber());
            map.put("id", knowledgePoint.getId());
            List<KnowledgePoint> points = knowledgePointDao.findByParams(map);
            if (points.size() <= 0) {
                //知识点不存在则添加信息
                massage.append("number为[").
                        append(knowledgePoint.getNumber()).
                        append("]的知识点不存在\n");
                flag = false;
            }
        }
        if (!flag) {
            throw new RuntimeException(massage.toString());
        }
    }

    @Override
    public List<KnowledgePoint> setKnowledgePointByNumbers(List<KnowledgePoint> knowledgePoints) {
        List<KnowledgePoint> knowledgePointListWithConcreteContent = new LinkedList<>();
        knowledgePoints.forEach(knowledgePoint -> {
            String number = knowledgePoint.getNumber();
            //根据excel表格中知识点的编号获取知识点
            //从数据库中找是否有该知识点 若没有则报错 有则获取到并添加到新列表
            KnowledgePoint knowledgeFindByNumber = super.find("number",number);
            if (knowledgeFindByNumber == null) {
                throw new RuntimeException("找不到编号为["+ number +"]的知识点");
            }
            //赋值原先的权重
            knowledgeFindByNumber.setWeight(knowledgePoint.getWeight());
            knowledgePointListWithConcreteContent.add(knowledgeFindByNumber);
        });
        //重新赋值
        return knowledgePointListWithConcreteContent;
    }


}
