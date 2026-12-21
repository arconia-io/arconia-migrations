package io.arconia.rewrite.spring.boot.properties;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

/**
 * Unit tests for {@link RenameSpringBootPropertyKey} in Java code.
 */
class RenameSpringBootPropertyKeyJavaTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new RenameSpringBootPropertyKey("server.error.include-message", "spring.web.error.include-message", null, null, null))
                .parser(SpringJavaParser.create());
    }

    @Test
    void testAnnotationProperties() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = { "server.error.include-message=ALWAYS", "server.port=0" })
                        class DemoTests {
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = { "spring.web.error.include-message=ALWAYS", "server.port=0" })
                        class DemoTests {
                        }
                        """
                )
        );
    }

    @Test
    void testAnnotationPropertiesInEveryForm() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest("server.error.include-message: ALWAYS")
                        class ValueTests {
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest("spring.web.error.include-message: ALWAYS")
                        class ValueTests {
                        }
                        """
                ),
                //language=java
                java(
                        """
                        import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

                        @WebMvcTest(properties = "server.error.include-message=ALWAYS")
                        class SliceTests {
                        }
                        """,
                        """
                        import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

                        @WebMvcTest(properties = "spring.web.error.include-message=ALWAYS")
                        class SliceTests {
                        }
                        """
                ),
                //language=java
                java(
                        """
                        import org.springframework.test.context.TestPropertySource;

                        @TestPropertySource(properties = \"""
                                server.port=0
                                server.error.include-message=ALWAYS
                                \""")
                        class TextBlockTests {
                        }
                        """,
                        """
                        import org.springframework.test.context.TestPropertySource;

                        @TestPropertySource(properties = \"""
                                server.port=0
                                spring.web.error.include-message=ALWAYS
                                \""")
                        class TextBlockTests {
                        }
                        """
                )
        );
    }

    @Test
    void testAnnotationPropertyAlreadySetWithNewKey() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = { "server.error.include-message=ALWAYS", "spring.web.error.include-message=NEVER" })
                        class DemoTests {
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = { /* Review this value: 'server.error.include-message' was set to 'ALWAYS' before the two properties were merged. */ "spring.web.error.include-message=NEVER" })
                        class DemoTests {
                        }
                        """
                )
        );
    }

    @Test
    void collisionCommentCannotEndTheCommentEarly() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey("app.old-cron", "app.cron", null, null, null)),
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = { "app.old-cron=*/5 * * * * *", "app.cron=0 * * * * *" })
                        class DemoTests {
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = { /* Review this value: 'app.old-cron' was set to '* /5 * * * * *' before the two properties were merged. */ "app.cron=0 * * * * *" })
                        class DemoTests {
                        }
                        """
                )
        );
    }

    @Test
    void placeholders() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.beans.factory.annotation.Value;

                        class Demo {
                            @Value("${server.error.include-message}")
                            String message;

                            @Value("${server.error.includeMessage:never}")
                            String relaxed;

                            @Value("${app.message:${server.error.include-message:never}}")
                            String nested;

                            String notInAnnotation = "${server.error.include-message}";
                        }
                        """,
                        """
                        import org.springframework.beans.factory.annotation.Value;

                        class Demo {
                            @Value("${spring.web.error.include-message}")
                            String message;

                            @Value("${spring.web.error.include-message:never}")
                            String relaxed;

                            @Value("${app.message:${spring.web.error.include-message:never}}")
                            String nested;

                            String notInAnnotation = "${server.error.include-message}";
                        }
                        """
                )
        );
    }

    @Test
    void dynamicProperties() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.DynamicPropertySource;

                        class DemoTests {
                            @DynamicPropertySource
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("server.error.include-message", () -> "always");
                                registry.add("server.port", () -> 0);
                            }
                        }
                        """,
                        """
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.DynamicPropertySource;

                        class DemoTests {
                            @DynamicPropertySource
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("spring.web.error.include-message", () -> "always");
                                registry.add("server.port", () -> 0);
                            }
                        }
                        """
                )
        );
    }

    @Test
    void propertyConditions() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey("management.tracing.enabled", "management.tracing.export.enabled", null, null, null)),
                //language=java
                java(
                        """
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

                        class Demo {
                            @ConditionalOnProperty("management.tracing.enabled")
                            class FullKey {
                            }

                            @ConditionalOnProperty(prefix = "management.tracing", name = "enabled", havingValue = "true")
                            class KeyInPrefix {
                            }

                            @ConditionalOnBooleanProperty(prefix = "management", name = "tracing.enabled")
                            class BooleanCondition {
                            }
                        }
                        """,
                        """
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

                        class Demo {
                            @ConditionalOnProperty("management.tracing.export.enabled")
                            class FullKey {
                            }

                            @ConditionalOnProperty(prefix = "management.tracing", name = "export.enabled", havingValue = "true")
                            class KeyInPrefix {
                            }

                            @ConditionalOnBooleanProperty(prefix = "management", name = "tracing.export.enabled")
                            class BooleanCondition {
                            }
                        }
                        """
                )
        );
    }

    @Test
    void propertyConditionWithNewKeyOutsidePrefix() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey("management.tracing.enabled", "management.otel.tracing.enabled", null, null, null)),
                //language=java
                java(
                        """
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

                        @ConditionalOnProperty(prefix = "management.tracing", name = "enabled")
                        class Demo {
                        }
                        """,
                        """
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

                        @ConditionalOnProperty(name = "management.otel.tracing.enabled")
                        class Demo {
                        }
                        """
                )
        );
    }

    @Test
    void subProperties() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey("spring.data.mongodb", "spring.mongodb", null, null, true)),
                //language=java
                java(
                        """
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.DynamicPropertySource;

                        class DemoTests {
                            @DynamicPropertySource
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("spring.data.mongodb.uri", () -> "mongodb://localhost");
                                registry.add("spring.data.mongodb-extra", () -> "unchanged");
                            }
                        }
                        """,
                        """
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.DynamicPropertySource;

                        class DemoTests {
                            @DynamicPropertySource
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("spring.mongodb.uri", () -> "mongodb://localhost");
                                registry.add("spring.data.mongodb-extra", () -> "unchanged");
                            }
                        }
                        """
                )
        );
    }

    @Test
    void javaLeftAsIsWithPathExpressions() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey("server.error.include-message", "spring.web.error.include-message",
                        null, List.of("**/application.properties"), null)),
                //language=java
                java(
                        """
                        import org.springframework.beans.factory.annotation.Value;

                        class Demo {
                            @Value("${server.error.include-message}")
                            String message;
                        }
                        """
                )
        );
    }

    @Test
    void otherAnnotationsLeftAsIs() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.context.annotation.ImportResource;

                        @ImportResource("server.error.include-message=ALWAYS")
                        class Demo {
                        }
                        """
                )
        );
    }

}
