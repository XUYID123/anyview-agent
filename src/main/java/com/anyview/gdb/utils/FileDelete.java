package com.anyview.gdb.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.File;

/**
 *  作用：通道关闭的时候删除整个文件目录
 *  author：permission
 */
@Slf4j
public class FileDelete {
    public static String dirToFile(String dirname){
        String filename=new String("");
        String[] filename1=dirname.split("/");
        System.out.println(filename1[filename1.length-1]);
        return filename1[filename1.length-1].replace("DS","DC").replace("Ex","PE");
    }

    public static void removeDir(File dir) {
        File[] files=dir.listFiles();
        for(File file:files){
            if(file.isDirectory()){
                removeDir(file);
            }else{
                log.info(file+":"+file.delete());
            }
        }
        log.info(dir+":"+dir.delete());
    }

}
