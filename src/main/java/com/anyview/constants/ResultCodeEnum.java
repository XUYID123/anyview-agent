package com.anyview.constants;

import org.omg.CORBA.DynAnyPackage.Invalid;

/**
 * @Author CZM
 * @create 2020/10/25 19:55
 * 返回消息状态码
 */
public enum ResultCodeEnum {

    CUSTOM_SIMPLE_ERROR_MESSAGE(1, "自定义错误消息(不需要用户确定,过几秒后消失)"),
	CUSTOM_IMPORTANT_ERROR_MESSAGE(2, "重要的自定义错误消息(需要用户确定,直到用户确定才消失)"),
	SUCCESS(200,"响应成功"),
    ERROR(500,"系统错误"),
    NOT_PERMISSION(405,"当前用户无访问权限"),
    NOT_FOUND(404,"对应路径找不到"),
    IDENTITY_INVALID(403,"当前用户状态失效"),
    BAG_REQUEST(400, "错误请求"),
    SchemeRes(31,"作业表响应"),
    QuestionRes(41,"题目内容响应"),
    UpdateAccumTimeRes(70, "更新学生做题时间"),
    NOT_TOKEN_REQUEST(401,"非法请求头！，缺少token"),
    INVALID_WEBSOCKET_CONNECTION(406,"非法websocket连接，缺少token或token无效"),
    XDB_DATA_OUTDATED(407,"编译相关数据过期被清理"),
    XDB_DEBUG_DATA_OUTDATED(408,"编译相关数据过期被清理");


    private Integer code;
    private String message;

    ResultCodeEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
