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
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Tests for the recipes replacing the OpenInference project name property with the
 * {@code openinference.project.name} resource attribute.
 * <p>
 * The dependency versions are pinned to 0.33.0, since the recipes apply when upgrading from a
 * release that still has the property.
 */
class OpenInferenceProjectNameTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources(
                        "io.arconia.rewrite.framework.opentelemetry.MoveOpenInferenceProjectNameToResourceAttribute",
                        "io.arconia.rewrite.framework.opentelemetry.RemoveUnusedOpenInferenceProjectName")
                .beforeRecipe(withToolingApi());
    }

    @Test
    @DocumentExample
    void movesProjectNameToResourceAttributeWithStarter() {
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
                                    implementation "io.arconia:arconia-openinference-ai-semantic-conventions:0.33.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        spring.application.name=demo
                                        arconia.observations.conventions.openinference.ai.project-name=my-app
                                        """,
                                        """
                                        spring.application.name=demo
                                        arconia.otel.resource.attributes.openinference.project.name=my-app
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

    @Test
    void movesProjectNameToResourceAttributeInYaml() {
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
                                    implementation "io.arconia:arconia-openinference-ai-semantic-conventions:0.33.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=yaml
                                yaml(
                                        """
                                        arconia:
                                          observations:
                                            conventions:
                                              openinference:
                                                ai:
                                                  project-name: my-app
                                        """,
                                        """
                                        arconia:
                                          otel.resource.attributes.openinference.project.name: my-app
                                        """,
                                        s -> s.path("application.yml")
                                )
                        ))
        );
    }

    @Test
    void removesProjectNameWithoutStarter() {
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
                                    implementation "io.arconia:arconia-openinference-ai-semantic-conventions:0.33.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        spring.application.name=demo
                                        arconia.observations.conventions.openinference.ai.project-name=my-app
                                        """,
                                        """
                                        spring.application.name=demo
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

    @Test
    void leavesProjectsWithoutTheModuleUnchanged() {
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
                                        arconia.observations.conventions.openinference.ai.project-name=my-app
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

    @Test
    void movesProjectNameToResourceAttributeWithTheModuleNameBefore_0_27() {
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
                                    implementation "io.arconia:arconia-opentelemetry-spring-boot-starter:0.26.0"
                                    implementation "io.arconia:arconia-openinference-semantic-conventions:0.26.0"
                                }
                                """
                        ),
                        srcMainResources(
                                //language=properties
                                properties(
                                        """
                                        spring.application.name=demo
                                        arconia.observations.conventions.openinference.ai.project-name=my-app
                                        """,
                                        """
                                        spring.application.name=demo
                                        arconia.otel.resource.attributes.openinference.project.name=my-app
                                        """,
                                        s -> s.path("application.properties")
                                )
                        ))
        );
    }

}
