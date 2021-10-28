package com.anyview.exam.service;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamSocketMsg;
import com.anyview.exam.websocket.WebsocketServer;

import java.io.IOException;

public interface WebsocketService {
    void dealwithMessage(ExamSocketMsg examSocketMsg, WebsocketServer websocketServer) throws IOException;
}
