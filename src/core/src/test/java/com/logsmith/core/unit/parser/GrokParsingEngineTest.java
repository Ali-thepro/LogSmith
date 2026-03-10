package com.logsmith.core.unit.parser;

import com.logsmith.core.parser.GrokParsingEngine;
import com.logsmith.core.parser.ParsingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GrokParsingEngineTest {

    private GrokParsingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new GrokParsingEngine(JsonMapper.builder().build());
    }

    @Nested
    @DisplayName("Basic grok parsing")
    class BasicParsing {

        @Test
        @DisplayName("should parse with COMBINEDAPACHELOG pattern")
        void shouldParseCombinedApacheLog() {
            String input = "127.0.0.1 - frank [10/Oct/2000:13:55:36 -0700] " +
                    "\"GET /apache_pb.gif HTTP/1.0\" 200 2326 " +
                    "\"http://www.example.com/start.html\" " +
                    "\"Mozilla/4.08 [en] (Win98; I ;Nav)\"";
            String rules = """
                    {"pattern":"%{COMBINEDAPACHELOG}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("clientip", "127.0.0.1")
                    .containsEntry("auth", "frank")
                    .containsEntry("verb", "GET")
                    .containsEntry("response", "200");
        }

        @Test
        @DisplayName("should parse with COMMONAPACHELOG pattern")
        void shouldParseCommonApacheLog() {
            String input = "127.0.0.1 - frank [10/Oct/2000:13:55:36 -0700] \"GET /apache_pb.gif HTTP/1.0\" 200 2326";
            String rules = """
                    {"pattern":"%{COMMONAPACHELOG}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("clientip", "127.0.0.1")
                    .containsEntry("auth", "frank")
                    .containsEntry("verb", "GET")
                    .containsEntry("response", "200");
        }

        @Test
        @DisplayName("should parse with simple named patterns")
        void shouldParseWithNamedPatterns() {
            String input = "192.168.1.1 INFO Request processed";
            String rules = """
                    {"pattern":"%{IP:client_ip} %{WORD:level} %{GREEDYDATA:message}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("client_ip", "192.168.1.1")
                    .containsEntry("level", "INFO")
                    .containsEntry("message", "Request processed");
        }

        @Test
        @DisplayName("should throw when pattern does not match")
        void shouldThrowOnNoMatch() {
            String rules = """
                    {"pattern":"%{IP:ip} %{WORD:method}"}""";

            assertThatThrownBy(() -> engine.parse("no match here", rules))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Pattern did not match");
        }

        @Test
        @DisplayName("should throw when rules are null")
        void shouldThrowOnNullRules() {
            assertThatThrownBy(() -> engine.parse("some line", null))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Grok parsing rules are required");
        }

        @Test
        @DisplayName("should throw when rules are blank")
        void shouldThrowOnBlankRules() {
            assertThatThrownBy(() -> engine.parse("some line", "   "))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Grok parsing rules are required");
        }

        @Test
        @DisplayName("should throw when pattern is blank")
        void shouldThrowOnBlankPattern() {
            assertThatThrownBy(() -> engine.parse("some line", """
                    {"pattern":""}"""))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Grok pattern is required");
        }
    }

    @Nested
    @DisplayName("Sub-field whitelist filtering")
    class SubFieldWhitelist {

        @Test
        @DisplayName("should output ONLY user-named fields (ts, level, msg) from TIMESTAMP_ISO8601 pattern")
        void shouldOutputOnlyUserNamedFields() {
            String input = "2024-01-15T10:30:00.000Z INFO Hello world";
            String rules = """
                    {"pattern":"%{TIMESTAMP_ISO8601:ts} %{WORD:level} %{GREEDYDATA:msg}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("ts", "2024-01-15T10:30:00.000Z")
                    .containsEntry("level", "INFO")
                    .containsEntry("msg", "Hello world")
                    .containsOnlyKeys("ts", "level", "msg");
        }

        @Test
        @DisplayName("should NOT include internal sub-fields like YEAR, MONTHNUM, MONTHDAY, HOUR, MINUTE, SECOND, ISO8601_TIMEZONE")
        void shouldNotIncludeInternalSubFields() {
            String input = "2024-01-15T10:30:00.000Z INFO Hello world";
            String rules = """
                    {"pattern":"%{TIMESTAMP_ISO8601:ts} %{WORD:level} %{GREEDYDATA:msg}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            Set<String> internalSubFields = Set.of(
                    "YEAR", "MONTHNUM", "MONTHDAY", "HOUR", "MINUTE", "SECOND",
                    "ISO8601_TIMEZONE", "MONTHNUM2", "MONTHDAY2"
            );

            for (String internalField : internalSubFields) {
                assertThat(result).doesNotContainKey(internalField);
            }
        }

        @Test
        @DisplayName("should drop bare %{IP} (no name) from output")
        void shouldDropBarePatternWithNoName() {
            String input = "192.168.1.1 GET";
            String rules = """
                    {"pattern":"%{IP} %{WORD:action}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("action", "GET")
                    .containsOnlyKeys("action");
        }

        @Test
        @DisplayName("should include named %{IP:source_ip} in output")
        void shouldIncludeNamedIpInOutput() {
            String input = "192.168.1.1 GET";
            String rules = """
                    {"pattern":"%{IP:source_ip} %{WORD:action}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("source_ip", "192.168.1.1")
                    .containsEntry("action", "GET")
                    .containsOnlyKeys("source_ip", "action");
        }

        @Test
        @DisplayName("should filter sub-fields from COMMONAPACHELOG when user specifies named captures")
        void shouldFilterSubFieldsFromComplexPattern() {
            String input = "2024-01-15T10:30:00.000Z ERROR 12345 Server crashed";
            String rules = """
                    {"pattern":"%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} %{NUMBER:pid} %{GREEDYDATA:message}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsOnlyKeys("timestamp", "level", "pid", "message")
                    .containsEntry("timestamp", "2024-01-15T10:30:00.000Z")
                    .containsEntry("level", "ERROR")
                    .containsEntry("pid", "12345")
                    .containsEntry("message", "Server crashed");
        }
    }

    @Nested
    @DisplayName("Custom patterns")
    class CustomPatterns {

        @Test
        @DisplayName("should support custom grok patterns")
        void shouldSupportCustomPatterns() {
            String input = "STATUS=200 MSG=OK";
            String rules = """
                    {
                      "pattern":"%{CUSTOM_STATUS:status} MSG=%{WORD:msg}",
                      "customPatterns":{"CUSTOM_STATUS":"STATUS=[2-5]\\\\d{2}"}
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("status", "STATUS=200")
                    .containsEntry("msg", "OK");
        }

        @Test
        @DisplayName("should support multiple custom patterns")
        void shouldSupportMultipleCustomPatterns() {
            String input = "APP:myapp LEV:INFO";
            String rules = """
                    {
                      "pattern":"%{APP_NAME:app} %{LOG_LEVEL:level}",
                      "customPatterns":{
                        "APP_NAME":"APP:\\\\w+",
                        "LOG_LEVEL":"LEV:\\\\w+"
                      }
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("app", "APP:myapp")
                    .containsEntry("level", "LEV:INFO");
        }
    }

    @Nested
    @DisplayName("Unknown/invalid patterns (M4/M6)")
    class UnknownPatterns {

        @Test
        @DisplayName("should throw ParsingException with friendly message for unknown pattern like %{date}")
        void shouldThrowFriendlyMessageForUnknownPattern() {
            String rules = """
                    {"pattern":"%{date:timestamp} %{WORD:level}"}""";

            assertThatThrownBy(() -> engine.parse("2024-01-15 INFO", rules))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Unknown grok pattern")
                    .hasMessageContaining("date")
                    .hasMessageContaining("CASE-SENSITIVE");
        }

        @Test
        @DisplayName("should throw ParsingException for unknown pattern with descriptive guidance")
        void shouldProvidePatternGuidance() {
            String rules = """
                    {"pattern":"%{TIMESTAMP:ts} %{loglevel:lvl}"}""";

            assertThatThrownBy(() -> engine.parse("2024-01-15 INFO", rules))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("CASE-SENSITIVE")
                    .hasMessageContaining("pattern reference");
        }
    }

    @Nested
    @DisplayName("Thread safety (H7)")
    class ThreadSafety {

        @Test
        @DisplayName("should parse concurrently from multiple threads without errors")
        void shouldBeSafeUnderConcurrentAccess() throws InterruptedException {
            int threadCount = 10;
            CountDownLatch startLatch = new CountDownLatch(1);
            CountDownLatch doneLatch = new CountDownLatch(threadCount);
            CopyOnWriteArrayList<Map<String, Object>> results = new CopyOnWriteArrayList<>();
            CopyOnWriteArrayList<Throwable> errors = new CopyOnWriteArrayList<>();

            String rules = """
                    {"pattern":"%{IP:ip} %{WORD:method} %{GREEDYDATA:path}"}""";

            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            try {
                for (int i = 0; i < threadCount; i++) {
                    final int index = i;
                    executor.submit(() -> {
                        try {
                            startLatch.await();
                            String input = "10.0.0." + index + " GET /api/resource/" + index;
                            Map<String, Object> result = engine.parse(input, rules);
                            results.add(result);
                        } catch (Throwable t) {
                            errors.add(t);
                        } finally {
                            doneLatch.countDown();
                        }
                    });
                }

                startLatch.countDown();
                boolean completed = doneLatch.await(10, TimeUnit.SECONDS);

                assertThat(completed).isTrue();
                assertThat(errors).isEmpty();
                assertThat(results).hasSize(threadCount);

                for (Map<String, Object> result : results) {
                    assertThat(result)
                            .containsKey("ip")
                            .containsKey("method")
                            .containsKey("path");
                    assertThat(result.get("method")).isEqualTo("GET");
                }
            } finally {
                executor.shutdown();
                executor.awaitTermination(5, TimeUnit.SECONDS);
            }
        }
    }

    @Nested
    @DisplayName("Field mappings")
    class FieldMappings {

        @Test
        @DisplayName("should rename fields via KEEP mappings")
        void shouldRenameFields() {
            String input = "127.0.0.1 - frank [10/Oct/2000:13:55:36 -0700] \"GET /apache_pb.gif HTTP/1.0\" 200 2326";
            String rules = """
                    {
                      "pattern":"%{COMMONAPACHELOG}",
                      "fieldMappings":[
                        {"sourceField":"clientip","action":"KEEP","rename":"client_ip"},
                        {"sourceField":"auth","action":"DROP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("client_ip", "127.0.0.1")
                    .doesNotContainKey("clientip")
                    .doesNotContainKey("auth");
        }

        @Test
        @DisplayName("should DROP fields via mappings")
        void shouldDropFields() {
            String input = "192.168.1.1 INFO Request processed";
            String rules = """
                    {
                      "pattern":"%{IP:client_ip} %{WORD:level} %{GREEDYDATA:message}",
                      "fieldMappings":[
                        {"sourceField":"level","action":"DROP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("client_ip", "192.168.1.1")
                    .containsEntry("message", "Request processed")
                    .doesNotContainKey("level");
        }

        @Test
        @DisplayName("should keep unmapped fields when no mapping exists for them")
        void shouldKeepUnmappedFields() {
            String input = "192.168.1.1 INFO Request processed";
            String rules = """
                    {
                      "pattern":"%{IP:client_ip} %{WORD:level} %{GREEDYDATA:message}",
                      "fieldMappings":[
                        {"sourceField":"client_ip","action":"KEEP","rename":"ip"}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("ip", "192.168.1.1")
                    .containsEntry("level", "INFO")
                    .containsEntry("message", "Request processed")
                    .doesNotContainKey("client_ip");
        }
    }

    @Nested
    @DisplayName("parseAll")
    class ParseAll {

        @Test
        @DisplayName("should parse multiple lines with mixed results")
        void shouldParseMultipleLines() {
            String rules = """
                    {"pattern":"%{IP:ip} %{WORD:method}"}""";

            var results = engine.parseAll(
                    List.of(
                            "192.168.1.1 GET",
                            "not matching",
                            "10.0.0.1 POST"
                    ),
                    rules
            );

            assertThat(results).hasSize(3);
            assertThat(results.get(0).getParsed()).containsEntry("ip", "192.168.1.1");
            assertThat(results.get(1).getError()).isNotNull();
            assertThat(results.get(2).getParsed()).containsEntry("method", "POST");
        }
    }

    @Nested
    @DisplayName("Auto-escaping with real Spring Boot logs")
    class AutoEscapingRealWorld {

        private static final String SPRING_BOOT_PATTERN =
                "%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} %{NUMBER:pid} --- [%{DATA:app}] [%{DATA:thread}] %{DATA:logger} : %{GREEDYDATA:message}";

        private static final String SPRING_BOOT_TRACE_PATTERN =
                "%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} %{NUMBER:pid} --- [%{DATA:app}] [%{DATA:thread}] [%{DATA:trace}] %{DATA:logger} : %{GREEDYDATA:message}";

        @Test
        @DisplayName("Test 1: Should parse Spring Boot single-line WARN log")
        void shouldParseSpringBootWarnLog() {
            String log = "2026-03-04T09:07:07.236Z  WARN 43604 --- [core] [nio-8081-exec-4] c.l.core.security.JwtTenantExtractor     : User 885a744b requested tenant 9305ee03 but does not belong to it.";
            String rules = String.format("""
                    {"pattern":"%s"}""", SPRING_BOOT_PATTERN);

            Map<String, Object> result = engine.parse(log, rules);

            assertThat(result)
                    .containsEntry("timestamp", "2026-03-04T09:07:07.236Z")
                    .containsEntry("level", "WARN")
                    .containsEntry("pid", "43604")
                    .containsEntry("app", "core")
                    .containsEntry("thread", "nio-8081-exec-4");
            assertThat(result.get("logger").toString()).contains("JwtTenantExtractor");
            assertThat(result.get("message").toString()).startsWith("User 885a744b");
        }

        @Test
        @DisplayName("Test 2: Should parse Spring Boot 4.0 three-bracket format with trace ID")
        void shouldParseSpringBootTraceFormat() {
            String log = "2026-01-16T11:21:17.969Z  INFO 8291 --- [order-service] [main] [                                                 ] org.hibernate.orm.connections.pooling    : HHH10001005: Database info:";
            String rules = String.format("""
                    {"pattern":"%s"}""", SPRING_BOOT_TRACE_PATTERN);

            Map<String, Object> result = engine.parse(log, rules);

            assertThat(result)
                    .containsEntry("timestamp", "2026-01-16T11:21:17.969Z")
                    .containsEntry("level", "INFO")
                    .containsEntry("pid", "8291")
                    .containsEntry("app", "order-service")
                    .containsEntry("thread", "main");
            assertThat(result.get("logger").toString()).contains("hibernate");
            assertThat(result.get("message").toString()).startsWith("HHH10001005");
        }

        @Test
        @DisplayName("Test 3: Multi-line log merged by Vector - full stack trace in message field")
        void shouldParseMultiLineLogMergedByVector() {
            String rules = String.format("""
                    {"pattern":"%s"}""", SPRING_BOOT_PATTERN);

            String mergedLog = "2026-01-15T18:22:00.123Z ERROR 45469 --- [nio-8080-exec-1] [nio-8080-exec-1] c.e.myapp.MyController : An error occurred while processing the request\n" +
                    "\n" +
                    "java.lang.RuntimeException: Something went wrong in the service layer\n" +
                    "    at com.example.myapp.MyService.riskyMethod(MyService.java:42)\n" +
                    "    at com.example.myapp.MyController.handleRequest(MyController.java:25)\n" +
                    "    at java.base/jdk.internal.reflect.NativeMethodAccessorImpl.invoke0(Native Method)\n" +
                    "    at java.base/jdk.internal.reflect.NativeMethodAccessorImpl.invoke(NativeMethodAccessorImpl.java:62)\n" +
                    "    at java.base/jdk.internal.reflect.DelegatingMethodAccessorImpl.invoke(DelegatingMethodAccessorImpl.java:43)\n" +
                    "    at java.base/java.lang.reflect.Method.invoke(Method.java:566)\n" +
                    "    at org.springframework.web.method.support.InvocableHandlerMethod.doInvoke(InvocableHandlerMethod.java:197)\n" +
                    "    at org.springframework.web.method.support.InvocableHandlerMethod.invokeForRequest(InvocableHandlerMethod.java:141)\n" +
                    "    at org.apache.tomcat.util.threads.TaskThread$WrappingRunnable.run(TaskThread.java:61)\n" +
                    "    at java.base/java.lang.Thread.run(Thread.java:834)\n" +
                    "Caused by: java.io.IOException: Failed to read data from database\n" +
                    "    at com.example.myapp.MyRepository.readData(MyRepository.java:89)";

            Map<String, Object> result = engine.parse(mergedLog, rules);

            assertThat(result)
                    .containsEntry("timestamp", "2026-01-15T18:22:00.123Z")
                    .containsEntry("level", "ERROR")
                    .containsEntry("pid", "45469");

            String message = result.get("message").toString();
            assertThat(message).startsWith("An error occurred while processing the request");
            assertThat(message).contains("java.lang.RuntimeException: Something went wrong in the service layer");
            assertThat(message).contains("at com.example.myapp.MyService.riskyMethod(MyService.java:42)");
            assertThat(message).contains("at com.example.myapp.MyController.handleRequest(MyController.java:25)");
            assertThat(message).contains("Caused by: java.io.IOException: Failed to read data from database");
            assertThat(message).contains("at com.example.myapp.MyRepository.readData(MyRepository.java:89)");
        }

        @Test
        @DisplayName("Test 4: parseAll with merged multi-line entries from Vector")
        void shouldParseAllWithMergedMultiLineEntries() {
            String rules = String.format("""
                    {"pattern":"%s"}""", SPRING_BOOT_PATTERN);

            String errorEntry = "2026-01-15T18:22:00.123Z ERROR 45469 --- [nio-8080-exec-1] [nio-8080-exec-1] c.e.myapp.MyController : An error occurred\n" +
                    "java.lang.RuntimeException: Something went wrong\n" +
                    "    at com.example.myapp.MyService.riskyMethod(MyService.java:42)\n" +
                    "    at com.example.myapp.MyController.handleRequest(MyController.java:25)";

            String normalEntry = "2026-01-15T18:22:01.456Z  INFO 45469 --- [nio-8080-exec-1] [nio-8080-exec-1] c.e.myapp.MyController : Request completed successfully";

            var results = engine.parseAll(List.of(errorEntry, normalEntry), rules);

            assertThat(results).hasSize(2);

            // Entry 1: multi-line - message should contain full stack trace
            assertThat(results.get(0).getParsed()).isNotNull();
            assertThat(results.get(0).getError()).isNull();
            assertThat(results.get(0).getParsed()).containsEntry("level", "ERROR");
            String msg1 = results.get(0).getParsed().get("message").toString();
            assertThat(msg1).startsWith("An error occurred");
            assertThat(msg1).contains("java.lang.RuntimeException");
            assertThat(msg1).contains("at com.example.myapp.MyService.riskyMethod");

            assertThat(results.get(1).getParsed()).isNotNull();
            assertThat(results.get(1).getError()).isNull();
            assertThat(results.get(1).getParsed()).containsEntry("level", "INFO");
            assertThat(results.get(1).getParsed().get("message").toString()).contains("Request completed successfully");
        }

        @Test
        @DisplayName("Test 5: parseAll batch with mixed success/failure (non-merged lines)")
        void shouldHandleMixedBatchResults() {
            String rules = String.format("""
                    {"pattern":"%s"}""", SPRING_BOOT_PATTERN);

            var results = engine.parseAll(
                    List.of(
                            "2026-03-04T09:07:07.236Z  WARN 43604 --- [core] [nio-8081-exec-4] c.l.core.security.JwtTenantExtractor     : User 885a744b requested tenant 9305ee03 but does not belong to it.",
                            "\tDatabase JDBC URL [jdbc:postgresql://localhost:5432/order_db]",
                            "\tDatabase driver: PostgreSQL JDBC Driver",
                            "2026-03-04T09:07:08.001Z  INFO 43604 --- [core] [nio-8081-exec-4] c.l.core.service.UserService     : User lookup completed"
                    ),
                    rules
            );

            assertThat(results).hasSize(4);

            assertThat(results.get(0).getParsed()).isNotNull();
            assertThat(results.get(0).getError()).isNull();
            assertThat(results.get(0).getParsed()).containsEntry("level", "WARN");

            assertThat(results.get(1).getError()).isNotNull();

            assertThat(results.get(2).getError()).isNotNull();

            assertThat(results.get(3).getParsed()).isNotNull();
            assertThat(results.get(3).getError()).isNull();
            assertThat(results.get(3).getParsed()).containsEntry("level", "INFO");
            assertThat(results.get(3).getParsed().get("message").toString()).contains("User lookup completed");
        }

        @Test
        @DisplayName("Test 6: Multi-line with leading spaces on continuation - message captures full stack trace")
        void shouldCaptureFullStackTraceWithLeadingSpaces() {
            String rules = String.format("""
                    {"pattern":"%s"}""", SPRING_BOOT_PATTERN);

            String mergedLog = "2026-03-04T09:07:09.234Z ERROR 43604 --- [core] [nio-8081-exec-4] c.l.core.service.UserService     : Failed to process request\n" +
                    "\n" +
                    "  java.lang.NullPointerException: Cannot invoke method on null\n" +
                    "      at com.logsmith.core.service.UserService.process(UserService.java:42)\n" +
                    "      at com.logsmith.core.controller.UserController.handle(UserController.java:25)";

            Map<String, Object> result = engine.parse(mergedLog, rules);

            assertThat(result)
                    .containsEntry("timestamp", "2026-03-04T09:07:09.234Z")
                    .containsEntry("level", "ERROR")
                    .containsEntry("pid", "43604")
                    .containsEntry("app", "core")
                    .containsEntry("thread", "nio-8081-exec-4");

            String message = result.get("message").toString();
            assertThat(message).startsWith("Failed to process request");
            assertThat(message).contains("java.lang.NullPointerException: Cannot invoke method on null");
            assertThat(message).contains("at com.logsmith.core.service.UserService.process(UserService.java:42)");
        }

        @Test
        @DisplayName("Star trick: partial pattern with GREEDYDATA catches remaining text")
        void shouldSupportIncrementalPatternBuilding() {
            String rules = """
                    {"pattern":"%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} %{GREEDYDATA:rest}"}""";

            String log = "2026-03-04T09:07:07.236Z  WARN 43604 --- [core] [nio-8081-exec-4] c.l.core.security.JwtTenantExtractor     : User 885a744b requested tenant 9305ee03 but does not belong to it.";
            Map<String, Object> result = engine.parse(log, rules);

            assertThat(result)
                    .containsEntry("timestamp", "2026-03-04T09:07:07.236Z")
                    .containsEntry("level", "WARN");
            assertThat(result.get("rest").toString()).startsWith("43604");
        }
    }
}
