package com.anyview.exercise.util;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * 执行shell命令的工具类
 * @Author hwy
 * @Date 2021/9/6
 */

@Slf4j
public class ShellUtil {

    /**
     * 执行shell命令
     * @param command 命令字符串
     */
    public static void execShell(String command){
        try {
            ProcessBuilder builder = new ProcessBuilder();
            builder.command("/bin/sh", "-c", command);
            Process process = builder.start();
            int exitCode = process.waitFor();
            assert exitCode == 0;
            process.destroy();
        } catch (InterruptedException | IOException e) {
            log.error("执行shell命令异常", e);
        }
    }

}
