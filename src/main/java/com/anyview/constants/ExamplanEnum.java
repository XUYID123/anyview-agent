package com.anyview.constants;

/**
 * @Author CZM
 * @create 2020/7/30 22:04
 * 测验常量定义
 */
public class ExamplanEnum {

	/** examplan存在redis的key前缀 */
	public static String EXAMPLAN_REDIS_PRE = "ExamPlan_Class_";

	/** exam订阅、发布的channel */
	public static final String EXAM_CHANNEL="exam_message_channel";

	/** 题目通过的channel */
	public static final String QUESTION_PASS_CHANNEL="question_pass_channel";

	public enum kindEnum {
		/** 考试编排种类 */
		manual("手动", 0),
		automatic("自动", 1);

		private String text;

		private Integer value;

		private kindEnum(String status, int desc) {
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

	public enum ExamStatusEnum {
		/** 考试编排状态 */
		notStarted("未开始", 2),
		prepare("准备中", 1),
		starting("进行中", 0),
		end("已结束", 3);

		private String text;

		private Integer value;

		private ExamStatusEnum(String status, int desc) {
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

	public enum OperationEnum {
		/** 考试编排操作 */
		prepared("准备", 0),
		start("开始", 1),
		delayed("延时", 2),
		end("结束", 3),
		correct("批改", 4);

		private String text;

		private Integer value;

		private OperationEnum(String status, int desc) {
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

	public enum StudentExamStatusEnum {

		/** 学生考试状态 */
		offLine("离线", 0),
		absent("缺考", 1),
		starting("进行中", 2),
		submit("已提交", 3);

		private String text;

		private Integer value;

		private StudentExamStatusEnum(String status, int desc) {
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

	public enum StudentExamExerciseStatusEnum {

		/** 学生考试做题状态 */
		notStarted("未开始", 0),
		starting("进行中", 1),
		pass("已通过", 2);

		private String text;

		private Integer value;

		private StudentExamExerciseStatusEnum(String status, int desc) {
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

	public enum ExamSocketMsgType {
		/** websocket类型 */
		startExam(201, "开始考试"),
		delayExam(202, "考试延长时间"),
		endExam(203, "考试结束"),
		prepareExam(205, "准备考试"),
		submitSuccessRes(204, "交卷成功响应"),
		submitFailRes(223,"此时不能交卷响应"),

		unknownRequest(404,"未知请求"),
		getExamPlanReq(206, "获取考试安排请求"),
		getOneSchemeReq(207, "获取作业表请求"),
		submitExamReq(208, "提交答卷请求"),
		changeExerciseReq(213, "题目切换请求"),
		getHistoryExamReq(215, "获取历史考试请求"),
		ifSubmitedReq(217, "是否已交卷请求"),

//		getExamPlanRes(209, "获取考试安排响应"),
		getOneSchemeRes(210, "获取作业表响应"),
		gubmitExamRes(211, "提交答卷响应"),
		noUsedableExamRes(212, "无可用考试响应"),
		changeExerciseRes(214, "题目切换响应"),
		getHistoryExamRes(216, "获取历史考试响应"),
		submitedRes(218,"已交卷响应"),
		unSubmitRes(219,"未提交响应"),
		receivedSuccessfully(222, "成功接收消息推送"),
		heartBeatReq(117, "心跳包请求"),
		forcedToLogoutRes(119,"强制登出响应"),
		expiredToken(-1,"token超时失效"),

		studentStatusChange(300, "学生状态改变"),
		studentOnLine(301, "学生上线"),
		studentOffLine(302, "学生下线"),

		checkOnLineTime(400, "在线计时"),
		checkQuestionTime(401, "题目计时"),
		flushTokenLive(402,"用户存在动作"),
		expTokenLive(403, "滞留页面超时"),
		examStatusChange(404, "学生测验状态改变"),
		examExerciseChange(405, "学生做题状态改变");

		private Integer type;
		private String message;
		private ExamSocketMsgType(Integer type, String message) {
			this.type = type;
			this.message = message;
		}

		public Integer getType() {
			return type;
		}

		public String getMessage() {
			return message;
		}

	}
}
