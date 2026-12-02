package io.arconia.rewrite.framework.arconia0;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

class UpgradeArconia_0_34_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.framework.UpgradeArconia_0_34")
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "arconia-opentelemetry-semantic-conventions-0.33",
                        "arconia-opentelemetry-ai-semantic-conventions-0.33",
                        "arconia-openinference-ai-semantic-conventions-0.33"));
    }

    @Test
    @DocumentExample
    void semanticConventionsPackagesRenamed() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import io.arconia.observation.openinference.ai.instrumentation.OpenInferenceOptions;
                        import io.arconia.observation.opentelemetry.ai.instrumentation.GenAiConventionFlavor;
                        import io.arconia.observation.opentelemetry.ai.instrumentation.langfuse.LangfuseAttributes;
                        import io.arconia.observation.opentelemetry.instrumentation.http.OpenTelemetryHttpOptions;

                        class ConventionsSettings {

                            OpenTelemetryHttpOptions httpOptions;

                            GenAiConventionFlavor flavor;

                            LangfuseAttributes langfuseAttributes;

                            OpenInferenceOptions openInferenceOptions;

                        }
                        """,
                        """
                        package com.yourorg;

                        import io.arconia.observation.openinference.ai.OpenInferenceOptions;
                        import io.arconia.observation.opentelemetry.ai.GenAiConventionFlavor;
                        import io.arconia.observation.opentelemetry.ai.langfuse.LangfuseAttributes;
                        import io.arconia.observation.opentelemetry.http.OpenTelemetryHttpOptions;

                        class ConventionsSettings {

                            OpenTelemetryHttpOptions httpOptions;

                            GenAiConventionFlavor flavor;

                            LangfuseAttributes langfuseAttributes;

                            OpenInferenceOptions openInferenceOptions;

                        }
                        """)
        );
    }

    @Test
    void aiConventionsContentCapturePropertiesMigrated() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.observations.conventions.opentelemetry.ai.capture-message-content=true
                        arconia.observations.conventions.opentelemetry.ai.capture-tool-definitions=true
                        arconia.observations.conventions.opentelemetry.ai.capture-tool-call-content=true
                        arconia.observations.conventions.opentelemetry.ai.inference-content-destination=log-events
                        """,
                        """
                        arconia.observations.conventions.opentelemetry.ai.capture-content=log-events
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void aiConventionsCaptureContentOfReleasesBefore032Migrated() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
                        //language=groovy
                        buildGradle(buildWithArconia("0.31.0"), s -> s.after(actual -> actual)),
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.capture-content=span-events
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-definitions=true
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-call-content=true
                                """,
                                """
                                arconia.observations.conventions.opentelemetry.ai.capture-content=span-events
                                """,
                                s -> s.path("src/main/resources/application.properties")))
        );
    }

    @Test
    void otlpRetryBackoffPropertiesRenamed() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.otel.exporter.otlp.retry.max-attempts=3
                        arconia.otel.exporter.otlp.retry.backoff-config.first-backoff=2s
                        arconia.otel.exporter.otlp.retry.backoff-config.max-backoff=10s
                        arconia.otel.exporter.otlp.retry.backoff-config.multiplier=2.0
                        arconia.otel.logs.exporter.otlp.retry.backoff-config.first-backoff=3s
                        arconia.otel.metrics.exporter.otlp.retry.backoff-config.max-backoff=20s
                        arconia.otel.traces.exporter.otlp.retry.backoff-config.multiplier=3.0
                        """,
                        """
                        arconia.otel.exporter.otlp.retry.max-attempts=3
                        arconia.otel.exporter.otlp.retry.backoff.first-backoff=2s
                        arconia.otel.exporter.otlp.retry.backoff.max-backoff=10s
                        arconia.otel.exporter.otlp.retry.backoff.multiplier=2.0
                        arconia.otel.logs.exporter.otlp.retry.backoff.first-backoff=3s
                        arconia.otel.metrics.exporter.otlp.retry.backoff.max-backoff=20s
                        arconia.otel.traces.exporter.otlp.retry.backoff.multiplier=3.0
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          otel:
                            exporter:
                              otlp:
                                retry:
                                  max-attempts: 3
                                  backoff-config:
                                    first-backoff: 2s
                                    max-backoff: 10s
                        """,
                        """
                        arconia:
                          otel:
                            exporter:
                              otlp:
                                retry:
                                  max-attempts: 3
                                  backoff:
                                    first-backoff: 2s
                                    max-backoff: 10s
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    private static String buildWithArconia(String version) {
        return """
                plugins {
                    id 'java-library'
                }

                repositories {
                    mavenCentral()
                }

                dependencies {
                    implementation "io.arconia:arconia-opentelemetry-ai-semantic-conventions:%s"
                }
                """.formatted(version);
    }

}
