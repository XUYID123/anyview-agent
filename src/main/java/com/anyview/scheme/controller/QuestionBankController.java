package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.utils.JwtUtil;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * @author dada
 * @date 2020/11/7 14:51
 */
@RestController
@RequestMapping("/bank")
public class QuestionBankController {

	@Autowired
	private QuestionService questionService;

	@Autowired
	private QuestionBankService questionBankService;

	/**
	 * 不必须的字段放在参数列表中用于体现其作用，但是通过pageParams来进行对信息的整合获取
	 */
	@GetMapping(CommonOperation.LIST)
	public ResultDto<PageInfo<QuestionBank>> listQuestionBank(
			@RequestHeader("token") String token,
			Integer pageSize,
			Integer pageNumber,
			String sortPropertyName,
			String sortRule,
			String name,
			String courseName,
			@RequestParam Map<String,String> pageParams
	) {
		UserInfo userInfo = JwtUtil.getCurrentUser(token);
		Map<String,Object> params = new HashMap<>(10);

		//添加用户信息
		params.put("user",userInfo);
		//添加 排序信息 和 搜索框
		params.putAll(pageParams);

		return ResultDto.buildSuccessData(questionBankService.findByPage(pageNumber,pageSize,params));
	}


	@DeleteMapping(CommonOperation.OPERATE)
	public ResultDto deleteQuestionBanks(@RequestParam("ids")List<Long> ids) {
		Long deleteNum = questionBankService.deleteAll(ids);
		return ResultDto.buildSuccessData("删除成功,"+"共删除了"+ids.size()+"个题库，" + deleteNum + "条题目");
	}

	@PostMapping(CommonOperation.OPERATE)
	public ResultDto insertQuestionBank(@RequestHeader("token") String token,
										@RequestParam("zip") MultipartFile zip,
										@RequestParam("name") String name,
										@RequestParam("courseId") Long courseId,
										@RequestParam("publicLevel") Integer publicLevel,
										@RequestParam("schoolId") Long schoolId,
										QuestionBank questionBank,
										Long[] schoolIds) {

		List<Long> schoolIdList = new LinkedList<>();
		if (schoolIds != null) {
			schoolIdList = Arrays.asList(schoolIds);
		}
		String message = questionBankService.insertQuestionBank(zip, questionBank, JwtUtil.getCurrentUser(token), schoolIdList);
		return ResultDto.buildSuccessData(message);
	}

	@PutMapping(CommonOperation.OPERATE)
	public ResultDto updateQuestionBank(MultipartFile zip,
										@RequestParam("id") Long id,
										@RequestParam("name") String name,
										@RequestParam("courseId") Long courseId,
										@RequestParam("publicLevel") Integer publicLevel,
										@RequestHeader("token") String token,
										@RequestParam("schoolId") Long schoolId,
										QuestionBank questionBank,
										Long[] schoolIds) {

		List<Long> schoolIdList = new LinkedList<>();
		if (schoolIds != null) {
			schoolIdList = Arrays.asList(schoolIds);
		}
		String message = questionBankService.updateQuestionBank(zip, questionBank, JwtUtil.getCurrentUser(token), schoolIdList);
		return ResultDto.buildSuccessData(message);
	}

	@GetMapping("/get/{id}")
	public ResultDto<QuestionBank> getBankByBankId(@PathVariable("id") Long bankId) {
		QuestionBank questionBank = questionBankService.find(bankId);
		String schoolIdsString = questionBank.getSchoolIdsString();
		List<String> stringList = new LinkedList<>();
		if (schoolIdsString != null) {
			stringList = Arrays.asList(schoolIdsString.split(","));
		}

		questionBank.setSchoolIds(stringList);
		return ResultDto.buildSuccessData(questionBank);
	}

	@GetMapping("/check")
	public ResultDto ifQuestionBankContain(@RequestParam("name") String name,Long id) {
		return ResultDto.buildSuccessData(questionBankService.ifQuestionBankNameContain(name,id));
	}
}
