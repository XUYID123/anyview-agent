package com.anyview.user.utils;

import javax.servlet.http.HttpServletRequest;

/**
 * @author 欧家骏
 * @date 2021/11/28 16:30:00
 */
public class IpUtils {

    /**
     * 在请求头中 , 通过这个属性 , 可以获取到请求到网关的用户的ip地址
     */
    private static final String X_FORWARDED_FOR = "x-forwarded-for";

    /**
     * ip unknown标识
     */
    private static final String UNKNOWN = "unknown";

    /**
     * 英文逗号
     */
    private static final String SEPARATOR = ",";

    /**
     * 数据库中ip最大长度
     */
    private static final int MAX_LEN_IP = 20;

    /**
     * 获取请求ip
     * @author oujiajun
     * @param request http请求
     * @return ip字符串
     */
    public static String getIpAddress(HttpServletRequest request){
        String ipAddress = "";
        try {
            ipAddress = request.getHeader(X_FORWARDED_FOR);
            // 堡垒机存在多层代理，所以只要第一节ip即可（真实ip），XFF获得的字段以逗号分隔
            if (ipAddress != null && ipAddress.length() > 15 && ipAddress.contains(SEPARATOR)) {
                if (ipAddress.indexOf(SEPARATOR) > 0) {
                    ipAddress = ipAddress.substring(0, ipAddress.indexOf(SEPARATOR));
                }
            }
            // 简单处理获取ip过长的问题
            if (ipAddress != null && ipAddress.length() > MAX_LEN_IP) {
                ipAddress = ipAddress.substring(0, MAX_LEN_IP);
            }
        } catch (Exception e) {
            e.printStackTrace();
            ipAddress = "";
        }
        return ipAddress;
    }
}
