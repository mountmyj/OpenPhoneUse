package com.phoneuse.auth;

/**
 * Runs in the process Shizuku starts as shell (UID 2000): [exec] runs one command with `sh -c` and returns
 * "exitCode\noutput". The destroy transaction id is reserved by Shizuku.
 */
interface IUserService {
    void destroy() = 16777114;

    String exec(String command) = 1;
}
