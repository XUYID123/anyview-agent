package com.anyview.gdb.utils.debugger.PDB.utils;



import java.io.*;

public class FileUtil {

    static String HiddenBeginMark="####AV_DisplayArea_BEGIN:202109161349--------------------------------------------------";
    static String HiddenEndMark="####AV_DisplayArea_END-------------------------------------------------------------------";
    public static void InsertContentByIndex(String filename,String stuCode) {
        File file = new File(filename);
        FileInputStream is = null;
        FileOutputStream os;
        Reader reader = null;
        BufferedReader bufferedReader = null;
        BufferedWriter bufferedWriter=null;
        RandomAccessFile raf= null;
        try {
            is = new FileInputStream(file);

            reader = new InputStreamReader(is,"UTF-8");
            bufferedReader = new BufferedReader(reader);

            StringBuilder a=new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                if(line.equals(HiddenBeginMark))
                    break;
                a.append(line+"\n");
            }
            a.append(HiddenBeginMark+"\n");
            a.append(stuCode+"\n");
            a.append(HiddenEndMark+"\n");
            os=new FileOutputStream(file);
            bufferedWriter=new BufferedWriter(new OutputStreamWriter(os,"UTF-8"));
//            raf = new RandomAccessFile(new File(filename), "rw");
//            int reek=a.indexOf(HiddenBeginMark)+HiddenBeginMark.length()+1;
//            raf.seek(reek);
//            raf.write(stuCode.getBytes());
            bufferedWriter.write(a.toString());
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                if (null != bufferedReader)
                    bufferedReader.close();
                if (null != reader)
                    reader.close();
                if (null != is)
                    is.close();
                if(null!=bufferedWriter)
                    bufferedWriter.close();


            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static String findStuFunLine(String path,String func)  {
        File file=new File(path);
        FileInputStream is= null;
        BufferedReader bufferedReader=null;
        InputStreamReader reader=null;
        int lineNumber=0;
        try {
            is = new FileInputStream(file);
            reader=new InputStreamReader(is,"UTF-8");
            bufferedReader=new BufferedReader(reader);
            String line;
            boolean atStuFun=false;
            while ((line = bufferedReader.readLine()) != null) {
                lineNumber++;
                if(atStuFun&&!line.trim().equals(""))
                    break;
                if(line.contains(func.substring(4))&&!atStuFun)
                    atStuFun=true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        finally {
            try {
                if (null != bufferedReader)
                    bufferedReader.close();
                if (null != reader)
                    reader.close();
                if (null != is)
                    is.close();
            }
            catch (IOException e){
                e.printStackTrace();
            }
        }

        return String.valueOf(lineNumber);
    }

    public static Integer findHiddenLine(String path)  {
        File file=new File(path);
        FileInputStream is= null;
        BufferedReader bufferedReader=null;
        InputStreamReader reader=null;
        int lineNumber=0;
        try {
            is = new FileInputStream(file);
            reader=new InputStreamReader(is,"UTF-8");
            bufferedReader=new BufferedReader(reader);
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                lineNumber++;
                if(line.equals(HiddenBeginMark))
                    break;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        finally {
            try {
                if (null != bufferedReader)
                    bufferedReader.close();
                if (null != reader)
                    reader.close();
                if (null != is)
                    is.close();
            }
            catch (IOException e){
                e.printStackTrace();
            }
        }

        return lineNumber;
    }


    public static void main(String[] args) throws IOException {

        InsertContentByIndex("D:\\研究生文件\\PDB\\291597a100aadd814d197af4f4bab3a7\\DC02PE989\\"+"Stu.py","AAAA");

    }

}
