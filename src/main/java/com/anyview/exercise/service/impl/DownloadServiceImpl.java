package com.anyview.exercise.service.impl;

import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.entity.Student;
import com.anyview.exercise.service.*;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipOutputStream;

/**
 * @Author hwy
 * @Date 2021/4/4
 */

@Service
public class DownloadServiceImpl implements DownloadService,Runnable {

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

    private Long[] classIds;
    private Long courseId;
    private List<Long> pidList;
    private Long vId;
    private String path;
    private HttpServletResponse response;

    @Override
    public void downloadAnswer(Long[] classIds,
                                  Long courseId,
                                  List<Long> pidList,
                                  Long vId,
                                  String path,
                                  HttpServletResponse response) {
        this.classIds = classIds;
        this.courseId = courseId;
        this.pidList = pidList;
        this.vId = vId;
        this.path = path;
        this.response = response;
        run();
    }

    @Override
    public void run() {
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
                    }
                }
            }
        }
        try {
            //设置响应头
            response.setHeader("content-disposition", "attachment;filename="+"download.zip");
            response.setContentType("application/zip");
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
}
