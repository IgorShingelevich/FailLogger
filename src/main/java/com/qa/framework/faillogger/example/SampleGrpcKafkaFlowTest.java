package com.qa.framework.faillogger.example;

import com.qa.framework.faillogger.FailLogger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Пример: ставим @FailLogger рядом с остальными class-level extension'ами
 * (precondition/trigger extensions твоего фреймворка). Порядок @ExtendWith
 * не важен для сбора логов — падение поймается на любой стадии независимо
 * от того, где оно случится: в другом extension'е, в @BeforeEach или в теле теста.
 */
@FailLogger(namespace = "qa-env", podNames = {"pod1", "pod2", "pod3"})
@ExtendWith(SpringExtension.class)
// @ExtendWith(PreconditionTriggerExtension.class) // ваши существующие extensions — как есть
class SampleGrpcKafkaFlowTest {

    @Autowired
    private Object kafkaTestClient; // подставь свой реальный клиент

    @BeforeEach
    void setUp() {
        // если тут бросить исключение — FailLoggerExtension зафиксирует
        // стадию BEFORE_EACH и всё равно соберёт логи в afterAll()
    }

    @Test
    void shouldProcessGrpcRequestAndPublishToKafka() {
        // тело теста
    }
}
