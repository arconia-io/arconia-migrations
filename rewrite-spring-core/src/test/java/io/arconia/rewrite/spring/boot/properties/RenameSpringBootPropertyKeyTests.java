package io.arconia.rewrite.spring.boot.properties;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Unit tests for {@link RenameSpringBootPropertyKey}.
 */
class RenameSpringBootPropertyKeyTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new RenameSpringBootPropertyKey(
                "arconia.dev.profiles.test",
                "arconia.config.profiles.test",
                true, List.of(), null));
    }

    @Test
    @DocumentExample
    void yamlKey() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            profiles:
                              test: local
                        """,
                        """
                        arconia:
                          config.profiles.test: local
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void propertyKey() {
        rewriteRun(
                //language=properties
                properties(
                       """
                       arconia.dev.profiles.test=local
                       """,
                       """
                       arconia.config.profiles.test=local
                       """,
                       s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void subPropertiesLeftAsIsByDefault() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey(
                        "arconia.dev.services.floci", "arconia.dev.services.floci-aws", null, null, null)),
                //language=properties
                properties(
                        """
                        arconia.dev.services.floci=true
                        arconia.dev.services.floci.image-name=floci/floci
                        """,
                        """
                        arconia.dev.services.floci-aws=true
                        arconia.dev.services.floci.image-name=floci/floci
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void subPropertiesRenamedInProperties() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey(
                        "arconia.dev.services.floci", "arconia.dev.services.floci-aws", null, null, true)),
                //language=properties
                properties(
                        """
                        arconia.dev.services.floci.image-name=floci/floci
                        arconia.dev.services.floci.environment.FLOCI_SERVICES_UI_PORT=4501
                        arconia.dev.services.floci.resources[0].source-path=classpath:seed.sh
                        arconia.dev.services.floci-aws.port=4566
                        arconia.dev.services.flocix.enabled=true
                        spring.application.name=demo
                        """,
                        """
                        arconia.dev.services.floci-aws.image-name=floci/floci
                        arconia.dev.services.floci-aws.environment.FLOCI_SERVICES_UI_PORT=4501
                        arconia.dev.services.floci-aws.resources[0].source-path=classpath:seed.sh
                        arconia.dev.services.floci-aws.port=4566
                        arconia.dev.services.flocix.enabled=true
                        spring.application.name=demo
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void subPropertiesRenamedInYaml() {
        rewriteRun(
                spec -> spec.recipe(new RenameSpringBootPropertyKey(
                        "arconia.dev.services.floci", "arconia.dev.services.floci-aws", null, null, true)),
                //language=yaml
                yaml(
                        """
                        arconia:
                          dev:
                            services:
                              floci:
                                image-name: floci/floci
                                environment:
                                  FLOCI_SERVICES_UI_PORT: 4501
                              langfuse:
                                floci-image-name: floci/floci
                        """,
                        """
                        arconia:
                          dev:
                            services:
                              floci-aws:
                                image-name: floci/floci
                                environment:
                                  FLOCI_SERVICES_UI_PORT: 4501
                              langfuse:
                                floci-image-name: floci/floci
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

    @Test
    void yamlKeyCollision() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        arconia:
                          config:
                            profiles:
                              test: cloud
                          dev:
                            profiles:
                              test: local
                        """,
                        """
                        arconia:
                          config:
                            profiles:
                              # Review this value: 'arconia.dev.profiles.test' was set to 'local' before the two properties were merged.
                              test: cloud
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void yamlKeyCollisionWithSameValue() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        arconia:
                          config:
                            profiles:
                              test: local
                          dev:
                            profiles:
                              test: local
                        """,
                        """
                        arconia:
                          config:
                            profiles:
                              test: local
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void yamlKeyInSeparateDocuments() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        arconia.config.profiles.test: cloud
                        ---
                        arconia.dev.profiles.test: local
                        """,
                        """
                        arconia.config.profiles.test: cloud
                        ---
                        arconia.config.profiles.test: local
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void propertyKeyCollision() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.dev.profiles.test=local
                        arconia.config.profiles.test=cloud
                        server.port=8080
                        """,
                        """
                        # Review this value: 'arconia.dev.profiles.test' was set to 'local' before the two properties were merged.
                        arconia.config.profiles.test=cloud
                        server.port=8080
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void propertyKeyCollisionWithSameValue() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.config.profiles.test=local
                        arconia.dev.profiles.test=local
                        server.port=8080
                        """,
                        """
                        arconia.config.profiles.test=local
                        server.port=8080
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void propertyKeyInSeparateDocuments() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.config.profiles.test=cloud
                        #---
                        arconia.dev.profiles.test=local
                        """,
                        """
                        arconia.config.profiles.test=cloud
                        #---
                        arconia.config.profiles.test=local
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

}
