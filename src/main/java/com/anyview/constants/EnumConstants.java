package com.anyview.constants;

public class EnumConstants {

	// 角色权限
	public enum authorityEnum {

		superManager(-1),
		schoolManager(1),
		teacher(0),
		student(3);

		private final Long value;

		authorityEnum(long roleId) {
			this.value = roleId;
		}

		public Long getValue() {
			return value;
		}

	}

	public enum publiclevelEnum {
        /**公开级别*/
        secrecy("完全保密", 0),
		schoolOpen("公开给特定学校", 1),
		openAll("完全公开", 2),
		ownSchoolOpen("本校公开", 3);
		private int value;

		private String text;

		private publiclevelEnum(
				String status,
				int desc
		) {
			text = status;
			value = desc;
		}

		/**
		 * @return 当前枚举对象的值。
		 */
		public int getValue() {
			return value;
		}

		/**
		 * @return 当前状态的中文描述。
		 */
		public String getText() {
			return text;
		}
	}

	// 公开级别
	public enum questionType {

		ProgrammingQuestion("编程题", 0),
		FillInTheBlankQuestion("填空题", 1),
		CorrectingMistakeQuestion("改错题", 2),
		Example("例题", 3);
		private int id;

		private String name;

		private questionType(
				String name,
				int id
		) {
			this.name = name;
			this.id = id;
		}

		public int getId() {
			return id;
		}

		public String getName() {
			return name;
		}
	}

}