package com.anyview.gdb.websocket;

import com.anyview.dto.UserInfo;
import com.anyview.gdb.controller.CodeController;
import com.anyview.gdb.utils.Killer;
import com.anyview.utils.JwtUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.io.FileUtils;
import org.aspectj.apache.bcel.classfile.Code;

import javax.websocket.Session;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * @author dada
 * @date 2021/9/30-18:02
 */
@Slf4j(topic = "websocket")
@Data
public class CodeControllerHelper {

    private Session session;

    private CodeController codeController;

    private String token;

    private UserInfo userInfo;

    private Date lastUsedTime;

    private String sessionId;

    public CodeControllerHelper(Session session, CodeController codeController, String token){
        this.session = session;
        this.codeController = codeController;
        this.token = token;
        userInfo = JwtUtil.getCurrentUser(token);
        lastUsedTime = new Date();
        sessionId = DigestUtils.md5Hex(session.getId());
    }

    public void clean() {
        String sessionId = DigestUtils.md5Hex(session.getId());
        log.info("session id:[{}]正在删除对应数据，并即将关闭session",sessionId);
        //文件夹形式存储一道题目的所有文件
        String path = "/var/my_anyview1/linux_any/" + sessionId;
        File filePath = new File(path);
        try {
            FileUtils.deleteDirectory(filePath);
            log.info("session id:[{}]删除目录完毕",session.getId());
        } catch (IOException e) {
            log.error("文件删除[{}]失败:", filePath.getName());
            log.error("ERROR FOUND:", e);
        }

        Killer.KILLER_THREAD_POOL.submit(new Killer(sessionId));
        try {
            session.close();
        } catch (IOException e) {
            log.error("ERROR FOUND:", e);
        }

        log.info("session id:[{}]删除相关数据完毕",sessionId);
    }

    public void updateMessage() {
        lastUsedTime = new Date();
    }

    public String getMessage() {
        return "username:[" +
                userInfo.getName() +
                "],lastUsedTime:[" +
                lastUsedTime +
                "],session state:[" +
                session.isOpen()
                + "],session id:[" +
                sessionId + "]\n";
    }

    public boolean judgeOutDated(Date now) {
        long outDatedTime = TimeUnit.MINUTES.toMillis(20);
        return now.getTime() - outDatedTime < lastUsedTime.getTime();
    }
}
