package com.anyview.exercise.dto.visual;

import com.anyview.entity.Student;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

@Data
public class StuRecentHotDetailDto {

    @AllArgsConstructor
    @Data
    public static class StudentHotInfo implements Comparable<StudentHotInfo> {
        private Long id;

        /**
         * 登录账号/用户名, 学号
         */
        private String username;

        /**
         * 用户的姓名
         */
        private String name;

        /**
         * 班级id
         */
        private Long classId;

        /**
         * 班级名字
         */
        private String className;

        /**
         * 数量
         */
        private Integer count;

        @Override
        public int compareTo(StudentHotInfo s) {
            return (int) (s.getCount() - this.getCount());
        }
    }

    private List<StudentHotInfo> mostCompleteStu;

    private List<StudentHotInfo> leastCompleteStu;

    private List<StudentHotInfo> mostCompileStu;

    private List<StudentHotInfo> mostRunStu;

    private List<StudentHotInfo> mostDebugStu;

    private List<StudentHotInfo> mostErrorDataStu;

    /**
     * 获取list的最大5个
     *
     * @return
     */
    public static List<StudentHotInfo> getMostList(List<StudentHotInfo> list) {
        Collections.sort(list);
        if (list.size() <= 5) {
            return list;
        }

        List<StudentHotInfo> maxList = new LinkedList<>();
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
    public static List<StudentHotInfo> getLeastList(List<StudentHotInfo> list) {
        Collections.sort(list);
        if (list.size() <= 5) {
            return list;
        }

        List<StudentHotInfo> minList = new LinkedList<>();
        int criticality = list.get(list.size() - 5).getCount();
        for (int i = list.size() - 1; i >= 0 && list.get(i).getCount() <= criticality; i--) {
            minList.add(list.get(i));
        }
        return minList;
    }
}
