package com.anyview.constants;

/**
 * 题目相关类型
 * 
 * @author fzw
 * @date 2022-05-09 16:56
 */
public class QuestionEnum {

    public enum questionKind {
        /** 题目类型 */
        CODE_QUESTION("编程题", 1),
        PRACTICE_QUESTION("练习题", 2),
        LAB_QUESTION("实验题", 3),
        Course_Design_QUESTION("课程设计题", 4);

        private Integer value;
        private String text;

        private questionKind(String text, Integer value) {
            this.text = text;
            this.value = value;
        }

        public Integer getValue() {
            return value;
        }

        public String getText() {
            return text;
        }
    }

    public enum practiceQuestionTypeEnum {
        /** 练习题类型 */
        SINGLE_CHOICE("单选", 1),
        MULTIPLE_CHOICE("多选", 2),
        FILL_THE_BLANKS("解答题", 3),
        NOT_CALCULATE_SIMILARITY_CODE("不用计算相似度的编程练习题", 4),
        CODE_QUESTION("编程练习题", 5);

        private Integer value;
        private String text;

        private practiceQuestionTypeEnum(String text, Integer value) {
            this.text = text;
            this.value = value;
        }

        public Integer getValue() {
            return value;
        }

        public String getText() {
            return text;
        }
    }

    public enum codeQuestionKindEnum {
        /** 编程题目类型 */
        ProgrammingQuestion("编程题", 0),
        FillInTheBlankQuestion("填空题", 1),
        CorrectingMistakeQuestion("改错题", 2),
        Example("例题", 3),
        EasyQuestion("简单题", 4);

        private int id;

        private String name;

        private codeQuestionKindEnum(
                String name,
                Integer id) {
            this.name = name;
            this.id = id;
        }

        public Integer getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }

    public enum labQuestionKindEnum {
        /** 实验题类型 */
        LabQuestion("实验题", 0),
        CourseDesignQuestion("课程设计题", 1);

        private int id;
        private String name;

        private labQuestionKindEnum(
                String name,
                Integer id) {
            this.name = name;
            this.id = id;
        }

        public Integer getId() {
            return id;
        }

        public String getName() {
            return name;
        }
    }
}
