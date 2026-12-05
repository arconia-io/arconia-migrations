package io.arconia.rewrite.framework.arconia0;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

class UpgradeArconia_0_35_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.framework.UpgradeArconia_0_35");
    }

    @Test
    @DocumentExample
    void devServicesSwitchesRenamed() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.services.docling.ui-enabled=false
                        arconia.dev.services.ollama.openai-compatibility=false
                        """,
                        """
                        arconia.dev.services.docling.ui.enabled=false
                        arconia.dev.services.ollama.openai-compatibility.enabled=false
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            services:
                              docling:
                                ui-enabled: false
                              ollama:
                                openai-compatibility: false
                        """,
                        """
                        arconia:
                          dev:
                            services:
                              docling:
                                ui.enabled: false
                              ollama:
                                openai-compatibility.enabled: false
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void devServicesSwitchesAlreadyRenamedLeftAsIs() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.services.docling.ui.enabled=false
                        arconia.dev.services.ollama.openai-compatibility.enabled=false
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            services:
                              docling:
                                ui:
                                  enabled: false
                              ollama:
                                openai-compatibility:
                                  enabled: false
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void coreModuleRenamed() {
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
                            implementation "io.arconia:arconia-core-annotations"
                            implementation "io.arconia:arconia-core-bootstrap"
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
                            implementation "io.arconia:arconia-core"
                            implementation "io.arconia:arconia-core-bootstrap"
                        }
                        """
                )
        );
    }

    @Test
    void coreModuleFromBefore032KeepsItsName() {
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
                            implementation "io.arconia:arconia-core"
                        }
                        """
                )
        );
    }

}
