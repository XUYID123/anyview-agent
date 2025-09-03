//package com.anyview.gdb.filter;
//import com.alibaba.fastjson.JSON;
//import com.alibaba.fastjson.JSONObject;
//
//import com.anyview.gdb.wapper.RequestWrapper;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.http.HttpRequest;
//import org.apache.http.ProtocolException;
//
//
//import javax.servlet.*;
//import javax.servlet.http.HttpServletRequest;
//import java.io.BufferedReader;
//import java.io.IOException;
//import java.util.Base64;
//
///**
// * @author 廖永祺
// * @date 2025/9/2 23:20
//
// */
//@Slf4j
//public class ReplaceStreamFilter implements Filter {
//
//
//    @Override
//    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
//        RequestWrapper requestWrapper = new RequestWrapper((HttpServletRequest) request);
//
//        //GET请求不加密
//        if (requestWrapper.getMethod().equals("GET")) {
//            chain.doFilter(requestWrapper, response);
//            return;
//        }
//
//        //Feign调用，内部请求，按照不加密的逻辑放行
//        //前端 --> A  -->  B  -->  C
//        if (requestWrapper.getHeader(FeignConstant.SOURCE_KEY).equals(FeignConstant.SOURCE_VALUE)) {
//            chain.doFilter(requestWrapper, response);
//            return;
//        }
//
//        //读出json请求体
//        StringBuffer buffer = new StringBuffer();
//        String line = null;
//        BufferedReader reader = null;
//        reader = requestWrapper.getReader();
//        while ((line = reader.readLine()) != null) {
//            buffer.append(line);
//        }
//
//        //解密
//        JSONObject jsonObject = JSON.parseObject(buffer.toString());
//
//
//        String stuCode = jsonObject.getString("stuCode");
//        if (stuCode == null || stuCode.trim().isEmpty()) {
//            // 若stuCode不存在或为空，直接传递原始请求体，结束过滤器处理
//            chain.doFilter(requestWrapper, response);
//
//        }else{
//            Base64.Decoder decoder=Base64.getDecoder();
//            byte date[]=stuCode.getBytes();
//            date = decoder.decode(date);
//            String decodeStuCode=new String(date);
//
//            JSONObject decodedJson = JSON.parseObject(decodeStuCode);
//            jsonObject.putAll(decodedJson);  // 将解码后的字段合并到原始JSON中（若字段冲突，解码后的字段会覆盖原始字段）
//
//            //重置json请求体，保证下游业务无感知获取数据
//            requestWrapper.setBody(jsonObject.toJSONString().getBytes());
//
//            chain.doFilter(requestWrapper, response);
//        }
//
//
//
//    }
//}
