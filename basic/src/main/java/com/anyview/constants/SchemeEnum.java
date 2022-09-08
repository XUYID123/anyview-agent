package com.anyview.constants;

/**
 * 作业表相关类型
 */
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

	public enum LimitFileTypeEnum {
		/** 限制上传的文件类型 */
		picture("图片", 0),
		voice("音频", 1),
		video("视频", 2),
		archive("压缩包/压缩文件", 3);

		private final String text;

		private final Integer value;

		LimitFileTypeEnum(String status, int desc) {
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

	public enum EnabledSubmitArchiveEnum {
		/** 是否可上传附件 */
		no("不能上传附件", 0),
		yes("可以上传附件", 1);

		private final String text;

		private final Integer value;

		EnabledSubmitArchiveEnum(String status, int desc) {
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
        FILL_THE_BLANKS("填空题",3),
		WITHOUT_SIMILARITY_CODE("不要计算相似度的编程题", 4),
		CODE("计算相似度的编程题", 5);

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

    public enum questionKind {
		/**
		 * 题目类型
		 */
        PROGRAM_QUESTION("编程题", 1),
        PRACTICE_QUESTION("练习题", 2);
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



}