package com.anyview.gdb.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.CharBuffer;

@Slf4j
public class Killer extends Thread {
    private final String target;
    private String pid;
    private BufferedReader in;
    private BufferedWriter out;

    public Killer(String target) {
        this.target = target; //目录
    }

    private boolean isKilled(){
        StringBuilder s = new StringBuilder();
        try {
            String info = "ps -ef | grep " + target + " | grep -v grep | awk '{print $2}'\n";

            out.write(info);
            out.flush();

            Thread.sleep(200);
            CharBuffer charBuffer = CharBuffer.allocate(1024);
            while(in.ready()){
                in.read(charBuffer);
                String ss =new String(charBuffer.array());
                log.info("pid append {}", ss);
                s.append(ss);
            }
            info = "ps -ef | grep " + target + " | grep -v grep\n";

            out.write(info);
            out.flush();

            Thread.sleep(200);
            CharBuffer buffer = CharBuffer.allocate(1024);
            while(in.ready()){
                in.read(buffer);
                log.info("process append {}", new String(buffer.array()));
            }

        } catch (InterruptedException | IOException e) {
            e.printStackTrace();
        }

        if(s.toString().trim().equals("")) return true;
        else {
            pid = s.toString();
            return false;
        }
    }

    @Override
    public void run() {
        try {
            ProcessBuilder processBuilder = new ProcessBuilder("/bin/bash");
            Process process = processBuilder.start();
            out = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
            in = new BufferedReader(new InputStreamReader(process.getInputStream()));

            while (!isKilled()){
                out.write("kill -9 " + pid + "\n");
                log.info("kill -9 {}", pid);
                out.flush();
                Thread.sleep(300);
            }
            process.destroy();
            out.close();
            in.close();

        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }
}
