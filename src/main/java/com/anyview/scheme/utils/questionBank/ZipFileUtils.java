package com.anyview.scheme.utils.questionBank;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * @author dada
 * @date 2020/11/9-1:11
 */
public class ZipFileUtils {
    /**
     * 获取文件原来内容
     * @param zipEntry zip条目
     * @param zipFile  zip文件
     * @return
     * @throws IOException
     */
    public static String getFileString(ZipEntry zipEntry, ZipFile zipFile) throws IOException {
        return new String(getFileByteArray(zipEntry, zipFile));
    }

    /**
     * 获取zipEntry对应的字节数组
     * @param zipEntry zip条目
     * @param zipFile  zip文件
     * @return
     * @throws IOException
     */
    public static byte[] getFileByteArray(ZipEntry zipEntry, ZipFile zipFile) throws IOException {
        InputStream inputStream = zipFile.getInputStream(zipEntry);
        return getFileByteArray(inputStream);
    }

    /**
     * 获取zipEntry字节数组字符串
     * @param zipEntry zip条目
     * @param zipFile  zip文件
     * @return
     * @throws IOException
     */
    public static String getFileByteArrayString(ZipEntry zipEntry, ZipFile zipFile) throws IOException {
        return Arrays.toString(getFileByteArray(zipEntry, zipFile)).replace(" ","");
    }

    /**
     * 获取文件原来内容
     * @param inputStream 文件输入流
     * @return 文件对应字符串
     * @throws IOException
     */
    public static String getFileString(InputStream inputStream) throws IOException {
        return new String(getFileByteArray(inputStream));
    }

    /**
     * 获取文件字节数组字符串
     * @param inputStream 文件输入流
     * @return 字节数组的字符串
     * @throws IOException
     */
    public static String getFileByteArrayString(InputStream inputStream) throws IOException {
        return Arrays.toString(getFileByteArray(inputStream)).replace(" ","");
    }

    /**
     * 获取zipEntry对应的子节数组
     * @param inputStream 文件输入流
     * @return 文件对应字节数组
     * @throws IOException
     */
    public static byte[] getFileByteArray(InputStream inputStream) throws IOException {
        return org.apache.commons.io.IOUtils.toByteArray(inputStream);
    }

    /**
     * 根据entry获取是否为对应类型
     * @param zipEntry
     * @param type 文件类型
     * @return 判断zipEntry对应条目名称对应的文件名是否是type类型
     */
    public static boolean isTypeForEntry(ZipEntry zipEntry, String type) {
        return isType(getFileName(zipEntry),type);
    }

    /**
     * 根据entry获取是否是对应的文件
     * @param zipEntry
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
     * @return
     */
    public static boolean isType(String fileName, String type) {
        int lastIndexOfPoint = fileName.lastIndexOf(".");
        if (isNotAValidIndex(lastIndexOfPoint)) {
            return false;
        }
        return fileName.substring(lastIndexOfPoint + 1).equalsIgnoreCase(type);
    }

    /**
     * 判断是否为对应目标文件
     * @param queriedFileName 传入文件名
     * @param targetFileName 目标文件名
     * @return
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


        return prefixOfTargetFileName.equals(prefixOfQueriedFileName) && suffixOfTargetFileName.equalsIgnoreCase(suffixOfQueriedFileName);
    }

    /**
     * 获取对应zipEntry对应的名称
     * @param zipEntry
     * @return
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
