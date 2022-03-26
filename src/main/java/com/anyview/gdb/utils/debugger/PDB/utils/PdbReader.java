package com.anyview.gdb.utils.debugger.PDB.utils;

import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.CharBuffer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PdbReader {

    private BufferedReader reader;

    private BufferedWriter writer;

    private String s ;

    public PdbReader(BufferedReader reader, BufferedWriter writer) {
        this.reader = reader;
        this.writer = writer;
    }





    public String read(Data data) {
        s = new String();
        int size = 1024 * 4;
        //用来存储读取结果，一次读取4M的内容
        CharBuffer charBuffer = CharBuffer.allocate(size);
        try {
                String temp = null;
                while (reader.read(charBuffer) != -1) {//通过read函数把输出赋值给charBuffer
                temp = new String(charBuffer.array());
                temp = temp.replaceAll("[\u0000]", "");
                System.out.print(temp);
                s=s+temp;
                //如果一次性读取4M都没读取万输出的话，则程序似乎存在死循环，打印字符数量溢满
                if (!charBuffer.hasRemaining()) {
                    data.setException("程序似乎存在死循环，打印字符数量溢满.");
                    //存在死循环，则本次运行结束
                    data.setEnd(true);
                    data.setOutput(temp);
                    return temp;
                }
                if (s.trim().endsWith("(Pdb)")) {//读取结束标志
                    s = s.replace("(Pdb)", "");
                    break;
                }
                charBuffer = CharBuffer.allocate(size);
            }
            //获取错误提示
            if(temp.contains("Error:")){
                Integer index=0,end=0;
                String pattern1 = "([A-Z][a-z]*)*(Error:)";
                Pattern r1 = Pattern.compile(pattern1);
                Matcher m1 = r1.matcher(temp);
                while (m1.find()){
                  index=temp.indexOf(m1.group());
                }
                //在调试模式下没有Uncaught exception
                end=(temp.indexOf("Uncaught exception")==-1)?temp.length()-1:temp.indexOf("Uncaught exception");
                    data.setEnd(true);
                    data.setException(temp.substring(index,end));
            }
            if(s.contains("The program finished and will be restarted")){
                data.setEnd(true);
            }
//                s.append(temp);
        } catch (IOException e) {
//            e.printStackTrace();
        }
        return s;
    }




}
