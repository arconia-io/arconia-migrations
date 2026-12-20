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
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

class UpgradeSpringBoot_4_2_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.boot4.UpgradeSpringBoot_4_2");
    }

    @Test
    @DocumentExample
    void modulithPropertiesThroughChainedUpgrades() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.modulith.republish-outstanding-events-on-restart=true
                        spring.modulith.events.staleness.check-intervall=30s
                        spring.modulith.events.staleness.resubmission=5m
                        """,
                        """
                        spring.modulith.events.republish-outstanding-events-on-restart=true
                        spring.modulith.events.staleness.check-interval=30s
                        spring.modulith.events.staleness.resubmitted=5m
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void deprecatedPropertiesFlaggedOnceThroughChainedUpgrades() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.jackson2.constructor-detector=default
                        spring.pulsar.client.service-url=pulsar://localhost:6650
                        """,
                        """
                        # Deprecated Spring Boot property. Deprecated in favor of Jackson 3
                        spring.jackson2.constructor-detector=default
                        # Deprecated Spring Boot property. module deprecated in favor of pulsar-spring
                        spring.pulsar.client.service-url=pulsar://localhost:6650
                        """,
                        s -> s.path("src/main/resources/application-deprecated.properties")),
                //language=yaml
                yaml(
                        """
                        spring:
                          jackson2:
                            constructor-detector: default
                        """,
                        """
                        spring:
                          jackson2:
                            # Deprecated Spring Boot property. Deprecated in favor of Jackson 3
                            constructor-detector: default
                        """,
                        s -> s.path("src/main/resources/application.yml"))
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
                                    .as("springdoc-openapi upgraded to 3.3.x")
                                    .containsPattern("org\\.springdoc:springdoc-openapi-bom:3\\.3\\.\\d+")
                                    .containsPattern("org\\.springdoc:springdoc-openapi-starter-webmvc-api:3\\.3\\.\\d+");
                            return actual;
                        })
                )
        );
    }

    @Test
    void jobrunr() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi())
                        .parser(JavaParser.fromJavaVersion()
                                .classpathFromResources(new InMemoryExecutionContext(), "jobrunr-8.8")),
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
                            implementation "org.jobrunr:jobrunr-spring-boot-4-starter:8.8.2"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("JobRunr upgraded to 9.x")
                                    .containsPattern("org\\.jobrunr:jobrunr-spring-boot-4-starter:9\\.\\d+\\.\\d+");
                            return actual;
                        })
                ),
                //language=java
                java(
                        """
                        import org.jobrunr.configuration.JobRunr;
                        import org.jobrunr.configuration.JobRunrMicroMeterIntegration;
                        import org.jobrunr.scheduling.JobBuilder;
                        import org.jobrunr.scheduling.RecurringJobBuilder;

                        class Jobs {
                            void configure(JobRunrMicroMeterIntegration metrics) {
                                JobRunr.configure().useMicroMeter(metrics);
                            }

                            JobBuilder job() {
                                return JobBuilder.aJob().withDetails(() -> System.out.println("job"));
                            }

                            RecurringJobBuilder recurringJob() {
                                return RecurringJobBuilder.aRecurringJob().withDetails(() -> System.out.println("job"));
                            }
                        }
                        """,
                        """
                        import org.jobrunr.configuration.JobRunr;
                        import org.jobrunr.configuration.JobRunrMicroMeterIntegration;
                        import org.jobrunr.scheduling.JobBuilder;
                        import org.jobrunr.scheduling.RecurringJobBuilder;

                        class Jobs {
                            void configure(JobRunrMicroMeterIntegration metrics) {
                                JobRunr.configure().useMetrics(metrics);
                            }

                            JobBuilder job() {
                                return JobBuilder.aJob().withJobLambda(() -> System.out.println("job"));
                            }

                            RecurringJobBuilder recurringJob() {
                                return RecurringJobBuilder.aRecurringJob().withJobLambda(() -> System.out.println("job"));
                            }
                        }
                        """
                )
        );
    }

}
