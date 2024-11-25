package com.anyview.test.service.impl;

import com.anyview.test.entity.CheatReportFile;
import com.anyview.test.mapper.CheatReportFIleMapper;
import com.anyview.test.service.CheatReportFileService;
import com.anyview.test.service.FileService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author suyiiyii
 */
@Service
public class CheatReportFileImpl extends ServiceImpl<CheatReportFIleMapper, CheatReportFile> implements CheatReportFileService {
    @Autowired
    private FileService fileService;

    @Override
    public void uploadReportFile(MultipartFile file, int reportId) {
        String filekey = fileService.saveFile(file);
        CheatReportFile cheatReportFile = new CheatReportFile();
        cheatReportFile.setFilekey(filekey);
        cheatReportFile.setReportId(reportId);
        cheatReportFile.setType("default");
        save(cheatReportFile);
    }
}
