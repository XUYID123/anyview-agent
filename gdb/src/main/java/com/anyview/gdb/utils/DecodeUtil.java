package com.anyview.gdb.utils;

import java.util.Base64;
/**
 * @author 廖永祺
 * @date 2025/9/2 23:20
 */
public class DecodeUtil {
    public static String decode(String stuCode) {
        Base64.Decoder decoder= Base64.getDecoder();
        byte date[] = stuCode.getBytes();
        date = decoder.decode(date);
        String decodeStuCode = new String(date);
        return decodeStuCode;
    }
}
