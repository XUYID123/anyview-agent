package com.anyview.exam.util;

import java.util.Base64;

public class Base64Util {
    public static String decode(String encode){
        if (encode == null || encode.trim().isEmpty()) {
            return "";
        }
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] decode = decoder.decode(encode);
        return new String(decode);
    }
    public static String encode(String code){
        if (code == null || code.trim().isEmpty()) {
            return "";
        }
        Base64.Encoder encoder = Base64.getEncoder();
        byte[] encode = encoder.encode(code.getBytes());
        return new String(encode);
    }
}
