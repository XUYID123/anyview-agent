package com.anyview.scheme.util;

import com.anyview.dto.FileDto;
import org.dom4j.DocumentException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.test.context.junit4.SpringRunner;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

/**
 * @author fzw
 * fileXmlUtil相关测试
 * @date 2022-09-30 11:12
 */

@RunWith(SpringRunner.class)
public class FileXmlUtilTest {

    @Test
    public void testEnCodeAndDeCode() throws DocumentException {
        List<FileDto> fileDtos = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            FileDto fileDto1 = new FileDto();
            fileDto1.setFileValue("文件：" + i);
            fileDto1.setFilename("测试文件[" + i + "].cpp");
            fileDtos.add(fileDto1);
        }
        for (int i = 0; i < 3; i++) {
            FileDto fileDto2 = new FileDto();
            fileDto2.setFileValue("文件：" + i);
            fileDto2.setFilename("测试文件[" + i + "].h");
            fileDtos.add(fileDto2);
        }
        //添加文件名称有误的文件
        FileDto fileDto1 = new FileDto();
        fileDto1.setFilename("无后缀名文件");
        FileDto fileDto2 = new FileDto();
        fileDto2.setFilename(null);
        FileDto fileDto3 = new FileDto();
        fileDto3.setFilename("");
        fileDtos.add(fileDto1);
        fileDtos.add(fileDto2);
        fileDtos.add(fileDto3);
        //生成xml
        String fileXml = FileXmlUtil.makeXml(fileDtos);
        //解析
        List<FileDto> fileDtos2 = FileXmlUtil.getFiles(fileXml);
        assertEquals(6, fileDtos2.size());
        for (int i = 0; i < 6; i++) {
            assertEquals(fileDtos.get(i).getFilename(), fileDtos2.get(i).getFilename());
            assertEquals(fileDtos.get(i).getFileValue(), fileDtos2.get(i).getFileValue());
        }
    }

}
