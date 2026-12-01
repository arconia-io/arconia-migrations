package io.arconia.rewrite.framework.opentelemetry;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.java.Assertions.srcMainResources;
import static org.openrewrite.properties.Assertions.properties;

/**
 * Tests for the recipes adapting the projects to the Arconia OpenTelemetry Spring Boot Starter
 * including the OpenTelemetry Semantic Conventions module.
 * <p>
 * The dependency versions are pinned to 0.33.0, since the recipes apply when upgrading from a
 * release whose starter doesn't include the module yet.
 */
class OpenTelemetrySemanticConventionsStarterTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources(
                        "io.arconia.rewrite.framework.opentelemetry.KeepMicrometerConventionsInArconiaOpenTelemetry",
                        "io.arconia.rewrite.framework.opentelemetry.RemoveArconiaOpenTelemetrySemanticConventionsDependency")
                .beforeRecipe(withToolingApi());
    }

    @Test
    @DocumentExample
    void keepsMicrometerConventionsWithStarterOnly() {
        rewriteRun(
                mavenProject("project",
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
                                    implementation "io.arconia:arconia-opentelemetry-spring-boot-starter:0.33.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        spring.application.name=demo
                                        """,
                                        """
                                        spring.application.name=demo
                                        management.observations.conventions=micrometer
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

    @Test
    void removesModuleAndKeepsOpenTelemetryConventions() {
        rewriteRun(
                mavenProject("project",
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
                                    implementation "io.arconia:arconia-opentelemetry-spring-boot-starter:0.33.0"
                                    implementation "io.arconia:arconia-opentelemetry-semantic-conventions:0.33.0"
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
                                    implementation "io.arconia:arconia-opentelemetry-spring-boot-starter:0.33.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        spring.application.name=demo
                                        """,
                                        """
                                        spring.application.name=demo
                                        management.observations.conventions=open-telemetry
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

    @Test
    void keepsConventionsAlreadyChosen() {
        rewriteRun(
                mavenProject("project",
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
                                    implementation "io.arconia:arconia-opentelemetry-spring-boot-starter:0.33.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        management.observations.conventions=open-telemetry
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

    @Test
    void leavesModuleWithoutStarter() {
        rewriteRun(
                mavenProject("project",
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
                                    implementation "org.springframework.boot:spring-boot-starter-opentelemetry"
                                    implementation "io.arconia:arconia-opentelemetry-semantic-conventions:0.33.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        spring.application.name=demo
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

}
