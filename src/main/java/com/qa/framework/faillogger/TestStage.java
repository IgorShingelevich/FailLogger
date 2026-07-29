package com.qa.framework.faillogger;

/**
 * На какой фазе JUnit5 lifecycle зафиксирован сбой.
 * Заполняется в FailLoggerExtension через соответствующие callback/handler.
 */
public enum TestStage {
    BEFORE_ALL,
    BEFORE_EACH,
    TEST_BODY,
    AFTER_EACH,
    AFTER_ALL,
    UNKNOWN
}
