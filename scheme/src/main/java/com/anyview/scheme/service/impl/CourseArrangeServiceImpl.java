package com.anyview.scheme.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.entity.CourseArrange;
import com.anyview.entity.CourseArrangeAndScheme;
import com.anyview.entity.Scheme;
import com.anyview.scheme.service.*;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author pyc
 * @date 2020/11/10 21:35
 */
@Service
@Transactional
public class CourseArrangeServiceImpl extends BaseServiceImpl<Long, CourseArrange> implements CourseArrangeService {

	@Resource
	private CourseArrangeDao courseArrangeDao;

	@Resource
	private SchemeService schemeService;

	@Resource
	private QuestionService questionService;

	@Resource
	private LabQuestionService labQuestionService;

	@Resource
	private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

	@Resource
	private ClassService classService;

	@Resource
	private TeacherService teacherService;

	@Resource
	private CourseService courseService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = courseArrangeDao;
	}

	@Override
	public List<CourseArrange> findByClassId(Long classId) {
		return findList(CourseArrangeDao.PARAM_CLASS_ID, classId);
	}

	@Override
	public List<CourseArrange> findByTeacherId(Long teacherId) {
		return findList(CourseArrangeDao.PARAM_TEACHER_ID, teacherId);
	}

	@Override
	public List<CourseArrange> findByCourseId(Long courseId) {
		return findList(CourseArrangeDao.PARAM_COURSE_ID, courseId);
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		// 获取这个课程编排关联的所有作业表
		List<Scheme> schemeList = schemeService.findByCourseArrangeId(pk);

		// 遍历作业表List , 如果存在一个作业表的题目数量不为0 , 提示报错
		schemeList.forEach(scheme -> {
		    Long questionCount = 0L;
		    //检验scheme是实验题还是编程题
            if (scheme.getQuestionType().equals(QuestionEnum.questionKind.CODE_QUESTION.getValue())) {
                questionCount += questionService.findQuestionCountBySchemeId(scheme.getId());
            }
            if (scheme.getQuestionType().equals(QuestionEnum.questionKind.LAB_QUESTION.getValue())) {
                questionCount += labQuestionService.findQuestionCountBySchemeId(scheme.getId());
            }
			if (scheme.getQuestionType().equals(QuestionEnum.questionKind.Course_Design_QUESTION.getValue())) {
				questionCount += labQuestionService.findQuestionCountBySchemeId(scheme.getId());
			}
			// 如果这个作业表的题目数量大于0
			if (questionCount > 0L) {
				throw new RuntimeException("请先删除作业表\"" + scheme.getName() + "\"下的所有题目");
			}
		});
	}

	@Override
	public CourseArrange findByUniqueKey(
			Long classId,
			Long courseId
	) {
		Map<String, Object> params = new HashMap<>();
		params.put(CourseArrangeDao.PARAM_CLASS_ID, classId);
		params.put(CourseArrangeDao.PARAM_COURSE_ID, courseId);
		return find(params);
	}

	@Override
	public Map<String, Object> getDataById(Long id) {
		Map<String, Object> data = new HashMap<>();

		// 先获取实体信息
		CourseArrange courseArrange = find(id);

		// 实体
		data.put("courseArrange", courseArrange);

		// 班级相关的信息(班级-专业-学院-学校)
		data.putAll(classService.getDataById(courseArrange.getClassId()));

		// 教师信息
		data.put("teacher", teacherService.find(courseArrange.getTeacherId()));

		// 课程信息
		data.put("course", courseService.find(courseArrange.getCourseId()));

		// 作业表List
		data.put("schemeList", schemeService.findByCourseArrangeId(id).stream().filter(scheme -> scheme.getType() == 0).collect(Collectors.toList()));

		return data;
	}

	@Override
	public void insert(
			List<CourseArrange> courseArrangeList,
			Set<Long> schemeIds
	) {
		// 遍历即将要插入的课程编排List
		courseArrangeList.forEach(courseArrange -> {

			// 如果有要修改的课程编排的id (注: 这个List里面至多只有一个CourseArrange实例设置了非null的id属性)
			if (Objects.nonNull(courseArrange.getId())) {
				update(courseArrange);
			} else {
				// 获取这个班级原本就关联了的作业表
				List<Scheme> classSchemeList = schemeService.findByClassId(courseArrange.getClassId());

				// 遍历检查这个班级是否已存在这个作业表
				classSchemeList.forEach(classScheme -> {
					// 如果这个班级的作业表已经有了这个作业表
					if (schemeIds.contains(classScheme.getId())) {
						throw new RuntimeException("班级：["
                                + classService.find(courseArrange.getClassId()).getName()
                                + "]已存在作业表：[" + classScheme.getName() + "]");
					}
				});

				// 检查数据库中是否存在这个课程编排(根据唯一索引class-course)
				CourseArrange tmp = findByUniqueKey(courseArrange.getClassId(), courseArrange.getCourseId());

				if (tmp != null) {
					// 如果数据库中存在这个CourseArrange
					throw new RuntimeException(tmp.getClassName()
                            + "已存在课程编排：[课程：" + tmp.getCourseName()
                            + ", 教师：" + tmp.getTeacherName() + ", 学期：" + tmp.getTerm() + "]");
				}

				// 如果数据库中不存在 , 直接插入 , 必然会插入成功并生成自增id主键
				Assert.isTrue(insert(courseArrange) > 0, "插入课程编排失败");
			}

			// 插入课程编排与作业表的关系
			// 底层使用insert ignore , 防止插入出错
			schemeIds.stream()
					 .map(schemeId -> new CourseArrangeAndScheme(Objects.requireNonNull(courseArrange.getId()), courseArrange.getClassId(), schemeId))
					 .forEach(courseArrangeAndSchemeService::insert);

		});
	}

}
