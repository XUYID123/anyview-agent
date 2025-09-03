package com.anyview.gdb.utils;

import java.util.Base64;

public class DecodeUtil {
    public static String decode(String encode){
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] decode = decoder.decode(encode);
        return new String(decode);
    }
}
