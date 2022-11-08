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
        // 含有bom的UTF8
        String encode = EncodeUtil.getEncode(bytes, false);
        if (EncodeUtil.CODE_UTF8_BOM.equals(encode)) {
            if (!isContainBOM(bytes)) {
                return new String(bytes);
            }
            byte[] contentAfterFirst3Bytes = new byte[bytes.length - 3];
            System.arraycopy(bytes, 3, contentAfterFirst3Bytes, 0, contentAfterFirst3Bytes.length);
            return new String(contentAfterFirst3Bytes);
        }
        if (Objects.isNull(encode) || "".equals(encode)) {
            throw new RuntimeException("不支持该编码格式");
        }
        return new String(bytes, encode);
    }


    /**
     * 判断是否含有bom
     *
     * @param bytes 输入byte数组
     * @return 是否含有bom
     */
    private static boolean isContainBOM(byte[] bytes) {
        boolean result = false;
        byte[] bom = Arrays.copyOf(bytes, 3);
        // BOM encoded as ef bb bf
        String content = new String(Hex.encodeHex(bom));
        if ("efbbbf".equalsIgnoreCase(content)) {
            result = true;
        }
        return result;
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
