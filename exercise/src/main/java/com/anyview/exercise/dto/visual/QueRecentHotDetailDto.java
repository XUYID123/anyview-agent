package com.anyview.exercise.dto.visual;

import com.anyview.entity.Question;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

@Data
public class QueRecentHotDetailDto {

    @AllArgsConstructor
    @Data
    public static class QuestionHotInfo implements Comparable<QuestionHotInfo>{

        /** ID */
        private Long id;

        /** 题目名称 */
        private String name;

        private Integer count;

        @Override
        public int compareTo(QuestionHotInfo s) {
            return (int) (s.getCount() - this.getCount());
        }
    }

    private List<QuestionHotInfo> mostCompleteQuestion;

    private List<QuestionHotInfo> mostAccumTimeQuestion;

    private List<QuestionHotInfo> mostCompileQuestion;

    private List<QuestionHotInfo> mostRunQuestion;

    private List<QuestionHotInfo> mostDebugQuestion;

    private List<QuestionHotInfo> mostErrorDataQuestion;

    /**
     * 获取list的最大5个
     *
     * @return
     */
    public static List<QuestionHotInfo> getMostList(List<QuestionHotInfo> list) {
        Collections.sort(list);
        if (list.size() <= 5) {
            return list;
        }

        List<QuestionHotInfo> maxList = new LinkedList<>();
        int criticality = list.get(4).getCount();
        for (int i = 0; i < list.size() && list.get(i).getCount() >= criticality; i++) {
            maxList.add(list.get(i));
        }
        return maxList;
    }

    /**
     * 获取list的最小5个
     *
     * @return
     */
    public static List<QuestionHotInfo> getLeastList(List<QuestionHotInfo> list) {
        Collections.sort(list);
        if (list.size() <= 5) {
            return list;
        }

        List<QuestionHotInfo> minList = new LinkedList<>();
        int criticality = list.get(list.size()-5).getCount();
        for (int i = list.size()-1; i >= 0 && list.get(i).getCount() <= criticality; i--) {
            minList.add(list.get(i));
        }
        return minList;
    }
}
