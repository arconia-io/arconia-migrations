package io.arconia.rewrite.spring.boot.properties;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Unit tests for {@link MigrateSpringBootMaxAttemptsProperty}.
 */
class MigrateSpringBootMaxAttemptsPropertyTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new MigrateSpringBootMaxAttemptsProperty(
                "demo.retry.max-attempts",
                "demo.retry.max-retries",
                true, List.of()));
    }

    @Test
    @DocumentExample
    void yamlNumber() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        demo:
                          retry:
                            max-attempts: 5
                        """,
                        """
                        demo:
                          retry:
                            max-retries: 4
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void yamlPlaceholderInFlatKey() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        demo.retry.max-attempts: ${RETRIES}
                        """,
                        """
                        # Review this value: 'max-retries' doesn't count the first call, so it must be one less than 'demo.retry.max-attempts'.
                        demo.retry.max-retries: ${RETRIES}
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void propertyNumber() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        server.port=8080
                        demo.retry.maxAttempts=1
                        """,
                        """
                        server.port=8080
                        demo.retry.max-retries=0
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void propertyPlaceholder() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        server.port=8080
                        demo.retry.max-attempts=${RETRIES}
                        """,
                        """
                        server.port=8080
                        # Review this value: 'max-retries' doesn't count the first call, so it must be one less than 'demo.retry.max-attempts'.
                        demo.retry.max-retries=${RETRIES}
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void otherFilesAreNotChanged() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        demo.retry.max-attempts=5
                        """,
                        s -> s.path("src/main/resources/messages.properties"))
        );
    }

}
