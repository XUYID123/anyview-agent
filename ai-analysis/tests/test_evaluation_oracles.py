"""只执行本仓库固定原创Python夹具，验证标签；不执行外部数据集或审核用户上传源码。"""
import math
import sqlite3

import pytest

from app.evaluation.dataset import build_dataset


def function_for(case_id):
    """白名单仅来自构建函数，SQL样本也只在新建内存数据库中验证。"""
    cases,_=build_dataset()
    case=next(c for c in cases if c['id']==case_id)
    assert case['request']['language']=='python'
    source=case['request']['files'][0]['content'] if case['request'].get('files') else case['request']['code']
    namespace={}
    exec(compile(source,case_id,'exec'),namespace)
    names={4:'first_index',5:'factorial',6:'collect',7:'keep_positive',10:'find_user'}
    return namespace[names[case['question']]]


def memory_database():
    """SQL注入测试只使用隔离内存表和虚构用户，不访问项目数据库。"""
    connection=sqlite3.connect(':memory:')
    connection.execute('CREATE TABLE users(id INTEGER,name TEXT)')
    connection.executemany('INSERT INTO users VALUES(?,?)',[(1,'alice'),(2,"O'Reilly"),(3,'中文姓名')])
    return connection


@pytest.mark.parametrize('question',[4,5,6,7,10])
def test_python_correct_oracles(question):
    """验证正确答案的普通、边界与按契约拒绝输入行为。"""
    function=function_for(f'q{question:02d}-normal-correct')
    if question==4:
        assert function([2,2],2)==0 and function([],1)==-1 and function([1],2)==-1
        with pytest.raises(ValueError): function(None,1)
    elif question==5:
        assert function(0)==1 and function(3)==6 and function(500)==math.factorial(500)
        for value in [-1,True,'2']:
            with pytest.raises(ValueError): function(value)
    elif question==6:
        assert function('a')==['a'] and function('b')==['b']
        original=[]
        assert function('x',original) is original and original==['x']
        with pytest.raises(ValueError): function('x','bad')
    elif question==7:
        original=[-1,-2,0,3,3]
        assert function(original) is original and original==[3,3]
        empty=[]
        assert function(empty) is empty and empty==[]
    else:
        connection=memory_database()
        try:
            assert function(connection,"O'Reilly")==[(2,)]
            assert function(connection,'中文姓名')==[(3,)]
            assert function(connection,"x' OR 1=1 --")==[]
        finally:
            connection.close()


@pytest.mark.parametrize('question',[4,5,6,7,10])
@pytest.mark.parametrize('variant',[1,2,3])
def test_python_wrong_mutations_have_real_counterexamples(question,variant):
    """每个错误变体至少有一个确定反例，避免数据集仅凭注释声称存在错误。"""
    function=function_for(f'q{question:02d}-incorrect-{variant}')
    if question==4:
        if variant==1: assert function([2,2],2)==1
        elif variant==2:
            with pytest.raises(IndexError): function([],1)
        else: assert function([1],2)==0
    elif question==5:
        if variant==1: assert function(3)==2
        elif variant==2: assert function(-1)==1
        else:
            with pytest.raises(ValueError): function(0)
    elif question==6:
        if variant==1:
            first=function('a')
            second=function('b')
            assert first is second and second==['a','b']
        elif variant==2: assert function('x') is None
        else:
            original=['old']
            result=function('x',original)
            assert result==['x'] and original==['old'] and result is not original
    elif question==7:
        original=[-1,-2,0,3]
        result=function(original)
        if variant==1: assert result!=[3]
        elif variant==2: assert result is not original and original==[-1,-2,0,3]
        else: assert result==[0,3]
    else:
        connection=memory_database()
        try:
            assert len(function(connection,"x' OR 1=1 --"))==3
        finally:
            connection.close()


@pytest.mark.parametrize('question',[4,6,10])
def test_python_runtime_exception_labels(question):
    """运行异常标签对应真实触发路径；语法错误已在夹具结构测试中检查。"""
    function=function_for(f'q{question:02d}-exception-failure')
    if question==4:
        with pytest.raises(TypeError): function(None,1)
    elif question==6:
        with pytest.raises(AttributeError): function('x','bad')
    else:
        connection=memory_database()
        try:
            with pytest.raises(sqlite3.OperationalError): function(connection,'alice')
        finally:
            connection.close()
