package io.arconia.rewrite.spring.boot.properties;

import org.junit.jupiter.api.Test;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.TypeValidation;

import static org.openrewrite.java.Assertions.java;

/**
 * Unit tests for the edge cases of the recipes on Spring Boot configuration properties in Java code.
 */
class JavaPropertyReferencesEdgeCaseTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new RenameSpringBootPropertyKey("server.error.include-message", "spring.web.error.include-message", null, null, null))
                .parser(SpringJavaParser.create());
    }

    @Test
    void valueWithEscapeSequencesIsKept() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = "server.error.include-message=a\\tb \\"c\\" \\u00e9")
                        class DemoTests {
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = "spring.web.error.include-message=a\\tb \\"c\\" \\u00e9")
                        class DemoTests {
                        }
                        """
                )
        );
    }

    @Test
    void keysNotWrittenAsOneLiteralAreLeftAsIs() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;

                        @SpringBootTest(properties = { DemoTests.PROPERTY, "server.error." + "include-message=ALWAYS", "server.error.include-message=a\\nserver.port=0" })
                        @ConditionalOnProperty(prefix = DemoTests.PREFIX, name = "include-message")
                        class DemoTests {
                            static final String PROPERTY = "server.error.include-message=ALWAYS";
                            static final String PREFIX = "server.error";
                            static final String KEY = "server.error.include-message";

                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add(KEY, () -> "ALWAYS");
                            }
                        }
                        """
                )
        );
    }

    @Test
    void recipesInSequenceSeeTheChangesOfTheOnesBefore() {
        rewriteRun(
                spec -> spec.recipes(
                        new RenameSpringBootPropertyKey("app.one", "app.two", null, null, null),
                        new RenameSpringBootPropertyKey("app.two", "app.three", null, null, null),
                        new CommentSpringBootProperty("app.three", "Review", null, null))
                        .expectedCyclesThatMakeChanges(1),
                //language=java
                java(
                        """
                        import org.springframework.beans.factory.annotation.Value;

                        class Demo {
                            @Value("${app.one}")
                            String value;
                        }
                        """,
                        """
                        import org.springframework.beans.factory.annotation.Value;

                        class Demo {
                            @Value(/* Review */ "${app.three}")
                            String value;
                        }
                        """
                )
        );
    }

    @Test
    void sourcesWithoutTypesDontFail() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()).typeValidationOptions(TypeValidation.none()),
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;

                        @SpringBootTest(properties = "server.error.include-message=ALWAYS")
                        class DemoTests {
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("server.error.include-message", () -> "ALWAYS");
                            }
                        }
                        """
                )
        );
    }

    @Test
    void nestedAndRepeatedPlaceholders() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.beans.factory.annotation.Value;

                        class Demo {
                            @Value("#{'${server.error.include-message:${server.error.include-message}}'.trim()} ${server.error.include-message-other} $${server.port}")
                            String value;
                        }
                        """,
                        """
                        import org.springframework.beans.factory.annotation.Value;

                        class Demo {
                            @Value("#{'${spring.web.error.include-message:${spring.web.error.include-message}}'.trim()} ${server.error.include-message-other} $${server.port}")
                            String value;
                        }
                        """
                )
        );
    }

    @Test
    void relaxedBindingAndWindowsLineEndings() {
        rewriteRun(
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = \"""
                                server.port=0
                                server.error.includeMessage = ALWAYS
                                \""")
                        class DemoTests {
                        }
                        """.replace("\n", "\r\n"),
                        """
                        import org.springframework.boot.test.context.SpringBootTest;

                        @SpringBootTest(properties = \"""
                                server.port=0
                                spring.web.error.include-message = ALWAYS
                                \""")
                        class DemoTests {
                        }
                        """.replace("\n", "\r\n")
                )
        );
    }

    @Test
    void composedTestAnnotation() {
        rewriteRun(
                //language=java
                java(
                        """
                        import java.lang.annotation.Retention;
                        import java.lang.annotation.RetentionPolicy;
                        import org.springframework.boot.test.context.SpringBootTest;

                        @Retention(RetentionPolicy.RUNTIME)
                        @SpringBootTest
                        @interface IntegrationTest {
                            String[] properties() default {};
                        }
                        """
                ),
                //language=java
                java(
                        """
                        @IntegrationTest(properties = "server.error.include-message=ALWAYS")
                        class DemoTests {
                        }
                        """,
                        """
                        @IntegrationTest(properties = "spring.web.error.include-message=ALWAYS")
                        class DemoTests {
                        }
                        """
                )
        );
    }

    @Test
    void conditionOnSeveralNamesKeepsAKeyRenamedOutsideThePrefix() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

                        @ConditionalOnProperty(prefix = "server.error", name = { "include-message", "path" })
                        class Demo {
                        }
                        """
                )
        );
    }

    @Test
    void deleteKeepsTheLayoutOfTheRemainingCode() {
        rewriteRun(
                spec -> spec.recipe(new DeleteSpringBootProperty("app.gone", null, null, null)),
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.TestPropertySource;

                        @SpringBootTest(properties = {
                                "app.gone=1",
                                // Kept
                                "app.kept=1",
                                "app.gone=2",
                                "app.other=1",
                                "app.gone=3"
                        })
                        @TestPropertySource(properties = \"""
                                app.gone=1
                                app.kept=1
                                # app.gone=2
                                app.gone
                                \""")
                        class DemoTests {
                            static void properties(DynamicPropertyRegistry registry, boolean enabled) {
                                // Before
                                registry.add("app.gone", () -> "1");
                                // After
                                registry.add("app.kept", () -> "1");
                                if (enabled)
                                    registry.add("app.gone", () -> "2");
                                Runnable runnable = () -> registry.add("app.gone", () -> "3");
                            }
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.TestPropertySource;

                        @SpringBootTest(properties = {
                                // Kept
                                "app.kept=1",
                                "app.other=1"
                        })
                        @TestPropertySource(properties = \"""
                                app.kept=1
                                # app.gone=2
                                \""")
                        class DemoTests {
                            static void properties(DynamicPropertyRegistry registry, boolean enabled) {
                                // After
                                registry.add("app.kept", () -> "1");
                                if (enabled)
                                    registry.add("app.gone", () -> "2");
                                Runnable runnable = () -> registry.add("app.gone", () -> "3");
                            }
                        }
                        """
                )
        );
    }

}
