package com.anyview.test.util;

import java.util.UUID;

/**
 * @author Makonike
 * @date 2022-05-23 21:19
 **/
public class ExamFileUtil {

    public final static  String SIZE_B = "B";

    public final static String SIZE_M = "M";

    public final static String SIZE_G = "G";

    public final static String SIZE_K = "K";

    public final static String SIZE_T = "T";

    /**
     * 检查文件大小
     * @param len 文件的len,B为单位的
     * @param size 文件需要的大小
     * @param unit size的单位
     * @return len的大小是否小于size.unit
     */
    public static boolean checkFileSize(Long len, Double size, String unit) {
        double fileSize = 0.0;
        if (SIZE_G.equals(unit)) {
            fileSize = (double)len / (1024 * 1024 * 1024);
        } else if (SIZE_M.equals(unit)) {
            fileSize = (double)len / (1024 * 1024);
        } else if (SIZE_K.equals(unit)) {
            fileSize = (double)len / 1024 ;
        } else if (SIZE_B.equals(unit)) {
            fileSize = (double)len ;
        }
        return fileSize <= size;
    }

    /**
     * 生成文件名称
     * @param filename 原始文件名称或类型
     * @return 生成的文件名称
     */
    public static String getFileName(String filename){
        return getFileName()+filename;
    }

    public static String getFileName() {
        return UUID.randomUUID().toString().replace("-","");
    }
}
