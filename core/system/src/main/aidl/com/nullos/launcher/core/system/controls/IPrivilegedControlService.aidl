package com.nullos.launcher.core.system.controls;

interface IPrivilegedControlService {
    void destroy() = 16777114;
    boolean runControlAction(String action, boolean enable) = 1;
}
