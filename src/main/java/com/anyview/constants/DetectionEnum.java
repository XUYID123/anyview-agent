package com.anyview.constants;

/**
 * 代码检测常量定义
 * @Author hwy
 * @Date 2021/4/10
 */

public class DetectionEnum {

    //上传文件的格式
    public enum LanguageEnum {

        ALL("ALL"),
        c("c"),
        C("C"),
        cpp("cpp"),
        CPP("CPP"),
        java("java"),
        JAVA("JAVA"),
        txt("txt"),
        TXT("TXT");

        private String value;

        LanguageEnum(String value) {
            this.value = value;
        }
    }

}
