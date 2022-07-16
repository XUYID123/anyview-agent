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
        String remoteAddr = request.getHeader(X_FORWARDED_FOR);
        // 如果通过多级反向代理，X-Forwarded-For的值不止一个，而是一串用逗号分隔的IP值，此时取X-Forwarded-For中第一个非unknown的有效IP字符串
        if (isEffective(remoteAddr) && (remoteAddr.contains(SEPARATOR))) {
            String[] array = remoteAddr.split(SEPARATOR);
            for (String element : array) {
                if (isEffective(element)) {
                    remoteAddr = element;
                    break;
                }
            }
        }
        if (!isEffective(remoteAddr)) {
            remoteAddr = request.getHeader("x-real-ip");
        }
        if (!isEffective(remoteAddr)) {
            remoteAddr = request.getRemoteAddr();
        }
        // 简单处理获取ip过长的问题
        if (remoteAddr != null && remoteAddr.length() > MAX_LEN_IP) {
            remoteAddr = remoteAddr.substring(0, MAX_LEN_IP);
        }
        return remoteAddr;
    }


    /**
     * 远程地址是否有效.
     *
     * @param remoteAddr 远程地址
     * @return true代表远程地址有效，false代表远程地址无效
     */
    private static boolean isEffective(final String remoteAddr) {
        boolean isEffective = false;
        if ((null != remoteAddr) && (!"".equals(remoteAddr.trim())) && (!UNKNOWN.equalsIgnoreCase(remoteAddr.trim()))) {
            isEffective = true;
        }
        return isEffective;
    }
}
