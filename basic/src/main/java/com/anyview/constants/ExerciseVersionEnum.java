package com.anyview.constants;

/**
 * @author cjm
 * @date 2024-03-22 23:21
 */
public class ExerciseVersionEnum {

    public enum exerciseStatusEnum {
        /**
         * 练习状态
         */
        notStarted(0,"未开始"),
        starting(1, "进行中"),
        end(2, "已结束");
        private Integer id;
        private String name;
        exerciseStatusEnum(Integer id, String name) {
            this.id = id;
            this.name = name;
        }

        public Integer getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }

    public enum isActiveSaveEnum {

        yes(1, "是"),
        no(0,"否"),
        autoSave(2,"关闭页面的自动保存");


        private Integer id;
        private String name;

        isActiveSaveEnum(Integer id, String name) {
            this.id = id;
            this.name = name;
        }

        public Integer getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }
}
