package com.anyview.scheme.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * @author dada
 * @date 2020/11/9-1:11
 * ZipName的各种样式
 * zip目录不能有任何中文
 * PY01TH03/
 * PY01TH03/Attr.xlsx
 * PY01TH03/Dx.py
 * PY01TH03/Tools.py
 * PY01TH03/__pycache__/
 * PY01TH03/__pycache__/Dx.cpython-38.pyc
 * PY01TH03/__pycache__/Stds.cpython-38.pyc
 * PY01TH03/__pycache__/Tools.cpython-38.pyc
 */
public class ZipFileUtil {

    /**
     * 判断该entry是否为文件
     * @param zipEntry :
     * @return :
     */
    public static boolean isFile(ZipEntry zipEntry) {
        return !zipEntry.getName().endsWith("/");
    }

    /**
     * 获取该entry深度 以最外的压缩包为第0层
     * @param zipEntry :
     * @return :
     */
    public static int getDepth(ZipEntry zipEntry) {
        return zipEntry.getName().split("/").length -1;
    }

    /**
     * 判断该entry是否为目标深度 以最外的压缩包为第0层
     * @param zipEntry :
     * @return :
     */
    public static boolean isTargetDepth(ZipEntry zipEntry, int targetDepth) {
        return getDepth(zipEntry) == targetDepth;
    }

    /**
     * 判断父目录是否为目标目录
     * 支持正则表达式
     * @param zipEntry :
     * @return :
     */
    public static boolean isTargetFatherDirectoryName(ZipEntry zipEntry,String targetFatherDirectoryName) {
        String[] names = zipEntry.getName().split("/");
        if (names.length == 1) {
            return false;
        }
        return names[names.length - 2].matches(targetFatherDirectoryName);
    }

    /**
     * 根据entry获取是否是对应的文件
     * @param zipEntry ：
     * @param targetFile 目标文件
     * @return 判断zipEntry对应条目名称对应的文件名是否是目标文件名
     */
    public static boolean isTargetFileByEntry(ZipEntry zipEntry, String targetFile) {
        return isTargetFile(getFileName(zipEntry),targetFile);
    }

    /**
     * 获取文件对应类型
     * @param fileName 文件名称
     * @return 文件类型
     */
    public static String getFileType(String fileName) {
        int lastIndexOfPoint = fileName.lastIndexOf(".");
        if (isNotAValidIndex(lastIndexOfPoint)) {
            return "";
        }
        return fileName.substring(lastIndexOfPoint + 1);
    }

    /**
     * 判断是否为对应文件种类
     * @param fileName 文件名
     * @param type 文件种类
     * @return ：
     */
    public static boolean isType(String fileName, String type) {
        int lastIndexOfPoint = fileName.lastIndexOf(".");
        if (isNotAValidIndex(lastIndexOfPoint)) {
            return false;
        }
        return fileName.substring(lastIndexOfPoint + 1).equalsIgnoreCase(type);
    }

    /**
     * 判断是否为对应目标文件（支持正则匹配）
     * @param queriedFileName 传入文件名
     * @param targetFileName 目标文件名
     * @return ：
     */
    public static boolean isTargetFile(String queriedFileName, String targetFileName) {
        int lastIndexOfPointOfTargetFileName = targetFileName.lastIndexOf(".");
        int lastIndexOfPointOfQueriedFileName = queriedFileName.lastIndexOf(".");
        //都无后缀直接比较
        if (isNotAValidIndex(lastIndexOfPointOfQueriedFileName) && isNotAValidIndex(lastIndexOfPointOfTargetFileName)) {
            return queriedFileName.equals(targetFileName);
        }
        //目标文件和当前文件其中有一个是无后缀名的，则返回不相同
        if (isNotAValidIndex(lastIndexOfPointOfQueriedFileName) || isNotAValidIndex(lastIndexOfPointOfTargetFileName)) {
            return false;
        }

        String prefixOfTargetFileName = targetFileName.substring(0, lastIndexOfPointOfTargetFileName);
        String suffixOfTargetFileName = targetFileName.substring(lastIndexOfPointOfTargetFileName + 1);

        String prefixOfQueriedFileName = queriedFileName.substring(0, lastIndexOfPointOfQueriedFileName);
        String suffixOfQueriedFileName = queriedFileName.substring(lastIndexOfPointOfQueriedFileName + 1);

        return prefixOfQueriedFileName.matches(prefixOfTargetFileName) && suffixOfTargetFileName.equalsIgnoreCase(suffixOfQueriedFileName);
    }

    /**
     * 获取对应zipEntry对应的名称
     * @param zipEntry ：
     * @return ：
     */
    public static String getFileName(ZipEntry zipEntry) {
        String zipEntryName = zipEntry.getName();
        int lastIndexOfBackslash = zipEntryName.lastIndexOf("/");

        //最外层文件 1.txt
        if (isNotAValidIndex(lastIndexOfBackslash)) {
            return zipEntryName;
        }

        if (lastIndexOfBackslash == zipEntryName.length() - 1) {
            String stringBeforeLastIndexOfBackslash = zipEntryName.substring(0, lastIndexOfBackslash);


            int indexOfBackFlash = stringBeforeLastIndexOfBackslash.indexOf("/");
            if (isNotAValidIndex(indexOfBackFlash)) {
                //最外层文件夹 dir/
                return stringBeforeLastIndexOfBackslash;
            }

            //内层文件夹 dir1/dir2/
            return stringBeforeLastIndexOfBackslash.substring(indexOfBackFlash + 1, lastIndexOfBackslash);
        }

        //内层文件 dir/file
        return zipEntryName.substring(lastIndexOfBackslash + 1);
    }

    private static boolean isNotAValidIndex(int index) {
        return index == -1;
    }

}
