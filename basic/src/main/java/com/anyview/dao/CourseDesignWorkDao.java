package com.anyview.dao;

import com.anyview.entity.CourseDesignWork;

import java.util.List;

/**
 * @author cjm
 * @date 2023-10-25 10:00
 */
public interface CourseDesignWorkDao {


    List<CourseDesignWork> findByCourseDesignId(Long courseDesignId);
}
