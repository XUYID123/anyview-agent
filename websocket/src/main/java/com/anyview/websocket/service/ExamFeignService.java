package com.anyview.websocket.service;

import com.anyview.dto.SocketMsg;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;


/**
 * 使用openFeign调用exam-service的接口
 * @author linjz
 */
@Component
@FeignClient(value = "exam-service")
public interface ExamFeignService {

    /**
     * exam模块对ws模块提供的处理消息接口
     * 如果exam可以处理该消息就返回true，否则返回false
     */
    @RequestMapping("/websocket/handle")
    boolean handleMessage(SocketMsg<?> socketMsg);

    /**
     * exam模块对ws模块提供的发送学生exam状态消息
     */
    @RequestMapping("/websocket/examstatus")
    <T> void sendStudentExamStatus(@RequestParam("vId") Long vId, @RequestParam("classId") Long classId, @RequestParam("t") T t, @RequestParam("createExamUserId")Long createExamUserId);

}
