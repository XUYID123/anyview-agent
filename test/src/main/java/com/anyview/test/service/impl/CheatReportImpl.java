package com.anyview.test.service.impl;

import com.anyview.test.entity.CheatReport;
import com.anyview.test.mapper.CheatReportMapper;
import com.anyview.test.service.CheatReportService;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author suyiiyii
 */
@Service
public class CheatReportImpl extends ServiceImpl<CheatReportMapper, CheatReport> implements CheatReportService {
    @Override
    public List<CheatReport> getReportByTest(Long testId, Long sid) {
        LambdaQueryChainWrapper<CheatReport> wrapper = this.lambdaQuery().eq(CheatReport::getTestId, testId);
        if (sid != null) {
            wrapper.eq(CheatReport::getSid, sid);
        }
        return wrapper.list();
    }
}
