package io.arconia.rewrite.framework.arconia1;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

class UpgradeArconia_1_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.framework.UpgradeArconia_1_0");
    }

    @Test
    @DocumentExample
    void bootstrapModeMethodsReplaced() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-core-bootstrap-0.35")),
                //language=java
                java(
                        """
                        import io.arconia.core.bootstrap.BootstrapMode;

                        class Demo {
                            boolean dev = BootstrapMode.isDev();
                            boolean notTest = !BootstrapMode.isTest();
                        }
                        """,
                        """
                        import io.arconia.core.bootstrap.BootstrapMode;

                        class Demo {
                            boolean dev = BootstrapMode.detect() == BootstrapMode.DEV;
                            boolean notTest = BootstrapMode.detect() != BootstrapMode.TEST;
                        }
                        """
                )
        );
    }

    @Test
    void oidcModuleRemoved() {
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
                            implementation "io.arconia:arconia-dev-services-keycloak"
                            implementation "io.arconia:arconia-dev-services-oidc"
                        }
                        """,
                        """
                        plugins {
                            id 'java-library'
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "io.arconia:arconia-dev-services-keycloak"
                        }
                        """
                )
        );
    }

    @Test
    void oracleXeDevServiceReplacedByOracle() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi())
                        .parser(JavaParser.fromJavaVersion()
                                .classpathFromResources(new InMemoryExecutionContext(), "arconia-dev-services-oracle-xe-0.35")),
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
                            implementation "io.arconia:arconia-dev-services-oracle-xe"
                        }
                        """,
                        """
                        plugins {
                            id 'java-library'
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "io.arconia:arconia-dev-services-oracle"
                        }
                        """),
                //language=java
                java(
                        """
                        import io.arconia.dev.services.oracle.xe.OracleXeDevServicesProperties;

                        class Demo {
                            OracleXeDevServicesProperties properties = null;
                        }
                        """,
                        """
                        import io.arconia.dev.services.oracle.OracleDevServicesProperties;

                        class Demo {
                            OracleDevServicesProperties properties = null;
                        }
                        """),
                //language=properties
                properties(
                        """
                        arconia.dev.services.oracle-xe.image-name=gvenzl/oracle-xe:21
                        arconia.dev.services.oracle-xe.port=1521
                        """,
                        """
                        # Removed. The Oracle Dev Service runs Oracle Database Free, which needs another image than Oracle XE. Use 'arconia.dev.services.oracle.image-name' to set your own.
                        # arconia.dev.services.oracle-xe.image-name=gvenzl/oracle-xe:21
                        arconia.dev.services.oracle.port=1521
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            services:
                              oracle-xe:
                                image-name: gvenzl/oracle-xe:21
                                port: 1521
                        """,
                        """
                        arconia:
                          dev:
                            services:
                              oracle:
                                # Removed. The Oracle Dev Service runs Oracle Database Free, which needs another image than Oracle XE. Use 'arconia.dev.services.oracle.image-name' to set your own.
                                # image-name: gvenzl/oracle-xe:21
                                port: 1521
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void pulsarDevServiceRemoved() {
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
                            implementation "io.arconia:arconia-dev-services-postgresql"
                            implementation "io.arconia:arconia-dev-services-pulsar"
                        }
                        """,
                        """
                        plugins {
                            id 'java-library'
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "io.arconia:arconia-dev-services-postgresql"
                        }
                        """),
                //language=properties
                properties(
                        """
                        arconia.dev.services.postgresql.port=5432
                        arconia.dev.services.pulsar.port=6650
                        """,
                        """
                        arconia.dev.services.postgresql.port=5432
                        # Removed. Arconia no longer provides a Pulsar Dev Service. Check the What's New page in the Arconia documentation.
                        # arconia.dev.services.pulsar.port=6650
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            services:
                              pulsar:
                                port: 6650
                              postgresql:
                                port: 5432
                        """,
                        """
                        arconia:
                          dev:
                            services:
                              # Removed. Arconia no longer provides a Pulsar Dev Service. Check the What's New page in the Arconia documentation.
                              # pulsar:
                              #   port: 6650
                              postgresql:
                                port: 5432
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void discoveredContainerMethodsRenamed() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-dev-services-api-0.35", "arconia-dev-services-core-0.35")),
                //language=java
                java(
                        """
                        import io.arconia.dev.services.api.config.DevServicesProperties;
                        import io.arconia.dev.services.core.registration.DiscoveredContainer;

                        class Demo {
                            String url(DiscoveredContainer container) {
                                var properties = container.properties(DevServicesProperties.class);
                                String id = container.containerInfo().getId();
                                String name = container.serviceName();
                                return "fancydb://%s:%d".formatted(container.host(), container.mappedPort(9000));
                            }
                        }
                        """,
                        """
                        import io.arconia.dev.services.api.config.DevServicesProperties;
                        import io.arconia.dev.services.core.registration.DiscoveredContainer;

                        class Demo {
                            String url(DiscoveredContainer container) {
                                var properties = container.getProperties(DevServicesProperties.class);
                                String id = container.getContainerInfo().getId();
                                String name = container.getServiceName();
                                return "fancydb://%s:%d".formatted(container.getHost(), container.getMappedPort(9000));
                            }
                        }
                        """)
        );
    }

    @Test
    void langfuseOtlpTracesUrlReplaced() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-testcontainers-langfuse-0.34", "testcontainers-2.0")),
                //language=java
                java(
                        """
                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            String url(LangfuseContainer langfuse) {
                                return langfuse.getOtlpTracesUrl();
                            }
                        }
                        """,
                        """
                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            String url(LangfuseContainer langfuse) {
                                return langfuse.getOtlpHttpUrl() + "/v1/traces";
                            }
                        }
                        """)
        );
    }

}
