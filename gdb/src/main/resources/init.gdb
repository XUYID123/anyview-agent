set print elements 0
set print null-stop on
set print repeats 0
set print union on
set width 0

define anaType
	# 类型
	whatis $arg0 
	printf "@\n"
	# 内存大小
	p sizeof($arg0)
	printf "@\n"
	# 结构体的定义
	ptype $arg0
	printf "@\n"
	
		
	
end 

define getLocal
	info args
	info locals
end

define getType
	
	whatis $arg0
	whatis $arg1
end

