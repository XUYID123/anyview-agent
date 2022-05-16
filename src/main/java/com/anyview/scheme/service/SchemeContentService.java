package com.anyview.scheme.service;

import com.anyview.entity.SchemeContentTable;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-18 23:19
 */
public interface SchemeContentService extends BaseService<Long, SchemeContentTable>{

	List<SchemeContentTable> getContentBySchemeId(Long schemeId);
	void deleteAll(Long schemeId,List<Long> questionIdList);

	//   List<SchemeContentTable> getSortedContentBySchemeId(Long schemeId);

//    List<Map<Integer, String>> getSchemeContentList(Integer schemeId);
}
