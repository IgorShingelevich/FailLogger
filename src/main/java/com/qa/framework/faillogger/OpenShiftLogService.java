package com.qa.framework.faillogger;

import io.fabric8.kubernetes.api.model.Pod;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Абстракция над чтением и парсингом логов подов.
 * Вынесена отдельно, чтобы FailLoggerExtension не знал деталей
 * fabric8 OpenShiftClient и формата строки лога — только контракт.
 */
public interface OpenShiftLogService {

    /**
     * Сырой текст лога пода с момента since до текущего момента.
     */
    String getRawLog(Pod pod, LocalDateTime since);

    /**
     * Разбор сырого текста в список событий.
     * podName нужен отдельно, т.к. Pod может быть уже недоступен
     * к моменту парсинга (под мог перезапуститься).
     */
    List<PodLogDto> parseLog(String rawLog, String podName);
}
