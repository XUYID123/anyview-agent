package com.anyview.constants;

/**
 * 代码检测常量定义
 * 
 * @Author hwy
 * @Date 2021/4/10
 */

public class DetectionEnum {

    // 上传文件的格式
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

    // 批量检测的方式
    public enum BatchTypeEnum {

        batchOnline("在线检测", 0),
        batchImport("上传检测", 1);

        private String text;
        private Integer value;

        BatchTypeEnum(String status, int desc) {
            text = status;
            value = desc;
        }

        /**
         * @return 当前枚举对象的值。
         */
        public Integer getValue() {
            return value;
        }

        /**
         * @return 当前状态的中文描述。
         */
        public String getText() {
            return text;
        }
    }

}
