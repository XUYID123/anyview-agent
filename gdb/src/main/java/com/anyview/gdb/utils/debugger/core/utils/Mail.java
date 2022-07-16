package com.anyview.gdb.utils.debugger.core.utils;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Date;

public class Mail {

    public void sendSimpleMail(String eid,String questionName,String code,String username) {
        // 构建一个邮件对象
        SimpleMailMessage message = new SimpleMailMessage();
        // 设置邮件主题
        message.setSubject("学生代码产生异常通知");
        // 设置邮件发送者，这个跟application.yml中设置的要一致
        message.setFrom("ad_progview@foxmail.com");
        // 设置邮件接收者，可以有多个接收者，中间用逗号隔开，以下类似
        message.setTo("17876892429@163.com","sqsavage@163.com","804732618@qq.com");
        // 设置邮件发送日期
        message.setSentDate(new Date());
        // 设置邮件的正文
        message.setText("学生eid为: "+eid+"\n"+"学生账号为: "+username+"\n"+"题目名字为: "+questionName+"\n"+"学生代码为: "+code);
        // 发送邮件
        JavaMailSenderImpl sender=constructSender();
        sender.send(message);
    }

    public JavaMailSenderImpl constructSender(){
        JavaMailSenderImpl MailSender=new JavaMailSenderImpl();
        MailSender.setUsername("ad_progview@foxmail.com");
        MailSender.setPort(587);
        MailSender.setHost("smtp.qq.com");
        MailSender.setPassword("yksonngelgcmbhha");
        MailSender.setDefaultEncoding("UTF-8");
        return  MailSender;
    }

}


