package com.anyview.user.service.impl;

import com.anyview.dao.CourseDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.user.global.exception.ServiceException;
import com.anyview.user.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author pyc
 * @date 2020/11/10 21:35
 */
@Service
@Transactional
public class CourseServiceImpl extends BaseServiceImpl<Long, Course> implements CourseService {

	@Autowired
	private CourseDao courseDao;

	@Override
	@PostConstruct
	protected void setBaseDao() {
		this.baseDao = courseDao;
	}

	@Autowired
	private CourseArrangeService courseArrangeService;

	@Autowired
	private SchemeService schemeService;

	@Autowired
	private CourseAndSystemCourseService courseAndSystemCourseService;

	@Autowired
	private SchoolService schoolService;

	@Autowired
	private CollegeService collegeService;

	@Autowired
	private SystemCourseService systemCourseService;

	@Override
	public Long deleteAll(List<Long> longs) {
		return super.deleteAll(longs);
	}

	@Override
	public void checkBeforeDelete(Long pk) {
		if (courseArrangeService.findByCourseId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "的所有课程编排！");
		} else if (schemeService.findByCourseId(pk).size() > 0) {
			throw new RuntimeException("请先删除" + find(pk).getName() + "的所有作业表！");
		}
	}

	@Override
	public ResultDto<?> update(
			Course course,
			Long[] systemCourseIds
	) {
		if (systemCourseIds != null && systemCourseIds.length > 0) {
			// 删除cid = courseId AND scid NOT IN scids(也就是删除掉用户取消了的知识点集合)
			courseAndSystemCourseService.deleteNotInScIds(course.getId(), systemCourseIds);

			for (Long scid : systemCourseIds) {
				CourseAndSystemCourse courseAndSystemCourse = new CourseAndSystemCourse();
				courseAndSystemCourse.setCid(course.getId());
				courseAndSystemCourse.setScid(scid);
				// 注意, 这里的 save 使用的是 insert ignore into
				courseAndSystemCourseService.insert(courseAndSystemCourse);
			}
		}

		return update(course) > 0 ? ResultDto.buildSuccessMessage("修改成功") : ResultDto.buildSimpleErrorMessage("修改失败");
	}

	@Override
	public ResultDto<?> insert(
			Course course,
			Long[] systemCourseIds
	) {
		if (insert(course) <= 0) {
			throw new ServiceException("添加课程失败, 该课程已存在");
		}
		if (systemCourseIds != null && systemCourseIds.length > 0) {
			CourseAndSystemCourse courseAndSystemCourse = new CourseAndSystemCourse();
			courseAndSystemCourse.setCid(course.getId());
			for (Long systemCourseId : systemCourseIds) {
				courseAndSystemCourse.setScid(systemCourseId);
				// 注意, 这里的 save 使用的是 insert ignore into
				if(courseAndSystemCourseService.insert(courseAndSystemCourse) <= 0){
					throw new ServiceException("添加课程失败, 课程中存在重复的系统课程");
				}
			}
		}
		return ResultDto.buildSuccessMessage("添加成功");
	}

	@Override
	public Object getDataById(Long id) {
		Course course = find(id);
		College college = collegeService.find(course.getCollegeId());
		School school = schoolService.find(college.getSchoolId());
		List<SystemCourse> systemCourseList = systemCourseService.findByCourseId(course.getId());

		Map<String, Object> data = new HashMap<>();
		data.put("course", course);
		data.put("college", college);
		data.put("school", school);
		data.put("systemCourseList", systemCourseList);
		return data;
	}

	@Override
	public List<Course> findByCollegeId(Long collegeId) {
		return findList(CourseDao.PARAM_COLLEGE_ID, collegeId);
	}
}
