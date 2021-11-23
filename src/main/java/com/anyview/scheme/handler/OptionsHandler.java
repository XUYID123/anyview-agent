package com.anyview.scheme.handler;


import com.anyview.entity.cotent.Option;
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
 * 选项与json之间的转换的处理器
 * 该option目前用于练习题中
 * @author fzw
 * @date 2021-11-08 18:42
 */
public class OptionsHandler extends BaseTypeHandler<List<Option>> {


    @SneakyThrows
    @Override
    public void setNonNullParameter(PreparedStatement preparedStatement, int i, List<Option> options, JdbcType jdbcType) throws SQLException {
        String json = new ObjectMapper().writeValueAsString(options);
        preparedStatement.setString(i, json);
    }

    @SneakyThrows
    @Override
    public List<Option> getNullableResult(ResultSet resultSet, String s) throws SQLException {
        String json = resultSet.getString(s);
        return new ObjectMapper().readValue(json, new TypeReference<List<Option>>() {});
    }

    @SneakyThrows
    @Override
    public List<Option> getNullableResult(ResultSet resultSet, int i) throws SQLException {
        String json = resultSet.getString(i);
        return new ObjectMapper().readValue(json, new TypeReference<List<Option>>() {});
    }

    @SneakyThrows
    @Override
    public List<Option> getNullableResult(CallableStatement callableStatement, int i) throws SQLException {
        String json = callableStatement.getString(i);
        return new ObjectMapper().readValue(json, new TypeReference<List<Option>>() {});
    }
}
