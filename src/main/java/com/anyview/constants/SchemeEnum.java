package com.anyview.constants;

public class SchemeEnum {

	public enum statusEnum {

        /** 作业表状态 */
		stop("停用", 0),
		start("启用", 1);

		private String text;
		private int value;
		private statusEnum(
				String status,
				int desc
		) {
			text = status;
			value = desc;
		}
		public int getValue() {
			return value;
		}
		public String getText() {
			return text;
		}
	}

	public enum typeEnum {

        /** 作业表题型 */
		working("作业题", 0),
		exam("测验题", 1);

		private int value;
		private String text;
		private typeEnum(
				String status,
				int desc
		) {
			text = status;
			value = desc;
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

	public enum levelEnum {

	    /** 公开级别 */
		secrecy("完全保密", 0),
		schoolOpen("特定学校公开", 1),
		openAll("完全公开", 2);

		private int value;
		private String text;
		private levelEnum(
				String status,
				int desc
		) {
			text = status;
			value = desc;
		}
		public int getValue() {
			return value;
		}
		public String getText() {
			return text;
		}
	}

	public enum contentType {

	    /** 内容类型 */
	    STRING("字符串类型", 0),
        FILE("文件", 1);

	    private String text;
	    private int value;
	    private contentType(String text, int value){
	        this.text = text;
	        this.value = value;
        }
        public String getText() {
	        return text;
        }
        public int getValue() {
	        return value;
        }
    }


}