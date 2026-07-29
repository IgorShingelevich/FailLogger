package com.qa.framework.faillogger;

import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Ставится над тестовым классом.
 * По умолчанию (без параметров) — собирает логи pod1/pod2/pod3 с момента
 * инициализации класса (BeforeAll) до AfterAll включительно, если на любой
 * фазе теста было зафиксировано падение.
 *
 * Пример:
 *   {@code @FailLogger}
 *   {@code @ExtendWith(SpringExtension.class)} // если нужен ещё и Spring-контекст
 *   class SomeGrpcKafkaFlowTest { ... }
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@ExtendWith(FailLoggerExtension.class)
public @interface FailLogger {

    /**
     * Имена подов, лог которых собираем. По умолчанию — три пода проекта.
     * ДОПУЩЕНИЕ: если у вас имена подов не статичные (динамический suffix
     * в OpenShift), лучше резолвить их через label selector в самом
     * OpenShiftLogService, а не хардкодить здесь — тогда этот параметр
     * можно не задавать / использовать как selector-выражение.
     */
    String[] podNames() default {"pod1", "pod2", "pod3"};

    /**
     * Namespace в OpenShift, где искать поды.
     */
    String namespace() default "";
}
