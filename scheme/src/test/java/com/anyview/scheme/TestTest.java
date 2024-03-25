package com.anyview.scheme;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.QuestionDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.CatalogInfo;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.service.impl.CatalogServiceImpl;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.errors.*;
import org.apache.commons.io.IOUtils;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author nbzw
 * @date 2021-10-26 19:31
 */


@Transactional
@SpringBootTest
@RunWith(SpringJUnit4ClassRunner.class)
public class TestTest {

    @Resource
    private SchemeDao schemeDao;

    @Resource
    private CatalogServiceImpl catalogServiceImpl;



    @Test
    public void test() throws ServerException, InsufficientDataException, ErrorResponseException, IOException, NoSuchAlgorithmException, InvalidKeyException, InvalidResponseException, XmlParserException, InternalException {

       String url= "http://anyview.gdut.edu.cn:7002";
       String accessKey=  "minio_root";
       String secretKey=  "minio_123456*.*";
       String bucketName= "practicefile";
       MinioClient minioClient = MinioClient.builder().endpoint(url).credentials(accessKey,secretKey).build();
       String objectName = "2022-03/008e17f42432488db0f4de4f243e9d1b.jpg";
       InputStream inputStream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucketName)
                        .object(objectName)
                        .build());

    }

    @Resource
    private QuestionDao questionDao;


    @Resource
    private QuestionService questionService;

    @Test
    public void test1(){
        System.out.println(questionService.getQuestionName(332,2));

    }


}
