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

}
