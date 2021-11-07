package com.anyview.dao;

import com.anyview.entity.Visualization;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
@Mapper
@Repository
public interface VisualizationDao extends BaseDao<Integer, Visualization> {
    /**
     *根据id查询
     * @param id
     * @return
     */
    @Override
    Visualization find(Integer id);

    /**
     * 根据条件查询(等值查询)
     * @param params
     * @return
     */
    @Override
    List<Visualization> findByParams(Map<String, ?> params);

    /**
     * 查询后分页(包括等值查询和模糊查询)
     * @param params
     * @return
     */
    @Override
    List<Visualization> findByPage(Map<String, ?> params);

    /**
     * 添加
     * @param visual
     * @return
     */
    @Override
    Long insert(@Param("visual") Visualization visual);

    /**
     * 批量添加
     * @param visualList
     * @return
     */
    @Override
    Long insertAll( List<Visualization> visualList);

    /**
     * 修改
     * @param visual
     * @return
     */
    @Override
    Long update(@Param("visual") Visualization visual);

    /**
     * 删除
     * @param id
     * @return
     */
    @Override
    Long delete(Integer id);


    /**
     * 获取gdb需要的数据
     * @return
     */
    List<Visualization> getAll();

    /**
     * 插入数据到gdb_table
     * @param visualization
     * @return
     */
    Long  insertToGDB(@Param("visual")Visualization visualization);

    /**
     * 修改gdb_table数据
     * @param visualization
     * @return
     */
    Long  updateToGDB(@Param("visual")Visualization visualization);


    /**
     * 删除gdb_table的数据
     * @param id
     * @return
     */
    Long  deleteToGDB(Integer id);


}