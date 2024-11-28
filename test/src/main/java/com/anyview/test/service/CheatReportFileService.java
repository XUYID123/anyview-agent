package com.anyview.test.service;

import com.anyview.test.entity.CheatReportFile;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author suyiiyii
 */
public interface CheatReportFileService extends IService<CheatReportFile> {

    void uploadReportFile(MultipartFile file, int reportId);

}
