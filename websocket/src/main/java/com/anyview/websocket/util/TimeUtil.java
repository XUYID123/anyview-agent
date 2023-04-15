package com.anyview.websocket.util;

import sun.util.calendar.ZoneInfo;

import java.util.Calendar;
import java.util.Date;

/**
 * @Author CZM
 * @create 2020/11/21
 */
public class TimeUtil {

    /**
     * 获取本学期开始时间
     * @return
     */
    public static Date getStartDate() {
        Calendar calendar = Calendar.getInstance(ZoneInfo.getTimeZone("Asia/Shanghai"));
        int year = calendar.get(Calendar.YEAR);
        int mounth = calendar.get(Calendar.MONTH);
        if(mounth == 0) {
            //1月
            year--;
            mounth = 7;
        } else if (mounth >= 7){
            //>=8月
            mounth = 7;
        } else {
            //2~7月
            mounth = 1;
        }
        calendar.set(year, mounth,1,0,0,0);
        return calendar.getTime();
    }
}
