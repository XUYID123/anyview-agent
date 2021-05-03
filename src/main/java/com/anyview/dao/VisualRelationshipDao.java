package com.anyview.dao;


import com.anyview.entity.VisualRelationship;

import java.util.List;

public interface VisualRelationshipDao extends BaseDao<Long,VisualRelationship>{


	/** 根据id查询变量类型与可视化方法关联表数据 */
//	List<VisualRelationship> findById(int id);

	/** 根据变量类型查询 **/
	List<VisualRelationship> findByType(String type);

	//根据可视化方法id查找对应可视化方法名
	String findByMethodId(String methodId);

	VisualRelationship getByID(int ID);

	VisualRelationship getByType(String Type);

	List<VisualRelationship> getAll();


}
