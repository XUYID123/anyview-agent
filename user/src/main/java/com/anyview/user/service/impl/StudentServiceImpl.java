package com.anyview.user.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.ClassDao;
import com.anyview.dao.StudentDao;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.dto.SaveCodeExerciseTask;
import com.anyview.user.dto.SaveExerciseTaskContext;
import com.anyview.user.dto.SaveLabExerciseTask;
import com.anyview.user.dto.SaveScoreTableTask;
import com.anyview.user.init.SaveCodeExercise;
import com.anyview.user.init.SaveCodeScore;
import com.anyview.user.init.SaveCourseExercise;
import com.anyview.user.init.SaveLabExercise;
import com.anyview.user.provider.PropertyProvider;
import com.anyview.user.service.*;
import com.anyview.user.utils.ApplicationHelper;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;


/**
 * @author pyc
 * @currentMaintainer lrd
 */
@Service
@Transactional
public class StudentServiceImpl extends BaseServiceImpl<Long, Student> implements StudentService {

	@Autowired
	private StudentDao studentDao;

	@Resource
	private ClassDao classDao;

	@Autowired
	private CourseArrangeService courseArrangeService;

	@Autowired
	private ClassAndStudentService classAndStudentService;

	@Autowired
	private SchoolService schoolService;

	@Autowired
	private CollegeService collegeService;

	@Autowired
	private MajorService majorService;

	@Autowired
	private ClassService classService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = studentDao;
	}

	@Override
	public Long insert(Student entity) {
		// 先插入 , 生成自增主键(如果插入成功)
		Long inserted = super.insert(entity);

		// 因为底层插入sql改为了insert ignore , 如果插入成功(insertedCount > 0) , 则会生成自增主键
		if (inserted > 0) {
			// 设置初始密码
			entity.setPasswordByEncryption(PropertyProvider.studentDefaultPassword);
			// 更新
			update(entity);
		}

		return inserted;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		List<ClassEntity> classEntityList = classService.findByStudentId(pk);

		for (ClassEntity classEntity : classEntityList) {
			List<CourseArrange> courseArrangeList = courseArrangeService.findByClassId(classEntity.getId());
			if (courseArrangeList.size() > 0) {
				throw new RuntimeException("请先删除\"" + find(pk).getName() + "\"对应的班级：\"" + classEntity.getName() + "\"的所有课程编排！");
			}
		}

		/**
		 * 顺便把做题数据删了(未做)
		 */
	}

	@Override
	public Integer saveExcelStudentList(List<Student> studentList) {
		UserInfo userInfo = CurrentUserInfo.get();

		// 在某班级添加学生成功之后, 需要对这些班级进行做题数据的初始化
		Set<Long> classIdSet = new HashSet<>();

		// 在为某个学生成功添加了班级之后, 需要修改更新者/更新日期
		Map<Long, Student> studentMap = new HashMap<>();

		// 这个主要是针对教师角色在使用"批量导入"功能时的判断
		Set<Long> teachClassIdSet = userInfo.isTeacher() ? classService.findByTeacherId(userInfo.getId(), true)
																	   .stream()
																	   .map(ClassEntity::getId)
																	   .collect(Collectors.toSet()) : null;

		// 复用
		Map<String, Object> params = new HashMap<>();

		// 遍历从excel里面获取的学生List
		studentList.forEach(student -> {

			// 对插入的学生数据进行预检查（根据学校ID + 学号查询，避免跨学校匹配）
			Map<String, Object> queryParams = new HashMap<>();
			queryParams.put("schoolId", student.getSchoolId());
			queryParams.put("username", student.getUsername());
			List<Student> existingStudents = studentDao.findByParams(queryParams);

			if (!existingStudents.isEmpty()) {
				Student selectStudent = existingStudents.get(0);
				// 判断二者名字是否一致，不一致则不合法
				if (!student.getName().equals(selectStudent.getName())) {
					throw new RuntimeException("学号" + student.getUsername() + "的姓名与已有信息不符，请检查。所有数据均未写入数据库。");
				}
				// 判断要上传的学生的年级是否大于已存在数据的年级
				int uploadStudentGrade = getStudentGrade(student.getUsername());
				int existStudentGrade = getStudentGrade(selectStudent.getUsername());
				if (uploadStudentGrade != -1 && existStudentGrade != -1) { // 出现-1说明是非常规学号，如sq
					if (uploadStudentGrade < existStudentGrade) { //年级越小越大
						throw new RuntimeException("不允许将学生加入至往届班级，出错学号：" + student.getUsername() + "。所有数据均未写入数据库。");
					}
				}
			}

			// 在教师使用该功能时, 需要进行判断
			if (teachClassIdSet != null && !teachClassIdSet.contains(student.getClassId())) {
				throw new RuntimeException("当前学期所教班级不包括[" + classService.find(student.getClassId()).getName() + "]");
			}

			// 先插入(已经在重写的insert里面插入了初始密码) , 生成自增主键
			Long inserted = insert(student);

			// 判断更新行数 , 如果插入不成功(ignore关键字生效, 更新行数 = 0) , 即数据库已存在(学校id + 学号)一样的学生
			if (inserted == 0) {
				// 根据唯一索引找 , 必然存在一个(因为inserted==0, 插入失败, 所以在数据库中必然存在)
				params.put("schoolId", Objects.requireNonNull(student.getSchoolId()));
				params.put("username", Objects.requireNonNull(student.getUsername()));

				// 去数据库查学生(根据学校id + 学号) , 逻辑上	必然非null, 不然的话就是出bug了
				student.setId(find(params, false).getId());
			}

			// excel的每行的班级id必然是有效的
			ClassAndStudent classAndStudent = new ClassAndStudent();
			classAndStudent.setCid(student.getClassId());
			classAndStudent.setSid(Objects.requireNonNull(student.getId()));

			// 插入班级 - 学生关系 ( 底层使用 insert ignore ) , 大于0说明插入成功
			if (classAndStudentService.insert(classAndStudent) > 0) {
				// 某个班级加入了新的学生
				classIdSet.add(classAndStudent.getCid());
				// 如果这个学生已经在数据库里 , 还需要修改更新者信息等
				if (inserted == 0) {
					studentMap.put(classAndStudent.getSid(), student);
				}
			}
		});

		// 最后以班级为单位(以前是以学生为单位), 初始化学生数据
//		SaveExerciseTaskContext context = new SaveExerciseTaskContext();
//		SaveScoreTableTask task = new SaveScoreTableTask();
//		classIdSet.forEach(e -> {
//			context.setTask(new SaveCodeExerciseTask());
//			context.reloadOneClassExercisesByAsync(e);
//			context.setTask(new SaveLabExerciseTask());
//			context.reloadOneClassExercisesByAsync(e);
//			//更新学生的scoreTable
//			task.reloadOneClassScoreTableByAsync(e);
//		});
		SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
		SaveLabExercise saveLabExercise = new SaveLabExercise();
		SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
		SaveCodeScore saveCodeScore = new SaveCodeScore();
		classIdSet.forEach(e->{
			saveCodeExercise.reloadOneClassExercise(e);
			saveLabExercise.reloadOneClassExercise(e);
			saveCourseExercise.reloadOneClassExercise(e);
			saveCodeScore.reloadOneClassScore(e);
		});

		// 最后, 修改更新者信息
		studentMap.forEach((id, student) -> update(student));

		return studentList.size();
	}

	public int getStudentGrade(String username) {
		// 通过获取学号的第三和第四个字符组成为数字作为年级
		if (username.length() != 10) {
			// 说明是非常规学号（如312200xxxx），无需提取
			return -1;
		}
		// 获取第三和第四个字符
		char thirdChar = username.charAt(2);
		char fourthChar = username.charAt(3);

		// 将字符组合成新的字符串
		String combinedString = String.valueOf(thirdChar) + fourthChar;

		// 将新的字符串转换为int型
		return Integer.parseInt(combinedString);
	}

	@Override
	public List<Student> findByClassId(Long classId) {
		return studentDao.findByClassId(classId);
	}

	@Override
	@Transactional
	public Student findByExerciseId(Long exerciseId) {
		Student student = studentDao.findByExerciseId(exerciseId);
		Student student1 = new Student();
		student1.setClassName(classDao.findByExerciseId(exerciseId).getName());
		student1.setMajorName(student.getMajorName());
		student1.setSchoolName(student.getSchoolName());
		student1.setName(student.getName());
		student1.setUsername(student.getUsername());
		return student1;
	}

	@Override
	public Student findByLabExerciseId(Long exerciseId) {
		Student student = studentDao.findByLabExerciseId(exerciseId);
		Student student1 = new Student();
		student1.setClassName(classDao.findByLabExerciseId(exerciseId).getName());
		student1.setMajorName(student.getMajorName());
		student1.setSchoolName(student.getSchoolName());
		student1.setName(student.getName());
		student1.setUsername(student.getUsername());
		return student1;
	}

	@Override
	public ResultDto<?> resetPassword(Long[] ids) throws Exception {
		return ApplicationHelper.resetPassword(ids, EnumConstants.authorityEnum.student.getValue());
	}

	@Override
	public ResultDto<?> insert(Student student, List<Long> classIds) {
//		先看学生存不存在
		Map<String,Object> map = new HashMap<>(2);
		map.put("username",student.getUsername());

		List<Student> students = studentDao.findByParams(map);
//		存在但姓名与数据库不匹配
		if (!students.isEmpty()&&!students.get(0).getName().equals(student.getName())){
			return ResultDto.buildSimpleErrorMessage("姓名输入错误");
		}
//		学生不存在，增加到数据库 添加班级学生关系
		if(students.isEmpty()){
			insert(student);
		}
//		存在且姓名与数据库匹配，此时id为null，需要过滤重复班级(这种情况是要把不在老师班级但在数据库中存在的学生加入当前教师班级，比如重修)
		if (student.getId()==null){
			student.setId(students.get(0).getId());
//			已经添加的班级id
			List<Long> oldClass = classAndStudentService.findByStudentId(student.getId()).stream().map(ClassAndStudent::getCid).collect(Collectors.toList());
			classIds=classIds.stream().filter(e->!oldClass.contains(e)).collect(Collectors.toList());
			if (classIds.isEmpty()){
				return ResultDto.buildSimpleErrorMessage("学生已在该班级");
			}
		}
		// 再添加学生-班级关系
		classAndStudentService.insert(student, classIds);
		//异步更新在事务提交后执行，否则可能会导致事务未提交异步线程获取不到班级关系
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
			@Override
			public void afterCommit() {
				SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
				SaveLabExercise saveLabExercise = new SaveLabExercise();
				SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
				SaveCodeScore saveCodeScore = new SaveCodeScore();
                saveCodeExercise.reloadOneStudentExercise(student.getId());
                saveLabExercise.reloadOneStudentExercise(student.getId());
                saveCourseExercise.reloadOneStudentExercise(student.getId());
                saveCodeScore.reloadOneStudentScore(student.getId());

			}
		});
		return ResultDto.buildSuccessResult("添加成功", PropertyProvider.studentDefaultPassword);
	}

	@Override
	public void update(
			Student student,
			List<Long> selectedClassIds
	) {
		// 更新
		update(student);

		// 获取这个学生原来的 班级-学生 关系List
		List<ClassAndStudent> originalRelationList = classAndStudentService.findByStudentId(Objects.requireNonNull(student.getId()));

		// 抽取id主键成一个List , 然后使用delete from语句删掉这些废弃了的关系
		originalRelationList.stream()
							.filter(relation -> !selectedClassIds.contains(relation.getCid()))
							.forEach(relation -> classAndStudentService.delete(relation.getId()));

		// 再添加学生-班级关系
		classAndStudentService.insert(student, selectedClassIds);

		//异步更新在事务提交后执行，否则可能会导致事务未提交异步线程获取不到班级关系
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
			@Override
			public void afterCommit() {
                SaveCodeExercise saveCodeExercise = new SaveCodeExercise();
                SaveLabExercise saveLabExercise = new SaveLabExercise();
                SaveCourseExercise saveCourseExercise = new SaveCourseExercise();
                SaveCodeScore saveCodeScore = new SaveCodeScore();
                saveCodeExercise.reloadOneStudentExercise(student.getId());
                saveLabExercise.reloadOneStudentExercise(student.getId());
                saveCourseExercise.reloadOneStudentExercise(student.getId());
                saveCodeScore.reloadOneStudentScore(student.getId());
			}
		});
	}

	@Override
	public Object getDataById(Long id) {
		Map<String, Object> data = new HashMap<>();

		// 1.找学生实体
		Student student = find(id);
		// 2.找这个学生对应的班级List
		List<ClassEntity> classList = classService.findByStudentId(student.getId());

		// 3 根据班级List找专业List
		List<Major> majorList = new ArrayList<>();
		classList.stream()
				 .map(ClassEntity::getMajorId)
				 .collect(Collectors.toSet())
				 .forEach(majorId -> majorList.add(majorService.find(majorId)));

		// 4 根据专业List找学院List
		List<College> collegeList = new ArrayList<>();
		majorList.stream()
				 .map(Major::getCollegeId)
				 .collect(Collectors.toSet())
				 .forEach(collegeId -> collegeList.add(collegeService.find(collegeId)));

		// 5.由于每个学生都会定位到一个具体的学校 , 可以通过getSchoolId()获取学校id
		School school = schoolService.find(student.getSchoolId());

		// 构建所需的数据完成
		data.put("student", student);
		data.put("classList", classList);
		data.put("majorList", majorList);
		data.put("collegeList", collegeList);
		data.put("school", school);

		return data;
	}

	@Override
	public void updateOnlineTime(int onlineTime, String token) {
		UserInfo userInfo = JwtUtil.getCurrentUser(token);
		studentDao.updateOnlineTimeByStudentId(onlineTime, userInfo.getId());
	}
}
