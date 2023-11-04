package com.anyview.gdb.utils.debugger.core.dto.websocket;

import com.alibaba.fastjson.annotation.JSONType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @Author kyr
 * @create 2023/5/12
 */
@JSONType(orders = {"type","content"})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class XDBSocketMsg implements Serializable {

    private String type;

    private String content;

    private String token;
}
