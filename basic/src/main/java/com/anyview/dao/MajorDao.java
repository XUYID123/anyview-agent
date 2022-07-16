package com.anyview.dao;


import com.anyview.entity.Major;

public interface MajorDao extends BaseDao<Long, Major>{

	Major findByCollegeIdAndMajorName(Major major);

}
