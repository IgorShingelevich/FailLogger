# fail-logger

JUnit5 class-level `@FailLogger` extension: при падении теста на ЛЮБОЙ фазе
(BeforeAll/BeforeEach/тело теста/AfterEach/AfterAll) собирает логи трёх
подов OpenShift за окно `[инициализация класса .. afterAll]`, кладёт их
в защищённый каталог (структура `{critRun|alphaRun|enablerRun|currentRun}/`)
и прикладывает как вложение в Allure. Плюс — ретеншн 20 дней и сводка
по всем упавшим классам за прогон.

## Использование

```java
@FailLogger(namespace = "qa-env", podNames = {"pod1", "pod2", "pod3"})
@ExtendWith(SpringExtension.class)
class SomeGrpcKafkaFlowTest {
    @Test
    void shouldDoSomething() { ... }
}
```

## Конфигурация (system properties)

| Свойство | Дефолт | Назначение |
|---|---|---|
| `qa.logs.base.dir` | `./qa-fail-logs` | Корневая директория хранения |
| `qa.logs.retention.days` | `20` | Сколько дней хранить логи падений |
| `qa.run.type` | `CUSTOM` | `CRIT`/`ALPHA`/`ENABLERS`/`CUSTOM` |
| `qa.openshift.namespace` | `default` | Namespace, если не задан в аннотации |

## Регистрация listener'ов

Обязательно наличие двух файлов в `src/test/resources/META-INF/services/`:
- `org.junit.platform.launcher.LauncherSessionListener` → `FailureLogRetentionCleaner`
- `org.junit.platform.launcher.TestExecutionListener` → `SuiteFailureSummaryListener`

(уже включены в этот репозиторий)

## Структура на диске

```
qa-fail-logs/
  critRun/
    20260730_142310_SomeTest_TEST_BODY/
      SomeTest_TEST_BODY_meta.json
      SomeTest_TEST_BODY_pod1.json
      SomeTest_TEST_BODY_pod2.json
      SomeTest_TEST_BODY_pod3.json
  run-summary_20260730_150000.json
```
