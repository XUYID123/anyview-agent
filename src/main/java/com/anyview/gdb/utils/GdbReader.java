package com.anyview.gdb.utils;

import com.anyview.gdb.dto.dataProcessing.Data;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.CharBuffer;



public class GdbReader {

    private StringBuilder s = new StringBuilder();

    private boolean interrupted = false;

    private BufferedReader reader;

    private BufferedWriter writer;


    public GdbReader(BufferedReader reader, BufferedWriter writer) {
        this.reader = reader;
        this.writer = writer;
    }

    public String getCache() {
        return s.toString();
    }

    public void setInterrupted(boolean interrupted) {
        this.interrupted = interrupted;
    }

    /**
     * 读取命令结果并判断是否含有错误提示信息
     *
     * @return 读取的结果
     */
    public String read(Data data) {
        int index;
        s = new StringBuilder();
        String exception, result = "";
        int size = 1024 * 4;

        CharBuffer charBuffer = CharBuffer.allocate(size);
        try {
            while (reader.read(charBuffer) != -1) {
                String temp = new String(charBuffer.array());
                temp = temp.replaceAll("[\u0000]", "");
                System.out.print(temp);
                s.append(temp);
                if (!charBuffer.hasRemaining()) {
                    data.setException("程序似乎存在死循环，打印字符数量溢满.");
                    data.setEnd(true);
                    data.setOutput(temp);
                    return result.replace("(gdb)", "");
                }
                charBuffer = CharBuffer.allocate(size);

                if (s.toString().trim().endsWith("(gdb)")) {//读取结束标志
                    result = s.toString().replace("(gdb)", "");
                    break;
                }
            }

            if ((index = result.indexOf("Program received signal")) != -1) {//调试异常
                exception = result.substring(index)
                        .replace("\n", "<br>")
                        .replace("Stu.cpp:", "")
                        .replace("SIGABRT", "SIGABRT(程序异常终止)")
                        .replace("SIGFPE", "SIGFPE(错误的算术运算)")
                        .replace("SIGILL", "SIGILL(非法指令)")
                        .replace("SIGSEGV", "SIGSEGV(非法访问内存)");
                data.setException(exception);
                data.setEnd(true);
            }

            if (result.contains("Program terminated with signal")) {
                //data.setOutput(result);
                if (!interrupted) {
                    data.setException("程序似乎存在死循环.");

                }
                data.setEnd(true);
            }

            if (result.contains("Inferior")) {//程序运行到结尾，获取标准输出
                data.setOutput(result);
                data.setEnd(true);
            }

        } catch (IOException e) {
            //e.printStackTrace();
        }
        return result;
    }


    /**
     * 读取标准输出
     *
     * @return 读取的结果
     */
    public String flush(Data data) {
        String s = read(data);
        if (data.getException().isEmpty() && !data.isEnd()) {
            try {
                writer.write("call (void)fflush(0)\n");//清空缓存，获取标准输出
                writer.flush();
                String out = read(data);
                if (out.endsWith(" ")) out = out.substring(0, out.length() - 1);
                data.setOutput(out);
            } catch (IOException e) {
                //e.printStackTrace();
            }
        }
        return s;
    }


    public String judgeInput(Data data) {
        s = new StringBuilder();
        CharBuffer charBuffer = CharBuffer.allocate(1024);
        String result = "";
        try {
            Thread.sleep(300);
            while (reader.ready()) {
                reader.read(charBuffer);
                String temp = new String(charBuffer.array());
                temp = temp.replaceAll("[\u0000]", "");
                //System.out.print(temp);
                s.append(temp);
            }
            result = s.toString().trim();
            if(!result.endsWith("(gdb)")){
                data.setNeedInput(true);
            }

        } catch (InterruptedException | IOException e) {
            //e.printStackTrace();
        }
        return result;
    }

}
