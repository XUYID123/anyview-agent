package com.anyview.scheme;

import com.anyview.dto.UserInfo;
import com.anyview.utils.JwtUtil;

/**
 * @author dada
 * @date 2020/11/25-0:44
 */
public class GetUserInfo {
    public static UserInfo getAdminUser() {
        return JwtUtil.getCurrentUser("eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiItMSIsInVzZXIiOnsicm9sZUlkIjotMSwiaWQiOjEsIm5hbWUiOiLotoXnuqfnrqHnkIblkZgiLCJzY2hvb2xJZCI6MCwidGVhY2hlciI6ZmFsc2UsInN0dWRlbnQiOmZhbHNlLCJzdXBlck1hbmFnZXIiOnRydWUsInNjaG9vbE1hbmFnZXIiOmZhbHNlfSwiaWF0IjoxNjA1NzgyMjA2LCJleHAiOjE2MzY4ODYyMDZ9.p-PXHukGZ2h29B4mzAdY46p8YLVDhO9NWq0t6wl_WsI");
    }
    public static UserInfo getManagerUser() {
        return JwtUtil.getCurrentUser("eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwidXNlciI6eyJyb2xlSWQiOjEsImlkIjoxNDgsIm5hbWUiOiLlub_lt6XnrqHnkIblkZgxIiwic2Nob29sSWQiOjYzLCJzY2hvb2xNYW5hZ2VyIjp0cnVlLCJzdHVkZW50IjpmYWxzZSwic3VwZXJNYW5hZ2VyIjpmYWxzZSwidGVhY2hlciI6ZmFsc2V9LCJpYXQiOjE2MDU3ODI4MDAsImV4cCI6MTYzNjg4NjgwMH0.Qa5Fbu0zQqX8AP5p5H7w6DjJ88rVl4gc3CBCneazWCM");
    }
    public static UserInfo getTeacherUser() {
        return JwtUtil.getCurrentUser("eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIwIiwidXNlciI6eyJyb2xlSWQiOjAsImlkIjoxNCwibmFtZSI6IuiLj-W6hiIsInNjaG9vbElkIjo2Mywic2Nob29sTWFuYWdlciI6ZmFsc2UsInN1cGVyTWFuYWdlciI6ZmFsc2UsInRlYWNoZXIiOnRydWUsInN0dWRlbnQiOmZhbHNlfSwiaWF0IjoxNjA1NzgyNzM2LCJleHAiOjE2MzY4ODY3MzZ9.FHmfgIfY-O8n2ki814H7Dh8HD2fk-OLmut7j0Ubvxgo");
    }
}
