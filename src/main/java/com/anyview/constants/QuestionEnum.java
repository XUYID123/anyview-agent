package com.anyview.constants;

/**
 * 题目相关类型
 * @author fzw
 * @date 2022-05-09 16:56
 */
public class QuestionEnum {

    public enum questionKind {
        /** 题目类型 */
        CODE_QUESTION("编程题", 1),
        PRACTICE_QUESTION("练习题", 2),
        LAB_QUESTION("实验题",3);
        private int value;
        private String text;
        private questionKind(String text, int value){
            this.text = text;
            this.value = value;
        }
        public int getValue() {
            return value;
        }
        public String getText() {
            return text;
        }
    }


    public enum  practiceQuestionTypeEnum {
        /** 练习题类型*/
        SINGLE_CHOICE("单选", 1),
        MULTIPLE_CHOICE("多选", 2),
        FILL_THE_BLANKS("填空题",3);

        private int value;
        private String text;
        private practiceQuestionTypeEnum(String text, int value){
            this.text = text;
            this.value = value;
        }
        public int getValue() {
            return value;
        }
        public String getText() {
            return text;
        }
    }
}
