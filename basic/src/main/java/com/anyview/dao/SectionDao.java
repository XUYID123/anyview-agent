package com.anyview.dao;

import com.anyview.entity.Section;
import java.util.List;

/**
 * 节表 - Dao
 * @author panyicheng fzw
 * @date 2021/9/28 15:56
 */
public interface SectionDao extends BaseDao<Long,Section>{

    /**
     * 根据章id来获取该章集合下所有节
     * @param sectionId sectionId
     * @return list
     */
	List<Section> findByChapterId(Long sectionId);

    /**
     * 根据知识点集合id来获取该知识点集合下所有节
     * @param systemCourseId systemCourseId
     * @return list
     */
    List<Section> findBySystemCourseId(Long systemCourseId);

    /**
     * 通过节id来获取该节所对应的章id
     * @param sectionId sectionId
     * @return long
     */
    Long findChapterIdBySectionId(Long sectionId);

    /**
     * 通过章id来获取该章下所有节id
     * @param chapterId chapterId
     * @return list
     */
    List<Long> findSectionIdByChapterId(Long chapterId);

}
