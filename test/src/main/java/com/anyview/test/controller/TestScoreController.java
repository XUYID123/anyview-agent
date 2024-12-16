package com.anyview.test.controller;

import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.test.entity.TestScore;
import com.anyview.test.service.TestScoreService;
import com.anyview.test.util.TestApplicationHelper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

/**
 * @author suyiiyii
 */
@RestController
@RequestMapping("/test")
public class TestScoreController {

    @Autowired
    private TestScoreService testScoreService;

    @PutMapping("/score")
    public ResultDto<?> updateScore(@RequestParam("testId") Long testId,
                                    @RequestParam("sid") Long sid,
                                    @RequestParam("cid") Long cid,
                                    @RequestParam("eid") Long eid,
                                    @RequestParam("pid") Long pid,
                                    @RequestParam("passed") Integer passed) {
        TestScore testScore = new TestScore();
        testScore.setSId(sid);
        testScore.setCId(cid);
        testScore.setEId(eid);
        testScore.setPId(pid);
        testScore.setPassed(passed);
        testScore.setTestId(testId);
        testScore.setUpdateTime(new Date());

        TestScore score1 = testScoreService.lambdaQuery()
                .eq(TestScore::getTestId, testId)
                .eq(TestScore::getSId, sid)
                .eq(TestScore::getCId, cid)
                .eq(TestScore::getEId, eid)
                .eq(TestScore::getPId, pid).one();
        if (score1 != null) {
            if (score1.getPassed() == 1) {
                return ResultDto.buildImportantErrorMessage("已经通过，无法修改");
            }
            testScore.setId(score1.getId());
            testScoreService.updateById(testScore);
        } else {
            testScoreService.save(testScore);
        }
        return ResultDto.buildSuccessResult();
    }

    @GetMapping("/score")
    public ResultDto<?> getScore(@RequestParam("testId") Integer testId,
                                 @RequestParam("sid") Integer sid,
                                 @RequestParam("cid") Integer cid,
                                 @RequestParam("eid") Integer eid,
                                 @RequestParam("pid") Integer pid) {
        LambdaQueryChainWrapper<TestScore> wrapper = testScoreService.lambdaQuery()
                .eq(TestScore::getTestId, testId)
                .eq(TestScore::getSId, sid)
                .eq(TestScore::getCId, cid)
                .eq(TestScore::getEId, eid)
                .eq(TestScore::getPId, pid);
        TestScore testScore = wrapper.one();
        return ResultDto.buildSuccessData(testScore);
    }

    @GetMapping("/{id}/status")
    public ResultDto<?> getStatus(@PathVariable("id") Long testId) {
        Long userId = TestApplicationHelper.getCurrentUserInfo().getId();
        return ResultDto.buildSuccessData(testScoreService.getStudentTestStatus(userId, testId));
    }

    @GetMapping("/nowScore")
    public ResultDto<?> getNowScore(@RequestParam("testId") Long testId,@RequestParam("classId") Long classId){
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        Long studentId = userInfo.getId();
        return ResultDto.buildSuccessData(testScoreService.studentScore(studentId,classId,testId));
    }


    @PostMapping("/{id}/reportFinish")
    public ResultDto<?> reportFinish(@PathVariable("id") Long testId, Long takeTime) {
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        testScoreService.reportFinish(testId, userInfo.getId(), takeTime);
        return ResultDto.buildSuccessMessage("交卷成功");
    }

}
