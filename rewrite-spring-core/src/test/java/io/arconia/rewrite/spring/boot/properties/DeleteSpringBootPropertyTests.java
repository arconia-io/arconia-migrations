package io.arconia.rewrite.spring.boot.properties;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Unit tests for {@link DeleteSpringBootProperty}.
 */
class DeleteSpringBootPropertyTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new DeleteSpringBootProperty(
                "arconia.modes.name",
                true, List.of()));
    }

    @Test
    @DocumentExample
    void deleteYaml() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        arconia:
                          modes:
                            name: fantasy
                        """,
                        """
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void deleteProperty() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.modes.name=fantasy
                        """,
                        """
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void deleteYamlWithValue() {
        rewriteRun(
                spec -> spec.recipe(new DeleteSpringBootProperty("arconia.modes.name", true, List.of(), "fantasy")),
                //language=yaml
                yaml(
                        """
                        arconia.modes.name: fantasy
                        server.port: 8080
                        ---
                        arconia.modes.name: scifi
                        """,
                        """
                        server.port: 8080
                        ---
                        arconia.modes.name: scifi
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void deletePropertyWithValue() {
        rewriteRun(
                spec -> spec.recipe(new DeleteSpringBootProperty("arconia.modes.name", true, List.of(), "fantasy")),
                //language=properties
                properties(
                        """
                        arconia.modes.name=fantasy
                        server.port=8080
                        #---
                        arconia.modes.name=scifi
                        """,
                        """
                        server.port=8080
                        #---
                        arconia.modes.name=scifi
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

}
