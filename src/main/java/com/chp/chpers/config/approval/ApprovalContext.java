package com.chp.chpers.config.approval;

public class ApprovalContext {
    private static final ThreadLocal<Boolean> isExecutingApproval = ThreadLocal.withInitial(() -> false);

    public static void start() { isExecutingApproval.set(true); }
    public static void end() { isExecutingApproval.remove(); }
    public static boolean isExecuting() { return isExecutingApproval.get(); }
}