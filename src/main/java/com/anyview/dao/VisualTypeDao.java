package com.anyview.dao;

import com.anyview.entity.VisualType;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;


public interface VisualTypeDao extends BaseDao<String,VisualType>{
//	/** 根据id查询可视化类型 */
//	VisualType findById(String id);

	/** 根据名称查找 */
	VisualType findByName(String id);

	/** 查询所有 */
	List<VisualType> findTotal();

	/** 根据String类型id删除 */
//	int deleteById(String id);

	/**
	 * 根据原来id更新
	 */
	int updateAllAttribute(
			Map<String,Object> map
	);
	List<VisualType> init();

	int check(String original);

	VisualType getByID(String id);

	List<VisualType> getAll();

}
