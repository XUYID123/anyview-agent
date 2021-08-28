package com.anyview.utils.similarCalculations;

import com.anyview.constants.DetectionEnum;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.ArrayList;

/**
 * 代码检测的文件工具类
 * @Author hwy
 * @Date 2021/4/10
 */

@Slf4j
public class FileUtil {

    public static boolean deleteDir(File dir) {
        if (dir.isDirectory()) {
            String[] children = dir.list();
            //递归删除目录中的子目录下
            for (int i = 0; i < children.length; i++) {
                boolean success = deleteDir(new File(dir, children[i]));
                if (!success) {
                    return false;
                }
            }
        }
        //目录此时为空，可以删除
        return dir.delete();
    }

    public static void getFolder(File[] files, ArrayList children, DetectionEnum.LanguageEnum languageEnum) {
        if (files.length > 0) {
            for (File file1 : files) {
                if (!file1.isDirectory()) {
                    log.info("不是directory");
                    String fileName = file1.getName();
                    String prefix = fileName.substring(fileName.lastIndexOf(".") + 1);
                    switch (languageEnum.name()) {
                        case "ALL":
                            if ("txt".equals(prefix) || "c".equals(prefix) || "cpp".equals(prefix) || "java".equals(prefix)
                                    || "TXT".equals(prefix) || "C".equals(prefix) || "CPP".equals(prefix) || "JAVA".equals(prefix)) {
                                children.add(file1.getAbsolutePath());
                            }
                            break;
                        case "C":
                            if ("c".equals(prefix) || "C".equals(prefix)) {
                                children.add(file1.getAbsolutePath());
                            }
                            break;
                        case "CPP":
                            if ("cpp".equals(prefix) || "CPP".equals(prefix)) {
                                children.add(file1.getAbsolutePath());
                            }
                            break;
                        case "JAVA":
                            if ("java".equals(prefix) || "JAVA".equals(prefix)) {
                                children.add(file1.getAbsolutePath());
                            }
                            break;
                        default:
                            break;
                    }
                }
            }
        }
    }

}
