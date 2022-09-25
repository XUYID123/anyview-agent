package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.constants.QuestionRedisConstants;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.service.AnalyseResultService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.analyse.AnalyseResult;
import com.anyview.scheme.service.analyse.AnalyseTask;
import com.anyview.scheme.service.analyse.AnalyseTaskPool;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.annotation.Resource;
import java.util.*;

/**
 * @author dada fzw
 * @date 2020/11/7 14:51
 */
@RestController
@RequestMapping("/bank")
public class QuestionBankController {


	@Resource
	private QuestionBankService questionBankService;
	@Resource
	private AnalyseResultService analyseResultService;

	/**
	 * 获取题库
     * @param name 搜索框中题库名称
     * @param systemCourseName 搜索框中课程名称
     * @param kind 题库类型 1编程题，2练习题
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<PageInfo<QuestionBank>> listQuestionBank(
			Integer pageSize,
			Integer pageNumber,
			String sortPropertyName,
			String sortRule,
			String name,
			String systemCourseName,
            Integer kind
	) {
		Map<String,Object> params = new HashMap<>(10);
		//添加 排序信息 和 搜索框
		params.put("sortPropertyName", sortPropertyName);
		params.put("sortRule", sortRule);
		params.put("name", name);
        params.put("systemCourseName", systemCourseName);
        params.put("kind", kind);
		return ResultDto.buildSuccessData(questionBankService.findByPage(pageNumber,pageSize,params));
	}


    /**
     * 删除题库
     */
	@DeleteMapping(CommonOperation.OPERATE)
	public ResultDto deleteQuestionBanks(@RequestParam("ids")List<Long> ids) {
		Long deleteNum = questionBankService.deleteAll(ids);
		if (Objects.nonNull(ids) && ids.size() != 0) {
		    for (Long id : ids) {
		        questionBankService.deleteCache(id);
            }
        }
		return ResultDto.buildSuccessData("删除成功,"+"共删除了"+ids.size()+"个题库，" + deleteNum + "条题目");
	}

    /**
     * 添加题库，编程题库需要添加文件，练习题库不需要
     * @param zip 要添加的题库文件
     * @param questionBank questionBank中需要传递以下参数
     * @param schoolIds 如果公开等级为学校的话，对这些id所对应的学校公开
     */
	@PostMapping(CommonOperation.OPERATE)
	public ResultDto insertQuestionBank(
										MultipartFile zip,
										QuestionBank questionBank,
										Long[] schoolIds) {

		List<Long> schoolIdList = new LinkedList<>();
		if (schoolIds != null) {
			schoolIdList = Arrays.asList(schoolIds);
		}
		UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
		if(zip == null) {
			return ResultDto.buildSuccessMessage(questionBankService.insertQuestionBank(null, questionBank, userInfo, schoolIdList));
		}
		AnalyseTaskPool.submit(zip, userInfo,
				schoolIdList, questionBank, AnalyseTask.AnalyseType.INSERT_BANK);

		return ResultDto.buildSuccessData("新增解析题库任务提交完毕");
	}

    /**
     * @param zip 传入的压缩文件
     * @param questionBank 传入的题库，可传递的参数如下
     * @param schoolIds 开放的学校id
     */
	@PutMapping(CommonOperation.OPERATE)
	public ResultDto updateQuestionBank(MultipartFile zip,
										QuestionBank questionBank,
										Long[] schoolIds) {
		List<Long> schoolIdList = new LinkedList<>();
		if (schoolIds != null) {
			schoolIdList = Arrays.asList(schoolIds);
		}
		UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
		if(zip == null) {
			return ResultDto.buildSuccessMessage(questionBankService.updateQuestionBank(null, questionBank, userInfo, schoolIdList));
		}
		//删除缓存
        if (Objects.nonNull(questionBank.getId())) {
            questionBankService.deleteCache(questionBank.getId());
        }
		AnalyseTaskPool.submit(zip, SchemeApplicationHelper.getCurrentUserInfo(),
				schoolIdList, questionBank, AnalyseTask.AnalyseType.UPDATE_BANK);

		return ResultDto.buildSuccessData("更新题库任务提交完毕");
	}

	@GetMapping("/get/{id}")
	public ResultDto<QuestionBank> getBankByBankId(@PathVariable("id") Long bankId) {
		QuestionBank questionBank = questionBankService.findDetailQuestionBank(bankId);
		return ResultDto.buildSuccessData(questionBank);
	}

	@GetMapping("/check")
	public ResultDto ifQuestionBankContain(@RequestParam("name") String name,Long id) {
		return ResultDto.buildSuccessData(questionBankService.ifQuestionBankNameContain(name,id));
	}


	@GetMapping("/results")
	public ResultDto<List<AnalyseResult>> getAnalyseResults() {
		return ResultDto.buildSuccessData(analyseResultService.selectResults(SchemeApplicationHelper.getCurrentUserInfo().getId()));
	}

}
