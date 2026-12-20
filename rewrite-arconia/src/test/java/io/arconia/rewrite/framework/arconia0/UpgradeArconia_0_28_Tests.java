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
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

class UpgradeArconia_0_28_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.framework.UpgradeArconia_0_28")
            .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext()));
    }

    @Test
    @DocumentExample
    void dependencyChanges() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                //language=groovy
                buildGradle(
                        """
                        plugins {
                            id "java-library"
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "io.arconia:arconia-kubernetes-service-binding"
                        }
                        """,
                        """
                        plugins {
                            id "java-library"
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "org.springframework.cloud:spring-cloud-bindings:2.0.4"
                        }
                        """
                )
        );
    }

    @Test
    void valkeyDevServiceReplacedByRedis() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi())
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "arconia-dev-services-valkey-0.27")),
                //language=groovy
                buildGradle(
                        """
                        plugins {
                            id "java-library"
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "io.arconia:arconia-dev-services-valkey"
                        }
                        """,
                        """
                        plugins {
                            id "java-library"
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "io.arconia:arconia-dev-services-redis"
                        }
                        """),
                //language=java
                java(
                        """
                        import io.arconia.dev.services.valkey.ValkeyDevServicesProperties;

                        class Demo {
                            ValkeyDevServicesProperties properties = null;
                        }
                        """,
                        """
                        import io.arconia.dev.services.redis.RedisDevServicesProperties;

                        class Demo {
                            RedisDevServicesProperties properties = null;
                        }
                        """),
                //language=properties
                properties(
                        """
                        arconia.dev.services.valkey.image-name=ghcr.io/valkey-io/valkey:9.1
                        arconia.dev.services.valkey.port=6379
                        """,
                        """
                        arconia.dev.services.redis.image-name=ghcr.io/valkey-io/valkey:9.1
                        arconia.dev.services.redis.port=6379
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

}
