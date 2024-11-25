package com.anyview.test.service;

import com.anyview.test.entity.CheatReport;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * @author suyiiyii
 */
public interface CheatReportService extends IService<CheatReport> {
    List<CheatReport> getReportByTest(Long testId, Long sid);
}
