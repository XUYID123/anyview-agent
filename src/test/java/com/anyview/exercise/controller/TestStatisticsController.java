package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class TestStatisticsController {

    @Autowired
    private StatisticsController statisticsController;

    private static final ObjectMapper objectMapper = new ObjectMapper();



}
