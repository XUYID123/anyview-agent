package com.anyview.scheme.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.anyview.constants.ExerciseVersionEnum;
import com.anyview.constants.QuestionEnum;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.dao.QuestionDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dao.StudentDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.scheme.service.*;
import com.anyview.scheme.service.excel.coursearrange.ExcelPersonCodeReceiver;
import com.anyview.scheme.service.excel.coursearrange.ExcelQuestionCodeReceiver;

import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.*;
import java.util.function.Function;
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

	@Resource
	private SchemeContentService schemeContentService;

	@Resource
	private ExerciseFeignService exerciseFeignService;

	@Resource
	private StudentDao studentDao;

	@Resource
	private QuestionDao questionDao;

	@Resource
	private StudentService studentService;

	@Resource
	private SchemeDao schemeDao;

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

    @Override
    public void getPersonCodeExcelByCourseArrangeId(ServletOutputStream outputStream, Long courseArrangeId) throws IOException {
		ObjectMapper objectMapper = new ObjectMapper();
		CourseArrange courseArrange = courseArrangeDao.find(courseArrangeId);
		// 判断是否开启导出导出
		if (courseArrange.getIsSaveMultipleVersionCode() != 1) {
			throw new RuntimeException("该课程编排：[课程：" + courseArrange.getCourseName() + "]未开启保存多版本代码，无法导出");
		}
		Map<String, Object> courseArrangeData = getDataById(courseArrangeId);
		List<Scheme> schemeList = (List<Scheme>) courseArrangeData.get("schemeList");
		if (schemeList == null || schemeList.size() < 1) {
			throw new RuntimeException("该课程编排：[课程：" + courseArrange.getCourseName() + "]没有设置作业表，无法导出");
		}
		Long classId = courseArrange.getClassId();
		for (Scheme scheme : schemeList) {
			Long schemeId = scheme.getId();
			List<Long> questionIdList = schemeContentService.findQuestionBySchemeId(schemeId);
			if (questionIdList == null || questionIdList.size() < 1) {
				throw new RuntimeException("该课程编排下的作业表：" + courseArrange.getSchemeNames() + "]没有设置题目，无法导出");
			}
			// 利用班级id查询学生
			List<Student> studentList = studentDao.findByClassId(classId);
			if (studentList == null || studentList.size() < 1) {
				throw new RuntimeException("该课程编排的班级：[" + courseArrange.getClassName() + "]没有学生， 无法导出");
			}
			ArrayList<ExerciseVersion> exerciseVersions = new ArrayList<>();
			for (Student student : studentList) {
				Long studentId = student.getId();
				for (Long questionId : questionIdList) {
					// 跨模块调用查询方法
					Integer cid = classId.intValue();
					Integer pid = questionId.intValue();
					Integer vid = schemeId.intValue();
					Integer sid = studentId.intValue();
					// 一次就是获取一个人的这一题的所有代码版本
					ResultDto<?> exerciseVersionList = exerciseFeignService.getExerciseVersionList(cid, pid, vid, sid);
					Object data = exerciseVersionList.getData();
					// 将远程调用所得数据进行类型转换
					List<ExerciseVersion> convertValue = objectMapper.convertValue(data, new TypeReference<List<ExerciseVersion>>() {});
					exerciseVersions.addAll(convertValue);
				}
			}
			if (exerciseVersions.size() < 1) {
				throw new RuntimeException("经查询，该课程编排：[课程：" + courseArrange.getCourseName() + "]无学生多版本代码，无法导出");
			}
			// 生成每个学生的所有题目的代码版本
			generatePersonExcel(outputStream, exerciseVersions);
		}

    }

	@Override
	public void getQuestionCodeExcelByCourseArrangeId(ServletOutputStream outputStream, Long courseArrangeId) {
		ObjectMapper objectMapper = new ObjectMapper();
		CourseArrange courseArrange = courseArrangeDao.find(courseArrangeId);
		// 判断是否开启导出导出
		if (courseArrange.getIsSaveMultipleVersionCode() != 1) {
			throw new RuntimeException("该课程编排：[课程：" + courseArrange.getCourseName() + "]未开启保存多版本代码，无法导出");
		}
		Map<String, Object> courseArrangeData = getDataById(courseArrangeId);
		List<Scheme> schemeList = (List<Scheme>) courseArrangeData.get("schemeList");
		Long classId = courseArrange.getClassId();
		if (schemeList == null || schemeList.size() < 1) {
			throw new RuntimeException("该课程编排：[课程：" + courseArrange.getCourseName() + "]没有设置作业表，无法导出");
		}
		for (Scheme scheme : schemeList) {
			Long schemeId = scheme.getId();
			List<Long> questionIdList = schemeContentService.findQuestionBySchemeId(schemeId);
			if (questionIdList == null || questionIdList.size() < 1) {
				throw new RuntimeException("该课程编排下的作业表：" + courseArrange.getSchemeNames() + "]没有设置题目，无法导出");
			}
			List<Student> studentList = studentDao.findByClassId(classId);
			if (studentList == null || studentList.size() < 1) {
				throw new RuntimeException("该课程编排的班级：[" + courseArrange.getClassName() + "]没有学生， 无法导出");
			}
			List<ExerciseVersion> exerciseVersions = new ArrayList<>();
			for (Long questionId : questionIdList) {
				for (Student student : studentList) {
					Long studentId = student.getId();
					// 跨模块调用查询方法
					Integer cid = classId.intValue();
					Integer pid = questionId.intValue();
					Integer vid = schemeId.intValue();
					Integer sid = studentId.intValue();
					// 一次就是获取一个人的这一题的所有代码版本
					ResultDto<?> exerciseVersionList = exerciseFeignService.getExerciseVersionList(cid, pid, vid, sid);
					Object data = exerciseVersionList.getData();
					// 将远程调用所得数据进行类型转换
					List<ExerciseVersion> convertValue = objectMapper.convertValue(data, new TypeReference<List<ExerciseVersion>>() {});
					exerciseVersions.addAll(convertValue);
				}
			}
			if (exerciseVersions.size() < 1) {
				throw new RuntimeException("经查询，该课程编排：[课程：\" + courseArrange.getCourseName() + \"]无学生多版本代码，无法导出");
			}
			// 生成每道题目的所有学生的代码版本
			generateQuestionExcel(outputStream, exerciseVersions);
		}
	}

	private void generatePersonExcel(OutputStream outputStream, List<ExerciseVersion> exerciseVersions) {
		ExcelWriter excelWriter = EasyExcel.write(outputStream, ExcelPersonCodeReceiver.class).build();

		try {
			Map<String, List<ExcelPersonCodeReceiver>> codeVersionsOfPerson = exerciseVersions.stream().map(new Function<ExerciseVersion, ExcelPersonCodeReceiver>() {
				@Override
				public ExcelPersonCodeReceiver apply(ExerciseVersion exerciseVersion) {
					ExcelPersonCodeReceiver excelPersonCodeReceiver = new ExcelPersonCodeReceiver();
					Long questionId = exerciseVersion.getPid();
					Question question = questionDao.find(questionId);
					// 填充数据
					excelPersonCodeReceiver.setQuestionNumber(question.getName());
					excelPersonCodeReceiver.setVersionId(exerciseVersion.getVersion());
					excelPersonCodeReceiver.setCode(exerciseVersion.getContent());
					excelPersonCodeReceiver.setSaveTime(exerciseVersion.getCreateTime());
					excelPersonCodeReceiver.setNotPassedTestData(exerciseVersion.getErrorOrder());

					if (exerciseVersion.getExerciseStatus() != null) {
						for (ExerciseVersionEnum.exerciseStatusEnum value : ExerciseVersionEnum.exerciseStatusEnum.values()) {
							if (value.getId().equals(exerciseVersion.getExerciseStatus())) {
								excelPersonCodeReceiver.setIsPassed(value.getName());
							}
						}
					}

					if (exerciseVersion.getAutoSave() != null) {
						for (ExerciseVersionEnum.isActiveSaveEnum value : ExerciseVersionEnum.isActiveSaveEnum.values()) {
							if (value.getId() == exerciseVersion.getAutoSave()) {
								excelPersonCodeReceiver.setIsActiveSave(value.getName());
							}
						}
					}
					Student student = studentService.find(exerciseVersion.getSid());
					excelPersonCodeReceiver.setStuName(student.getName());
					excelPersonCodeReceiver.setStuNo(student.getUsername());

					return excelPersonCodeReceiver;
				}
			}).collect(Collectors.groupingBy(ExcelPersonCodeReceiver::getStuNo));// 数据按照学生学号进行排序
			//一条Map的数据：key：学号，value：此学号相关的数据，即可完成一张工作表
			codeVersionsOfPerson.entrySet().stream().forEach(entry -> {
				excelWriter.write(entry.getValue(), EasyExcel.writerSheet(entry.getKey() + entry.getValue().get(0).getStuName()).build());
			});
		} finally {
			if (excelWriter != null) {
				// 关闭流
				excelWriter.finish();
			}
		}
	}

	private void generateQuestionExcel(OutputStream outputStream, List<ExerciseVersion> exerciseVersions) {
		ExcelWriter excelWriter = EasyExcel.write(outputStream, ExcelQuestionCodeReceiver.class).build();

		try {
			Map<String, List<ExcelQuestionCodeReceiver>> codeVersionsOfQuestion = exerciseVersions.stream().map(new Function<ExerciseVersion, ExcelQuestionCodeReceiver>() {
				@Override
				public ExcelQuestionCodeReceiver apply(ExerciseVersion exerciseVersion) {
					ExcelQuestionCodeReceiver excelQuestionCodeReceiver = new ExcelQuestionCodeReceiver();
					Long studentId = exerciseVersion.getSid();
					Student student = studentService.find(studentId);
					String sNo = studentService.getStuNoByStudentId(studentId);
					// 填充数据
					excelQuestionCodeReceiver.setStuNo(sNo);
					excelQuestionCodeReceiver.setStuName(student.getName());
					excelQuestionCodeReceiver.setVersionId(exerciseVersion.getVersion());
					excelQuestionCodeReceiver.setCode(exerciseVersion.getContent());
					excelQuestionCodeReceiver.setSaveTime(exerciseVersion.getCreateTime());
					Long isPass = exerciseVersion.getExerciseStatus().longValue();
					excelQuestionCodeReceiver.setNotPassedTestData(exerciseVersion.getErrorOrder());
					if (exerciseVersion.getExerciseStatus() != null) {
						for (ExerciseVersionEnum.exerciseStatusEnum value : ExerciseVersionEnum.exerciseStatusEnum.values()) {
							if (value.getId().equals(exerciseVersion.getExerciseStatus())) {
								excelQuestionCodeReceiver.setIsPassed(value.getName());
							}
						}
					}

					if (exerciseVersion.getAutoSave() != null) {
						for (ExerciseVersionEnum.isActiveSaveEnum value : ExerciseVersionEnum.isActiveSaveEnum.values()) {
							if (value.getId() == exerciseVersion.getAutoSave()) {
								excelQuestionCodeReceiver.setIsActiveSave(value.getName());
							}
						}
					}
					// 获取题目名称用于填写表名
					Question question = questionDao.find(exerciseVersion.getPid());
					excelQuestionCodeReceiver.setQuestionName(question.getName());
					return excelQuestionCodeReceiver;
				}
			}).collect(Collectors.groupingBy(ExcelQuestionCodeReceiver::getQuestionName));

			codeVersionsOfQuestion.entrySet().stream().forEach(entry -> {
				excelWriter.write(entry.getValue(), EasyExcel.writerSheet(entry.getKey()).build());
			});
		} finally {
			if (excelWriter != null) {
				// 关闭流
				excelWriter.finish();
			}
		}
	}
}
