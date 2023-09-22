package com.anyview.constants;

/**
 * @author Makonike
 * @date 2022-10-05 21:13
 **/
public enum MessageTypeEnum {


    // 用户向消息，纯业务侧消息类型
    FOR_USER {
        @Override
        public Integer code() {
            return 1;
        }
    },

    // 服务向消息，前端的服务端信息展示类型
    FOR_SERVER {
        @Override
        public Integer code() {
            return 2;
        }
    };

    public abstract Integer code();

}
