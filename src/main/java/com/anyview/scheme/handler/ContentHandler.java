package com.anyview.scheme.handler;


import com.anyview.entity.cotent.ContentPart;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.SneakyThrows;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * mybatis的类型处理器
 * 由content和json之间转换
 * content是一种特殊的句子，可以存放字符串和图片等信息
 * @author fzw
 * @date 2021-11-08 15:40
 */
public class ContentHandler extends BaseTypeHandler<List<ContentPart>> {

    @SneakyThrows
    @Override
    public void setNonNullParameter(PreparedStatement preparedStatement, int i, List<ContentPart> contentParts, JdbcType jdbcType) throws SQLException {
        String json = new ObjectMapper().writeValueAsString(contentParts);
        preparedStatement.setString(i, json);
    }

    @SneakyThrows
    @Override
    public List<ContentPart> getNullableResult(ResultSet resultSet, String s) throws SQLException {
       String json = resultSet.getString(s);
        return new ObjectMapper().readValue(json, new TypeReference<List<ContentPart>>() {});

    }

    @SneakyThrows
    @Override
    public List<ContentPart> getNullableResult(ResultSet resultSet, int i) throws SQLException {
        String json = resultSet.getString(i);
        return  new ObjectMapper().readValue(json, new TypeReference<List<ContentPart>>(){});
    }

    @SneakyThrows
    @Override
    public List<ContentPart> getNullableResult(CallableStatement callableStatement, int i) throws SQLException {
        String json = callableStatement.getString(i);
        return new ObjectMapper().readValue(json, new TypeReference<List<ContentPart>>() {});
    }
}
