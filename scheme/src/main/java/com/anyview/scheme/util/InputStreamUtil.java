package com.anyview.scheme.util;

import org.apache.commons.codec.binary.Hex;
import org.apache.commons.io.IOUtils;
import org.mozilla.universalchardet.UniversalDetector;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

/**
 * @author fzw
 * @date 2022-09-17 20:22
 */
public class InputStreamUtil {

    /**
     * 获取文件原来内容, 根据不同编码格式
     * @param inputStream 文件输入流
     * @return 文件对应字符串
     * @throws IOException ：
     */
    public static String getString(InputStream inputStream) throws IOException {
        byte[] bytes = getByteArray(inputStream);
        String encode = getEncode(bytes);
        if (Objects.isNull(encode)) {
            throw new RuntimeException("不支持该文件编码集");
        }
        return new String(bytes, encode);
    }


    /**
     * 获取一个字符数组字符集
     * @param bytes 输入byte数组
     * @return 字符集
     */
    private static String getEncode(byte[] bytes) {
        int readSize = 100;
        if (bytes.length < 100) {
            readSize = bytes.length;
        }
        UniversalDetector detector = new UniversalDetector(null);
        //给部分数据去识别
        detector.handleData(bytes, 0, readSize);
        detector.dataEnd();
        //返回字符集
        return detector.getDetectedCharset();
    }

    /**
     * 获取文件字节数组字符串
     * @param inputStream 文件输入流
     * @return 字节数组的字符串
     * @throws IOException ：
     */
    public static String getByteArrayString(InputStream inputStream) throws IOException {
        return Arrays.toString(getByteArray(inputStream)).replace(" ","");
    }

    /**
     * 获取从文件输入流
     * @param inputStream 文件输入流
     * @return 文件对应字节数组
     * @throws IOException ：
     */
    public static byte[] getByteArray(InputStream inputStream) throws IOException {
        return IOUtils.toByteArray(inputStream);
    }



}
