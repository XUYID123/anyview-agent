package com.anyview.user.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.TeacherDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.User;
import com.anyview.entity.College;
import com.anyview.entity.Manager;
import com.anyview.entity.School;
import com.anyview.entity.Teacher;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.service.CollegeService;
import com.anyview.user.service.CourseArrangeService;
import com.anyview.user.service.SchoolService;
import com.anyview.user.service.TeacherService;
import com.anyview.user.utils.ApplicationHelper;
import com.anyview.user.provider.PropertyProvider;
import com.anyview.user.utils.RedisUtil;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.anyview.user.utils.ApplicationHelper.getCurrentUserEntity;

@Service
@Transactional
public class TeacherServiceImpl extends BaseServiceImpl<Long, Teacher> implements TeacherService {

	@Autowired
	private TeacherDao teacherDao;

	@Autowired
	private CollegeService collegeService;

	@Autowired
	private SchoolService schoolService;

	@Autowired
	private CourseArrangeService courseArrangeService;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = teacherDao;
	}

	@Override
	public Long insert(Teacher entity) {
		// 如果没有的话
		if (entity.getSchoolId() == null) {
			College college = collegeService.find(Objects.requireNonNull(entity.getCollegeId()));
			entity.setSchoolId(college.getSchoolId());
		}
		// 先插入 , 生成自增主键
		Long insert = super.insert(entity);
		// 设置初始密码
		entity.setPasswordByEncryption(PropertyProvider.teacherDefaultPassword);
		// 更新
		update(entity);

		return insert;
	}

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		if (courseArrangeService.findByTeacherId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "的所有课程编排！");
		}
	}

	@Override
	public ResultDto<?> resetPassword(Long[] ids) throws Exception {
		return ApplicationHelper.resetPassword(ids, EnumConstants.authorityEnum.teacher.getValue());
	}

	@Override
	public ResultDto<?> insert(
			Teacher teacher,
			boolean useDefaultPassword
	) throws Exception {
		return insert(teacher) > 0 ? ApplicationHelper.resetTeacherPassword(Objects.requireNonNull(teacher.getId()), useDefaultPassword) : ResultDto.buildSimpleErrorMessage("添加失败");
	}

	@Override
	public List<Teacher> findByCollegeId(Long collegeId) {
		return findList(TeacherDao.PARAM_COLLEGE_ID, collegeId);
	}

	@Override
	public ResultDto<?> getCurrentTeacherDetailInfo() {
		User currentUser = getCurrentUserEntity();
		if(!currentUser.isTeacher()) {
			return ResultDto.buildSimpleErrorMessage("当前用户身份不为教师");
		}
		Map<String, Long> params = new HashMap<>();
		params.put("id",currentUser.getId());
		Teacher teacher = teacherDao.findByParams(params).get(0);
		Teacher teacher1 = new Teacher();
		teacher1.setName(teacher.getName());
		teacher1.setUsername(teacher.getUsername());
		teacher1.setSchoolName(teacher.getSchoolName());
		teacher1.setCollegeName(teacher.getCollegeName());
		return ResultDto.buildSuccessData(teacher1);
	}

	@Override
	public Object getDataById(Long id) {
		Teacher teacher = find(id);
		College college = collegeService.find(teacher.getCollegeId());
		School school = schoolService.find(college.getSchoolId());

		Map<String, Object> data = new HashMap<>();
		data.put("teacher", teacher);
		data.put("college", college);
		data.put("school", school);
		return data;
	}


}
