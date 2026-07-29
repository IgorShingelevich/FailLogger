package com.qa.framework.faillogger;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.openshift.client.OpenShiftClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ДОПУЩЕНИЕ по формату строки лога:
 *   "2026-07-30T10:15:23.123 [LEVEL] message text..."
 * Если у вас другой формат (JSON-per-line, logfmt и т.п.) — меняется
 * только LINE_PATTERN и parseLog(), контракт интерфейса не трогаем.
 */
@Service
public class OpenShiftLogServiceImpl implements OpenShiftLogService {

    private static final Pattern LINE_PATTERN = Pattern.compile(
            "^(?<ts>\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)\\s+\\[(?<level>[A-Z]+)]\\s+(?<msg>.*)$"
    );
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final OpenShiftClient openShiftClient;

    @Autowired
    public OpenShiftLogServiceImpl(OpenShiftClient openShiftClient) {
        this.openShiftClient = openShiftClient;
    }

    @Override
    public String getRawLog(Pod pod, LocalDateTime since) {
        // sinceTime у fabric8 принимает ISO-8601 строку в UTC
        String sinceTimeIso = since.atZone(java.time.ZoneId.systemDefault())
                .withZoneSameInstant(java.time.ZoneOffset.UTC)
                .format(DateTimeFormatter.ISO_INSTANT);

        return openShiftClient.pods()
                .inNamespace(pod.getMetadata().getNamespace())
                .withName(pod.getMetadata().getName())
                .sinceTime(sinceTimeIso)
                .getLog();
    }

    @Override
    public List<PodLogDto> parseLog(String rawLog, String podName) {
        List<PodLogDto> result = new ArrayList<>();
        if (rawLog == null || rawLog.isBlank()) {
            return result;
        }

        LocalDateTime lastKnownTs = null;
        for (String line : rawLog.split("\\R")) {
            Matcher m = LINE_PATTERN.matcher(line);
            if (m.matches()) {
                lastKnownTs = LocalDateTime.parse(m.group("ts"), TS_FORMAT);
                PodLogDto dto = new PodLogDto(m.group("level"), lastKnownTs, m.group("msg"), podName);
                result.add(dto);
            } else if (!result.isEmpty()) {
                // многострочный stacktrace / continuation — клеим к предыдущей записи
                PodLogDto prev = result.get(result.size() - 1);
                prev.setMessage(prev.getMessage() + System.lineSeparator() + line);
            } else {
                // строка без метки времени в самом начале лога — заводим отдельную запись
                PodLogDto dto = new PodLogDto("UNKNOWN", lastKnownTs, line, podName);
                result.add(dto);
            }
        }
        return result;
    }
}
