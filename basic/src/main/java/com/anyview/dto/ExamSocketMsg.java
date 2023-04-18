package com.anyview.dto;

import com.alibaba.fastjson.annotation.JSONField;
import com.alibaba.fastjson.annotation.JSONType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author CZM
 * @create 2020/11/4
 * 测验websocket通讯外层实体
 */
@JSONType(orders = {"type","content","timestamp","currentTime","token"})
@Data
@NoArgsConstructor
public class ExamSocketMsg<T> implements Serializable {

    private Integer type;

    private T content;

    /**用于前端标识*/
    private String timestamp;

    private Date currentTime;

    private String token;


    public ExamSocketMsg(Integer type, T content, Date currentTime, String timestamp) {
        this.type = type;
        this.content = content;
        this.currentTime = currentTime;
        this.timestamp = timestamp;
    }

    public ExamSocketMsg(Integer type, Date currentTime,String timestamp) {
        this.type = type;
        this.currentTime = currentTime;
        this.timestamp = timestamp;
    }

    public ExamSocketMsg(Integer type, T content, Date currentTime) {
        this.type = type;
        this.content = content;
        this.currentTime = currentTime;
    }

    public ExamSocketMsg(Integer type, Date currentTime) {
        this.type = type;
        this.currentTime = currentTime;
    }


    @JsonIgnore
    public static <T> ExamSocketMsg getInstance(Integer type, T t, String timestamp) {
        return new ExamSocketMsg(type, t, new Date(), timestamp);
    }

    @JsonIgnore
    public static <T> ExamSocketMsg getInstance(Integer type, String timestamp) {
        return new ExamSocketMsg(type, new Date(), timestamp);
    }

    @JsonIgnore
    public static <T> ExamSocketMsg getInstance(Integer type, T t) {
        return new ExamSocketMsg(type, t, new Date());
    }

    @JsonIgnore
    public static <T> ExamSocketMsg getInstance(Integer type) {
        return new ExamSocketMsg(type, new Date());
    }
}
