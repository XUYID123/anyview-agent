package com.anyview.scheme.model.vo;

import com.fasterxml.jackson.core.JsonFactory;
import lombok.Data;
import lombok.EqualsAndHashCode;


/**
 * @author nbzw
 * @date 2021-10-25 16:09
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SearchKnowledgePointVo extends JsonFactory {

    private String name;
    private String number;
    private String sectionId;
    private String chapterId;
    private String chapterName;
    private String sectionName;
    private String sortPropertyName;
    private String sortRule;
    private Long  systemCourseId;
}
