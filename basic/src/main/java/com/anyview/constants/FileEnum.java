package com.anyview.constants;

/**
 * 文件相关类型
 * @author fzw
 * @date 2022-05-09 16:57
 */
public class FileEnum {

    public enum contentKind {
        /** 内容类型 */
        STRING("字符串类型", 1),
        PICTURE("图片", 2),
        VOICE("音频",3),
        VIDEO("视频",4);

        private String text;
        private int value;
        private contentKind(String text, int value) {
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
