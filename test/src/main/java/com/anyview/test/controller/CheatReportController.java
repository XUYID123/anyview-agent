package com.anyview.test.controller;

import com.anyview.dto.ResultDto;
import com.anyview.test.dto.TestDto;
import com.anyview.test.entity.CheatReport;
import com.anyview.test.entity.CheatReportFile;
import com.anyview.test.mapper.CheatReportMapper;
import com.anyview.test.service.CheatReportFileService;
import com.anyview.test.service.CheatReportService;
import com.anyview.test.service.FileService;
import com.anyview.test.service.TestService;
import com.anyview.test.util.TestApplicationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.OutputStream;

@RestController
@RequestMapping("/test/cheatReport")
public class CheatReportController {

    @Autowired
    private CheatReportMapper cheatReportMapper;

    @Autowired
    private CheatReportService cheatReportService;

    @Autowired
    private CheatReportFileService cheatReportFileService;

    @Autowired
    private TestService testService;

    @Autowired
    private FileService fileService;

    @PostMapping("")
    public ResultDto<?> addCheatReport(@RequestBody CheatReport cheatReport) {
        cheatReport.setId(null);
        Long userId = TestApplicationHelper.getCurrentUserInfo().getId();
        cheatReport.setSid(userId.intValue());
        cheatReport.setCreatedTime(System.currentTimeMillis());
        cheatReportMapper.insert(cheatReport);
        return ResultDto.buildSuccessResult();
    }

    @GetMapping("")
    public ResultDto<?> getCheatReport(@RequestParam(value = "test_id", required = true) Long testId,
                                       @RequestParam(value = "sid", required = false) Long sid) {
        Long roleId = TestApplicationHelper.getCurrentUserInfo().getRoleId();
        if (roleId != 0) {
            return ResultDto.buildSimpleErrorMessage("只有老师可以查看作弊报告");
        }
        TestDto test = testService.getTestById(testId);
        if (!test.getCreatePersonId().equals(TestApplicationHelper.getCurrentUserInfo().getId())) {
            return ResultDto.buildSimpleErrorMessage("只有考试创建者可以查看作弊报告");
        }

        return ResultDto.buildSuccessData(cheatReportService.getReportByTest(testId, sid));

    }

    @GetMapping("/{id}/file")
    public ResultDto<?> getCheatReportById(@PathVariable("id") int id) {
        return ResultDto.buildSuccessData(cheatReportFileService.lambdaQuery().eq(CheatReportFile::getReportId, id).list());
    }

    @PostMapping("/{id}/upload")
    public ResultDto<?> uploadReportFile(@PathVariable("id") int reportId, @RequestParam("file") MultipartFile file) {
        cheatReportFileService.uploadReportFile(file, reportId);
        return ResultDto.buildSuccessResult();
    }

    @GetMapping("/file/{filekey}")
    public void downloadFile(@PathVariable("filekey") String filekey, HttpServletResponse response) {
        try (OutputStream outputStream = response.getOutputStream()) {
            fileService.readFile(filekey, outputStream);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @GetMapping("/myReport")
    public ResultDto<?> getMyReport(@RequestParam(value = "test_id", required = true) Long testId) {
        Long userId = TestApplicationHelper.getCurrentUserInfo().getId();
        return ResultDto.buildSuccessData(cheatReportService.getReportByTest(testId, userId));
    }

}


