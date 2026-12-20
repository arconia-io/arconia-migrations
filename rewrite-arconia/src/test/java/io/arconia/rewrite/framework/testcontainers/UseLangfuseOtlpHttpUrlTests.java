package io.arconia.rewrite.framework.testcontainers;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

/**
 * Tests for {@link UseLangfuseOtlpHttpUrl}.
 */
class UseLangfuseOtlpHttpUrlTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new UseLangfuseOtlpHttpUrl())
                .parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-testcontainers-langfuse-0.34", "testcontainers-2.0"));
    }

    @Test
    @DocumentExample
    void replacesMethodAndConstant() {
        rewriteRun(
                //language=java
                java(
                        """
                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            String path = LangfuseContainer.OTLP_TRACES_PATH;

                            String url(LangfuseContainer langfuse) {
                                return langfuse.getOtlpTracesUrl();
                            }
                        }
                        """,
                        """
                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            String path = LangfuseContainer.OTLP_PATH + "/v1/traces";

                            String url(LangfuseContainer langfuse) {
                                return langfuse.getOtlpHttpUrl() + "/v1/traces";
                            }
                        }
                        """)
        );
    }

    @Test
    void keepsTheMeaningInsideOtherExpressions() {
        rewriteRun(
                //language=java
                java(
                        """
                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            int length(LangfuseContainer langfuse) {
                                System.setProperty("endpoint", langfuse.getOtlpTracesUrl());
                                return langfuse.getOtlpTracesUrl().length() + LangfuseContainer.OTLP_TRACES_PATH.length();
                            }
                        }
                        """,
                        """
                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            int length(LangfuseContainer langfuse) {
                                System.setProperty("endpoint", langfuse.getOtlpHttpUrl() + "/v1/traces");
                                return (langfuse.getOtlpHttpUrl() + "/v1/traces").length() + (LangfuseContainer.OTLP_PATH + "/v1/traces").length();
                            }
                        }
                        """)
        );
    }

    @Test
    void replacesStaticallyImportedConstant() {
        rewriteRun(
                //language=java
                java(
                        """
                        import static io.arconia.testcontainers.langfuse.LangfuseContainer.OTLP_TRACES_PATH;

                        class Demo {
                            String path = OTLP_TRACES_PATH;
                        }
                        """,
                        """
                        import static io.arconia.testcontainers.langfuse.LangfuseContainer.OTLP_PATH;

                        class Demo {
                            String path = OTLP_PATH + "/v1/traces";
                        }
                        """)
        );
    }

    @Test
    void replacesMethodReferencesWithLambdas() {
        rewriteRun(
                //language=java
                java(
                        """
                        import java.util.function.Function;
                        import java.util.function.Supplier;

                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            static LangfuseContainer langfuse;

                            Function<LangfuseContainer, String> unbound = LangfuseContainer::getOtlpTracesUrl;

                            void register(Supplier<Object> value) {
                                register(langfuse::getOtlpTracesUrl);
                            }
                        }
                        """,
                        """
                        import java.util.function.Function;
                        import java.util.function.Supplier;

                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            static LangfuseContainer langfuse;

                            Function<LangfuseContainer, String> unbound = container -> container.getOtlpHttpUrl() + "/v1/traces";

                            void register(Supplier<Object> value) {
                                register(() -> langfuse.getOtlpHttpUrl() + "/v1/traces");
                            }
                        }
                        """)
        );
    }

}
