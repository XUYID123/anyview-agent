package com.anyview.scheme.model;

import lombok.Data;
import org.apache.commons.collections4.map.LinkedMap;

import java.util.Date;
import java.util.Map;

/**
 * 获取练习题列表时可以使用的查询字段
 * @author fzw
 * @date 2021-11-14 15:17
 */
@Data
public class ListPracticeQuestionDto {

    private Long id;
    private Integer difficulty;
    private Long chapterId;
    private Integer type;
    private Long practiceQuestionBankId;
    private String number;
    private Integer publicLevel;
    private String sortPropertyName;
    private String sortRule;

    public Map<String, Object> toMap() {
        Map<String, Object> paramMap = new LinkedMap<>();
        paramMap.put("id", id);
        paramMap.put("difficulty", difficulty);
        paramMap.put("chapterId", chapterId);
        paramMap.put("type", type);
        paramMap.put("practiceQuestionBankId", practiceQuestionBankId);
        paramMap.put("number", number);
        paramMap.put("publicLevel", publicLevel);
        paramMap.put("sortPropertyName", sortPropertyName);
        paramMap.put("sortRule", sortRule);
        return paramMap;
    }
}
