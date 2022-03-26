package com.anyview.gdb.utils.debugger.core.enums;


/**
 * @author ShallCanyon
 * @Date 2021/12/3
 * @Description 用于保存语言类型及其对应值的枚举类
 */
public class LanguageEnum {
    enum Languages {
        C("C", 1),
        CPP("C++", 2),
        Python("Python", 3),
        Java("Java", 4),
        JavaScript("JavaScript", 5),
        CSharp("C#", 6);


        private String language;
        private Integer value;

        private Languages(String language, Integer value) {
            this.language = language;
            this.value = value;
        }

        public String getLanguage() {
            return language;
        }

        public Integer getValue() {
            return value;
        }

    }

    /**
     * 根据提供的id获取语言类型
     * @param value 提供的id
     * @return 对应的语言类型
     */
    public String getLanguageByValue(Integer value) {
        for(Languages l: Languages.values()) {
            if(value.equals(l.getValue())) {
                return l.getLanguage();
            }
        }
        return null;
    }
}
