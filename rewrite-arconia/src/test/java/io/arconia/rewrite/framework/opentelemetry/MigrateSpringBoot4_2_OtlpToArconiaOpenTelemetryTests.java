package io.arconia.rewrite.framework.opentelemetry;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Tests for {@code MigrateSpringBoot4_2_OtlpToArconiaOpenTelemetry}.
 * <p>
 * The configuration files here belong to no build, so the migration keeps the Micrometer conventions,
 * as for an application without the Arconia OpenTelemetry Semantic Conventions module. The conventions
 * handling is covered in {@link KeepConventionsFromSpringBootOtlpTests}.
 */
class MigrateSpringBoot4_2_OtlpToArconiaOpenTelemetryTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.framework.opentelemetry.MigrateSpringBoot4_2_OtlpToArconiaOpenTelemetry");
    }

    @Test
    @DocumentExample
    void renameCommonOtlpProperties() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        management.opentelemetry.otlp.endpoint=http://collector:4318
                        management.opentelemetry.otlp.headers=Authorization=Bearer token
                        management.opentelemetry.otlp.compression=gzip
                        """,
                        """
                        arconia.otel.exporter.otlp.endpoint=http://collector:4318
                        arconia.otel.exporter.otlp.headers=Authorization=Bearer token
                        arconia.otel.exporter.otlp.compression=gzip
                        management.observations.conventions=micrometer
                        """,
                        s -> s.path("src/main/resources/application.properties")
                )
        );
    }

    @Test
    void renameCommonOtlpYamlProperties() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        management:
                          opentelemetry:
                            otlp:
                              endpoint: http://collector:4318
                              compression: none
                        """,
                        """
                        arconia.otel.exporter.otlp.endpoint: http://collector:4318
                        arconia.otel.exporter.otlp.compression: none
                        management:
                          observations:
                            conventions: micrometer
                        """,
                        s -> s.path("src/main/resources/application.yml")
                )
        );
    }

    @Test
    void keepsConventionsAlreadyChosen() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        management.opentelemetry.otlp.endpoint=http://collector:4318
                        management.observations.conventions=open-telemetry
                        """,
                        """
                        arconia.otel.exporter.otlp.endpoint=http://collector:4318
                        management.observations.conventions=open-telemetry
                        """,
                        s -> s.path("src/main/resources/application.properties")
                )
        );
    }

    @Test
    void includesSpringBoot4_1Migration() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        management.opentelemetry.enabled=false
                        management.observations.conventions=micrometer
                        """,
                        """
                        arconia.otel.enabled=false
                        management.observations.conventions=micrometer
                        """,
                        s -> s.path("src/main/resources/application.properties")
                )
        );
    }

}
