package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @author: lintao
 * @date: 2024/3/2 18:16
 * @description:
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExcelResult {

    private String className;
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    class classStudent{
        private String sno;
        private String studentName;
        private List<Integer> vid;
        private Map<Integer,Map<Integer,String>> score;

    }

}
