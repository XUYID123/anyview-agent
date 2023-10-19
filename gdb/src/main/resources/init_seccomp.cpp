#include <seccomp.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>

void __attribute__((constructor)) init() {
    int syscalls_whitelist[] = { SCMP_SYS(read), SCMP_SYS(fstat),
                            SCMP_SYS(mmap), SCMP_SYS(mprotect),
                            SCMP_SYS(munmap), SCMP_SYS(uname),
                            SCMP_SYS(arch_prctl), SCMP_SYS(brk),
                            SCMP_SYS(access), SCMP_SYS(exit_group),
                            SCMP_SYS(close), SCMP_SYS(readlink),
                            SCMP_SYS(sysinfo), SCMP_SYS(write),
                            SCMP_SYS(writev), SCMP_SYS(lseek),
                            SCMP_SYS(clock_gettime) };

    int syscalls_whitelist_length = sizeof(syscalls_whitelist) / sizeof(int);
    scmp_filter_ctx ctx = NULL;
    // load seccomp rules
    ctx = seccomp_init(SCMP_ACT_KILL);
    if (!ctx)
    {
        printf("load sandbox error");
    }
    for (int i = 0; i < syscalls_whitelist_length; i++)
    {
        if (seccomp_rule_add(ctx, SCMP_ACT_ALLOW, syscalls_whitelist[i], 0) != 0)
        {
            printf("load sandbox error");
        }
    }

    if (seccomp_load(ctx) != 0)
    {
        printf("load sandbox error");
    }
    seccomp_release(ctx);
}
