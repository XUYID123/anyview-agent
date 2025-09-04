package com.anyview.gdb.utils;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;

import java.util.Base64;
import java.util.List;
/**
 * @author lyq
 * @date 2025-9-4
 * @description 解密base64加密数据
 */
public class DecodeUtil {
    public static String decode(String encode){
        if (encode == null || encode.trim().isEmpty()) {
            return "";
        }
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] decode = decoder.decode(encode);
        return new String(decode);
    }

    public static List<CodingFileInfo> decodeList(List<CodingFileInfo> codingFileInfos){
        if (codingFileInfos == null) {
            return codingFileInfos;
        }

        for (CodingFileInfo info : codingFileInfos) {

            if (info == null) {
                continue;
            }

            String encodedContent = info.getCodeContent();
            String decodedContent = decode(encodedContent);
            info.setCodeContent(decodedContent);
        }
        return codingFileInfos;
    }
}

