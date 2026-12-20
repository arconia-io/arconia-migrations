package io.arconia.rewrite.spring.boot4;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.assertj.core.api.Assertions.assertThat;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.java;

class UpgradeSpringBoot_4_1_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.boot4.UpgradeSpringBoot_4_1");
    }

    @Test
    @DocumentExample
    void dependencies() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                //language=groovy
                buildGradle(
                        """
                        plugins {
                            id 'java-library'
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "org.springframework.boot:spring-boot:4.0.0"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("spring-boot dependency upgraded to 4.1.x")
                                    .containsPattern("org\\.springframework\\.boot:spring-boot:4\\.1\\.\\d+");
                            return actual;
                        })
                )
        );
    }

    @Test
    void springdoc() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                //language=groovy
                buildGradle(
                        """
                        plugins {
                            id 'java-library'
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation platform("org.springdoc:springdoc-openapi-bom:2.8.17")
                            implementation "org.springdoc:springdoc-openapi-starter-webmvc-api:2.8.17"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("springdoc-openapi upgraded to 3.2.0")
                                    .containsPattern("org\\.springdoc:springdoc-openapi-bom:3\\.2\\.0\"")
                                    .containsPattern("org\\.springdoc:springdoc-openapi-starter-webmvc-api:3\\.2\\.0\"");
                            return actual;
                        })
                )
        );
    }

    @Test
    void logbook() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi())
                        .parser(JavaParser.fromJavaVersion()
                                .classpathFromResources(new InMemoryExecutionContext(),
                                        "logbook-api-4.1", "logbook-core-4.1", "logbook-json-4.1", "jackson-core-3.2")),
                //language=groovy
                buildGradle(
                        """
                        plugins {
                            id 'java-library'
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation platform("org.zalando:logbook-bom:4.1.0")
                            implementation "org.zalando:logbook-json:4.1.0"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("Logbook upgraded to 4.2.x")
                                    .containsPattern("org\\.zalando:logbook-bom:4\\.2\\.\\d+")
                                    .containsPattern("org\\.zalando:logbook-json:4\\.2\\.\\d+");
                            return actual;
                        })
                ),
                //language=java
                java(
                        """
                        import org.zalando.logbook.core.StatusCodeBasedSink;
                        import org.zalando.logbook.json.FastJsonHttpLogFormatter;
                        import org.zalando.logbook.json.JsonFieldWriter;
                        import tools.jackson.core.json.JsonFactory;

                        class LogbookConfiguration {
                            StatusCodeBasedSink sink = null;

                            FastJsonHttpLogFormatter formatter(JsonFactory factory, JsonFieldWriter writer) {
                                return new FastJsonHttpLogFormatter(factory, writer, true);
                            }
                        }
                        """,
                        """
                        /* Deprecated in Logbook 4.2. Spring Boot auto-configuration now creates a replacement bean: inject Sink instead of this type. */
                        import org.zalando.logbook.core.StatusCodeBasedSink;
                        import org.zalando.logbook.json.FastJsonHttpLogFormatter;
                        import org.zalando.logbook.json.JsonFieldWriter;
                        import tools.jackson.core.json.JsonFactory;

                        class LogbookConfiguration {
                            StatusCodeBasedSink sink = null;

                            FastJsonHttpLogFormatter formatter(JsonFactory factory, JsonFieldWriter writer) {
                                return new FastJsonHttpLogFormatter(factory, writer);
                            }
                        }
                        """
                )
        );
    }

}
