package io.arconia.rewrite.framework.arconia1;

import org.junit.jupiter.api.Test;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.java.Assertions.srcMainResources;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Tests for upgrading projects from old Arconia releases to 1.0 through all the recipes in between.
 * <p>
 * They run a single cycle, as the build plugins do in practice: the recipes that scan the sources first see the
 * original files, with the names of the old release, and a later cycle would hide the changes they miss.
 */
class UpgradeArconia_1_0_FullChainTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.framework.UpgradeArconia_1_0")
                .cycles(1)
                .expectedCyclesThatMakeChanges(1);
    }

    @Test
    void bootstrapProfilesFrom_0_10() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.config.profiles.enabled=true
                        arconia.config.profiles.development=dev,local
                        arconia.config.profiles.production=prod
                        arconia.config.profiles.test=itest
                        """,
                        """
                        # Removed. Use 'spring.profiles.active' to specify the profiles to activate in production mode.
                        # arconia.config.profiles.production=prod
                        """,
                        s -> s.path("app/src/main/resources/application.properties")),
                //language=properties
                properties(
                        null,
                        """
                        arconia.bootstrap.profiles.enabled=true
                        arconia.bootstrap.profiles.dev=dev,local
                        arconia.bootstrap.profiles.test=itest
                        """,
                        s -> s.path("app/src/main/resources/META-INF/arconia-bootstrap.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          config:
                            profiles:
                              development:
                                - dev
                                - local
                        spring:
                          application:
                            name: demo
                        """,
                        """
                        spring:
                          application:
                            name: demo
                        """,
                        s -> s.path("yaml/src/main/resources/application.yml")),
                //language=properties
                properties(
                        null,
                        """
                        arconia.bootstrap.profiles.dev=dev,local
                        """,
                        s -> s.path("yaml/src/main/resources/META-INF/arconia-bootstrap.properties"))
        );
    }

    @Test
    void bootstrapProfilesFrom_0_9() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            profiles:
                              development: dev
                              test: itest
                        spring:
                          application:
                            name: demo
                        """,
                        """
                        spring:
                          application:
                            name: demo
                        """,
                        s -> s.path("src/main/resources/application.yml")),
                //language=properties
                properties(
                        null,
                        """
                        arconia.bootstrap.profiles.dev=dev
                        arconia.bootstrap.profiles.test=itest
                        """,
                        s -> s.path("src/main/resources/META-INF/arconia-bootstrap.properties"))
        );
    }

    @Test
    void openTelemetryPropertiesFrom_0_10() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.otel.compatibility.opentelemetry=true
                        arconia.otel.instrumentation.micrometer.enabled=false
                        arconia.otel.logs.log-limits.max-number-of-attributes=64
                        arconia.otel.metrics.exemplar-filter=trace-based
                        arconia.otel.metrics.interval=10s
                        arconia.otel.traces.span-limits.max-number-of-links=3
                        """,
                        """
                        arconia.otel.compatibility.environment-variable-specification=true
                        arconia.otel.metrics.micrometer-bridge.enabled=false
                        arconia.otel.logs.limits.max-number-of-attributes=64
                        management.tracing.exemplars.include=sampled-traces
                        arconia.otel.metrics.exporter.interval=10s
                        arconia.otel.traces.limits.max-number-of-links=3
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void devServicesPropertiesFrom_0_10() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.services.postgresql.reusable=true
                        arconia.dev.services.redis.edition=community
                        arconia.dev.services.redis.community.image-name=redis:7
                        arconia.dev.services.redis.community.reusable=false
                        """,
                        """
                        # Removed. The container is not reused by default. Check the Dev Services documentation for how to keep it running across restarts.
                        # arconia.dev.services.postgresql.shared=true
                        arconia.dev.services.redis.image-name=redis:7
                        # Removed. The container is not reused by default. Check the Dev Services documentation for how to keep it running across restarts.
                        # arconia.dev.services.redis.shared=false
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void openInferenceDisabledFrom_0_17() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.observability.openinference.enabled=false
                        """,
                        """
                        arconia.observations.conventions.openinference.ai.enabled=false
                        """,
                        s -> s.path("app/src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          observability:
                            openinference:
                              enabled: false
                        """,
                        """
                        arconia:
                          observations:
                            conventions:
                              openinference:
                                ai:
                                  enabled: false
                        """,
                        s -> s.path("yaml/src/main/resources/application.yml"))
        );
    }

    @Test
    void openInferenceProjectNameFrom_0_26() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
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
                                    implementation "io.arconia:arconia-opentelemetry-spring-boot-starter:0.26.0"
                                    implementation "io.arconia:arconia-openinference-semantic-conventions:0.26.0"
                                }
                                """,
                                // The upgrade of the dependencies is covered by RenamedModulesTests.
                                spec -> spec.after(actual -> actual)),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        arconia.observations.conventions.type=openinference
                                        arconia.observations.conventions.openinference.project-name=my-app
                                        """,
                                        """
                                        arconia.observations.conventions.openinference.ai.enabled=true
                                        arconia.otel.resource.attributes.openinference.project.name=my-app
                                        management.observations.conventions=micrometer
                                        """,
                                        s -> s.path("application.properties"))))
        );
    }

    @Test
    void langSmithContentCaptureFrom_0_26() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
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
                                    implementation "io.arconia:arconia-opentelemetry-spring-boot-starter:0.26.0"
                                    implementation "io.arconia:arconia-langsmith-semantic-conventions:0.26.0"
                                }
                                """,
                                // The upgrade of the dependencies is covered by RenamedModulesTests.
                                spec -> spec.after(actual -> actual)),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        arconia.observations.conventions.type=langsmith
                                        arconia.observations.conventions.langsmith.inference.include-content=true
                                        """,
                                        """
                                        arconia.observations.conventions.opentelemetry.ai.flavor=langsmith
                                        arconia.observations.conventions.opentelemetry.ai.capture-content=span-attributes
                                        management.observations.conventions=micrometer
                                        """,
                                        s -> s.path("application.properties"))))
        );
    }

    @Test
    void openTelemetryTypesFrom_0_11() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-opentelemetry-sdk-spring-boot-autoconfigure-0.11")),
                //language=java
                java(
                        """
                        import io.arconia.opentelemetry.autoconfigure.sdk.exporter.otlp.Protocol;

                        class Demo {
                            Protocol protocol = Protocol.GRPC;
                        }
                        """,
                        """
                        import io.arconia.opentelemetry.autoconfigure.exporter.otlp.Protocol;

                        class Demo {
                            Protocol protocol = Protocol.GRPC;
                        }
                        """)
        );
    }

}
