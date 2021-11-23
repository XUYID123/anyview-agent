package com.anyview.scheme.model;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 根据搜索框搜索练习题库
 * @author fzw
 * @date 2021-11-15 14:36
 */
@Data
public class ListPracticeQuestionBankDto {


    private String sortPropertyName;
    private String sortRule;
    private String name;
    private String courseName;


    public Map<String, Object> toMap() {
        Map<String,Object> params = new HashMap<>(10);
        //添加 排序信息 和 搜索框
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        params.put("name", name);
        params.put("courseName", courseName);
        return params;
    }
}
