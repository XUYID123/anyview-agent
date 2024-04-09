package com.anyview.gdb.utils.debugger.GDB.utils;

import com.anyview.gdb.utils.debugger.GDB.constant.GdbErrorCode;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.CharBuffer;

@Slf4j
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

        //用来存储读取结果，一次读取4M的内容
        CharBuffer charBuffer = CharBuffer.allocate(size);
        try {

            while (reader.read(charBuffer) != -1) {//通过read函数把输出赋值给charBuffer
                String temp = new String(charBuffer.array());
                System.out.println(temp);
                temp = temp.replaceAll("[\u0000]", "");
//              System.out.print(temp);
                s.append(temp);
                //如果一次性读取4M都没读取万输出的话，则程序似乎存在死循环，打印字符数量溢满
                if (!charBuffer.hasRemaining()) {
                    data.setException("程序似乎存在死循环，打印字符数量溢满.");
                    //存在死循环，则本次运行结束
                    data.setEnd(true);
                    data.setOutput(temp);
                    return result.replace("(gdb)", "");
                }

                if (s.toString().trim().endsWith("(gdb)")) {//读取结束标志
                    result = s.toString().replace("(gdb)", "");
                    break;
                }
                charBuffer = CharBuffer.allocate(size);
            }

            if ((index = result.indexOf("Program received signal")) != -1) {//调试异常
                writer.write("bt" + "\n");
                writer.flush();
                exception = result.substring(index)
                        .replace("\n", "<br>")
                        // todo 出现Stu.cpp
                        .replace("Stu.cpp:", "")
                        .replace("SIGABRT", "SIGABRT(程序异常终止)")
                        .replace("SIGFPE", "SIGFPE(错误的算术运算)")
                        .replace("SIGILL", "SIGILL(非法指令)")
                        .replace("SIGSEGV", "SIGSEGV(非法访问内存)");
                if(!read(data).contains("at Stu")){
                    exception=exception+"please check your code";
                }
                data.setException(exception);
                data.setEnd(true);
            }

            if ((index = result.indexOf("Program terminated with signal")) != -1) {
                exception = result.substring(index)
                        .replace("\n", "<br>")
                        .replace("SIGSYS, Bad system call.", GdbErrorCode.Bad_System_Call+"  程序中可能含有内存异常错误");
                // 临时日志，如果有大量的日志出现，说明我们的seccomp规则有问题，需要修改
                if (exception.contains(GdbErrorCode.Bad_System_Call)) {
                    log.warn("涉及非法调用，程序已终止");
                }
                //data.setOutput(result);
                if (!interrupted) {
                    data.setException(exception);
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
        //返回经处理后的读取结果(已经判断是否有错误的提示输出)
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
                //在java调用gdb是全缓存的，也就是说你在Dx.cpp里面的输出要塞满缓存区才会输出到打印到IDEA的控制台。但可以通过执行下列命令，提前输出Dx.cpp中的print函数输出
                writer.write("call (void)fflush(0)\n");//清空缓存，获取标准输出
                writer.flush();
                //如果向gdb输入命令立即读取结果，有一定可能会在该命令的输出尚未打印前就执行读取操作
                //本次读取到空的输出，下一次读取则会读取到本次输出，造成一系列严重问题
                //此处令线程睡眠10毫秒，或许有其他解决方案
                Thread.sleep(10);
                String out = read(data);
                if (out.endsWith(" ")) {
                    out = out.substring(0, out.length() - 1);
                }
                data.setOutput(out);
            } catch (IOException e) {
                e.printStackTrace();
                // throw e;
            } catch (InterruptedException e) {
                e.printStackTrace();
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
            //ready函数就是看缓冲区是否有数据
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
