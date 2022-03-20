package com.anyview.dao;


import com.anyview.entity.Chapter;
import java.util.List;
import java.util.Map;

/**
 * 章表 - Dao
 * @author fzw
 */
public interface ChapterDao extends BaseDao<Long, Chapter> {


    /**
     * 根据参数来获取章
     * @param map 用来做等值查询的map，可传递参数入下
     * id: 章id
     * number: 章的编号
     * systemCourseId: 知识点集合id，用于获取该知识点集合下所有章
     * name: 用来做模糊查询章名称
     * @return 合适的章的list
     */
    @Override
    List<Chapter> findByParams(Map<String, ?> map);

    /**
     * 根据知识点集合id获取该知识点集合下的所有章
     * @param systemCourseId systemCourseId
     * @return list
     */
    List<Chapter> findBySystemCourseId(Long systemCourseId);


    /**
     * 通过id来获取章的number
     * @param id id
     * @return :
     */
    String findNumberById(Long id);


}
