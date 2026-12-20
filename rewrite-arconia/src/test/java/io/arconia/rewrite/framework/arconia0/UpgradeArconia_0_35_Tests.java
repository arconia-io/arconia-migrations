package io.arconia.rewrite.framework.arconia0;

import org.junit.jupiter.api.Disabled;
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

class UpgradeArconia_0_35_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.framework.UpgradeArconia_0_35");
    }

    @Test
    void langfuseDefaultCredentialConstantsReplaced() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-testcontainers-langfuse-0.34")),
                //language=java
                java(
                        """
                        import io.arconia.testcontainers.langfuse.LangfuseContainer;

                        class Demo {
                            String publicKey = LangfuseContainer.DEFAULT_PUBLIC_KEY;
                            String secretKey = LangfuseContainer.DEFAULT_SECRET_KEY;
                            String userEmail = LangfuseContainer.DEFAULT_USER_EMAIL;
                            String userPassword = LangfuseContainer.DEFAULT_USER_PASSWORD;
                        }
                        """,
                        """
                        class Demo {
                            String publicKey = "pk-lf-arconia";
                            String secretKey = "sk-lf-arconia";
                            String userEmail = "arconia@example.com";
                            String userPassword = "password";
                        }
                        """
                )
        );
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
    void devServicesSslPropertiesCommentedOut() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.services.redis.ssl.enabled=true
                        arconia.dev.services.redis.ssl.pem.keystore.certificate=classpath:certs/redis.crt
                        spring.application.name=demo
                        """,
                        """
                        # Removed. Dev Services no longer support SSL. Check the What's New page in the Arconia documentation.
                        # arconia.dev.services.redis.ssl.enabled=true
                        # Removed. Dev Services no longer support SSL. Check the What's New page in the Arconia documentation.
                        # arconia.dev.services.redis.ssl.pem.keystore.certificate=classpath:certs/redis.crt
                        spring.application.name=demo
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            services:
                              kafka:
                                port: 9092
                                ssl:
                                  enabled: true
                                  pem:
                                    keystore:
                                      certificate: "classpath:certs/kafka.crt"
                        """,
                        """
                        arconia:
                          dev:
                            services:
                              kafka:
                                port: 9092
                                # Removed. Dev Services no longer support SSL. Check the What's New page in the Arconia documentation.
                                # ssl:
                                #   enabled: true
                                #   pem:
                                #     keystore:
                                #       certificate: "classpath:certs/kafka.crt"
                        """,
                        s -> s.path("src/main/resources/application.yml")),
                //language=yaml
                yaml(
                        """
                        spring.application.name: demo
                        arconia.dev.services.mongodb.ssl.enabled: true
                        """,
                        """
                        spring.application.name: demo
                        # Removed. Dev Services no longer support SSL. Check the What's New page in the Arconia documentation.
                        # arconia.dev.services.mongodb.ssl.enabled: true
                        """,
                        s -> s.path("src/main/resources/application-dev.yml"))
        );
    }

    @Test
    void bootstrapProfilesPropertiesRenamed() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.bootstrap.profiles.enabled=true
                        arconia.dev.profiles=local
                        arconia.test.profiles=integration,slow
                        """,
                        """
                        arconia.bootstrap.profiles.enabled=true
                        arconia.bootstrap.profiles.dev=local
                        arconia.bootstrap.profiles.test=integration,slow
                        """,
                        s -> s.path("src/main/resources/META-INF/arconia-bootstrap.properties"))
        );
    }

    @Test
    void bootstrapProfilesPropertiesInIndexedFormRenamed() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.profiles[0]=local
                        arconia.dev.profiles[1]=debug
                        arconia.test.profiles[0]=integration
                        """,
                        """
                        arconia.bootstrap.profiles.dev[0]=local
                        arconia.bootstrap.profiles.dev[1]=debug
                        arconia.bootstrap.profiles.test[0]=integration
                        """,
                        s -> s.path("src/test/resources/META-INF/arconia-bootstrap.properties"))
        );
    }

    @Test
    void bootstrapProfilesPropertiesInOtherFilesLeftAsIs() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.profiles=local
                        """,
                        s -> s.path("src/main/resources/META-INF/other.properties"))
        );
    }

    @Test
    void bootstrapProfilesPropertiesFromApplicationConfigurationMovedAndRenamed() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.profiles=local
                        spring.application.name=demo
                        """,
                        """
                        spring.application.name=demo
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=properties
                properties(
                        null,
                        """
                        arconia.bootstrap.profiles.dev=local
                        """,
                        s -> s.path("src/main/resources/META-INF/arconia-bootstrap.properties"))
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

    @Test
    @Disabled("Needs arconia-dev-services-floci-aws on Maven Central: the recipe resolves the new artifact. Enable once 0.35.0 is released.")
    void flociModuleRenamed() {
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
                            implementation "io.arconia:arconia-dev-services-floci"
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
                            implementation "io.arconia:arconia-dev-services-floci-aws"
                        }
                        """
                )
        );
    }

    @Test
    @Disabled("Needs arconia-docling-document-reader on Maven Central: the recipe resolves the new artifact. Enable once 0.35.0 is released.")
    void doclingDocumentReaderModuleRenamed() {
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
                            implementation "io.arconia:arconia-ai-docling-document-reader"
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
                            implementation "io.arconia:arconia-docling-document-reader"
                        }
                        """
                )
        );
    }

    @Test
    void doclingDocumentReaderTypesMoved() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-ai-docling-document-reader-0.32")),
                //language=java
                java(
                        """
                        import io.arconia.ai.document.docling.DoclingDocumentParser;
                        import io.arconia.ai.document.docling.DoclingDocumentReader;

                        class Demo {
                            DoclingDocumentReader reader;
                            DoclingDocumentParser parser;
                        }
                        """,
                        """
                        import io.arconia.docling.document.reader.DoclingDocumentParser;
                        import io.arconia.docling.document.reader.DoclingDocumentReader;

                        class Demo {
                            DoclingDocumentReader reader;
                            DoclingDocumentParser parser;
                        }
                        """
                )
        );
    }

    @Test
    void flociTypesMoved() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion()
                        .classpathFromResources(new InMemoryExecutionContext(), "arconia-dev-services-floci-0.34")),
                //language=java
                java(
                        """
                        import io.arconia.dev.services.floci.FlociDevServicesAutoConfiguration;
                        import io.arconia.dev.services.floci.FlociDevServicesProperties;

                        class Demo {
                            Class<?> autoConfiguration = FlociDevServicesAutoConfiguration.class;
                            String prefix = FlociDevServicesProperties.CONFIG_PREFIX;
                        }
                        """,
                        """
                        import io.arconia.dev.services.floci.aws.FlociAwsDevServicesAutoConfiguration;
                        import io.arconia.dev.services.floci.aws.FlociAwsDevServicesProperties;

                        class Demo {
                            Class<?> autoConfiguration = FlociAwsDevServicesAutoConfiguration.class;
                            String prefix = FlociAwsDevServicesProperties.CONFIG_PREFIX;
                        }
                        """
                )
        );
    }

    @Test
    void flociPropertiesMoved() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.services.floci.enabled=true
                        arconia.dev.services.floci.image-name=floci/floci:2.6.0
                        arconia.dev.services.floci.environment.FLOCI_SERVICES_UI_PORT=4501
                        arconia.dev.services.floci.resources[0].source-path=classpath:seed.sh
                        arconia.dev.services.floci-aws.port=4566
                        spring.application.name=demo
                        """,
                        """
                        arconia.dev.services.floci-aws.enabled=true
                        arconia.dev.services.floci-aws.image-name=floci/floci:2.6.0
                        arconia.dev.services.floci-aws.environment.FLOCI_SERVICES_UI_PORT=4501
                        arconia.dev.services.floci-aws.resources[0].source-path=classpath:seed.sh
                        arconia.dev.services.floci-aws.port=4566
                        spring.application.name=demo
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            services:
                              floci:
                                image-name: floci/floci:2.6.0
                                environment:
                                  FLOCI_SERVICES_UI_PORT: 4501
                              langfuse:
                                floci-image-name: floci/floci:2.6.0
                        """,
                        """
                        arconia:
                          dev:
                            services:
                              floci-aws:
                                image-name: floci/floci:2.6.0
                                environment:
                                  FLOCI_SERVICES_UI_PORT: 4501
                              langfuse:
                                floci-image-name: floci/floci:2.6.0
                        """,
                        s -> s.path("src/main/resources/application.yml")),
                //language=yaml
                yaml(
                        """
                        arconia.dev.services.floci.reuse-strategy: framework
                        """,
                        """
                        arconia.dev.services.floci-aws.reuse-strategy: framework
                        """,
                        s -> s.path("src/main/resources/application-dev.yml"))
        );
    }

}
