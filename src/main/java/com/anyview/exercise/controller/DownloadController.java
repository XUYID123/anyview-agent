package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.exercise.service.*;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipOutputStream;

/**
 * @Author hwy
 * @Date 2021/4/4
 */

@RestController
@RequestMapping("/downloadAnswer")
public class DownloadController {

    @Autowired
    private SchemeContentTableService schemeContentTableService;
    @Autowired
    private ExerciseService exerciseService;
    @Autowired
    private ClassService classService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private SchemeService schemeService;
    @Autowired
    private QuestionService questionService;
    @Autowired
    private StudentService studentService;
    @Autowired
    private ClassAndStudentService classAndStudentService;

    /** 耗时任务的进度 key是随机值以支持并发 */
    public static final Map<String, Object> process = new HashMap<>();

    /**
     * 下载学生作业答案
     * @param classIds 班级id
     * @param courseId 课程id
     * @param vId 作业表id
     * @param seed 查询本方法进度时可用的map的key
     * @param request
     * @param response
     * @return
     */
    @GetMapping("/download")
    public void download(@RequestParam("classIds") Long[] classIds,
                         @RequestParam("courseId") Long courseId,
                         @RequestParam("vId") Long vId,
                         @RequestParam("seed") String seed,
                         HttpServletRequest request,
                         HttpServletResponse response){

        //获取作业表所有题目的id
        List<Long> pidList = new ArrayList<>();
        List<SchemeContentTable> sctList = schemeContentTableService.getContentByvId(vId);
        for (SchemeContentTable sct : sctList) {
            pidList.add(sct.getPid());
        }

        //创建临时文件夹存放下载答案
        String path=request.getServletContext().getRealPath("/")+"DownLoad";
        File tmpfile = new File(path);
        tmpfile.mkdir();

        process.put(seed, 0);
        //统计下载总量
        int count = 0;
        double total = 0.0;
        for (int a=0; a<classIds.length; a++){
            for (int b=0; b<pidList.size(); b++){
                List<Exercise> exList = exerciseService.getExListByPC(classIds[a], pidList.get(b));
                total += exList.size();
            }
        }

        String courseName = courseService.find(courseId).getName();
        String vName = schemeService.find(vId).getName();
        //遍历班级
        for (int i=0; i<classIds.length; i++){
            String className = classService.find(classIds[i]).getName();
            Map<Long, String> sNo = new HashMap<>();
            Map<Long, String> sName = new HashMap<>();
            List<ClassAndStudent> csList = classAndStudentService.getsIdsBycId(classIds[i]);
            for (ClassAndStudent cs : csList) {
                Long sid = cs.getSid();
                Student stu = studentService.simpleFind(sid);
                sNo.put(sid, stu.getUsername());
                sName.put(sid, stu.getName());
            }

            //遍历一个班级做过的所有题目
            for (int j=0; j<pidList.size(); j++){
                List<Exercise> exList = exerciseService.getExListByPC(classIds[i], pidList.get(j));
                if (exList.isEmpty() != true){
                    Question question = questionService.getById(pidList.get(j));
                    String folderPath = path +"/"+ className +"/"+ courseName +"/"+ vName +"/"+ question.getName();
                    File folder = new File(folderPath);
                    folder.mkdirs();

                    //遍历一道题目的所有学生答案
                    for (int k=0; k<exList.size(); k++){
                        Long sid = exList.get(k).getSid();
                        File file = new File(folderPath +"/"+ sNo.get(sid) +"_"+ sName.get(sid) +".c");
                        try{
                            FileOutputStream fos = new FileOutputStream(file);
                            OutputStreamWriter osw = new OutputStreamWriter(fos, "GBK");
                            BufferedWriter bw = new BufferedWriter(osw);
                            if (exList.get(k).getContent() != null){
                                //解析XML字符串
                                Document document = DocumentHelper.parseText(exList.get(k).getContent());
                                Element root = document.getRootElement();
                                String content = root.getText();
                                bw.write(content);
                            }
                            bw.close();
                            osw.close();
                            fos.close();

                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                        process.put(seed, (int)((++count/total)*100));
                    }
                }
            }
        }
        try {
            //设置响应头
            response.setContentType("application/zip");
            response.addHeader("content-disposition", "attachment;filename="+"download.zip");
            response.addHeader("Access-Control-Expose-Headers", "Content-Disposition");
            ZipOutputStream out = new ZipOutputStream(response.getOutputStream());
            File inputFileName = new File(path);
            zip(out, inputFileName, "");
            out.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        //删除临时文件夹
        File deleteFile = new File(path);
        deleteAllFilesOfDir(deleteFile);

        //进度清零
        process.remove(seed);
    }

    //zip压缩文件
    private void zip(ZipOutputStream out, File f, String base) throws Exception {
        if (f.isDirectory()) {
            File[] fl = f.listFiles();
            out.putNextEntry(new org.apache.tools.zip.ZipEntry(base + "/"));
            base = base.length() == 0 ? "" : base + "/";
            for (int i = 0; i < fl.length; i++) {
                zip(out, fl[i], base + fl[i].getName());
            }
        }
        else {
            out.putNextEntry(new org.apache.tools.zip.ZipEntry(base));
            FileInputStream in = new FileInputStream(f);
            int b;
            while ( (b = in.read()) != -1) {
                out.write(b);
            }
            in.close();
        }
    }

    //递归删除文件夹
    private void deleteAllFilesOfDir(File path) {
        if (!path.exists()) {
            return;
        }
        if (path.isFile()) {
            path.delete();
            return;
        }
        File[] files = path.listFiles();
        for (int i = 0; i < files.length; i++) {
            deleteAllFilesOfDir(files[i]);
        }
        path.delete();
    }

    /**
     * 下载答案进度查询
     * @param seed 唯一键 想要查询进度的键
     * @return
     */
    @GetMapping("/countProcess")
    public ResultDto<?> countProcess(String seed){
        return ResultDto.buildSuccessData((Integer)(process.get(seed)));
    }
}
