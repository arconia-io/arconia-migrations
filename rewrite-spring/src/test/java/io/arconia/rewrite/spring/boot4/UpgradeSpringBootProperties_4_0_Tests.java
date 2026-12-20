package io.arconia.rewrite.spring.boot4;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

class UpgradeSpringBootProperties_4_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.boot4.UpgradeSpringBootProperties_4_0");
    }

    @Test
    @DocumentExample
    void shouldRenameProperties() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        management.endpoints.enabled-by-default=true
                        spring.flyway.oracle-sqlplus=true
                        """,
                        """
                        management.endpoints.access.default=unrestricted
                        spring.flyway.oracle.sqlplus=true
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void rabbitMaxAttempts() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.rabbitmq.listener.direct.retry.max-attempts=5
                        spring.rabbitmq.listener.simple.retry.maxAttempts=1
                        spring.rabbitmq.template.retry.max-attempts=${RETRIES:3}
                        """,
                        """
                        spring.rabbitmq.listener.direct.retry.max-retries=4
                        spring.rabbitmq.listener.simple.retry.max-retries=0
                        # Review this value: 'max-retries' doesn't count the first call, so it must be one less than 'spring.rabbitmq.template.retry.max-attempts'.
                        spring.rabbitmq.template.retry.max-retries=${RETRIES:3}
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        spring:
                          rabbitmq:
                            listener:
                              simple:
                                retry:
                                  enabled: true
                                  max-attempts: 5
                            template:
                              retry:
                                max-attempts: ${RETRIES}
                        """,
                        """
                        spring:
                          rabbitmq:
                            listener:
                              simple:
                                retry:
                                  enabled: true
                                  max-retries: 4
                            template:
                              retry:
                                # Review this value: 'max-retries' doesn't count the first call, so it must be one less than 'spring.rabbitmq.template.retry.max-attempts'.
                                max-retries: ${RETRIES}
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void httpClients() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.http.client.connect-timeout=2s
                        spring.http.client.read-timeout=5s
                        spring.http.reactiveclient.connect-timeout=2s
                        spring.http.reactiveclient.read-timeout=10s
                        """,
                        """
                        spring.http.clients.connect-timeout=2s
                        # Review this value: 'spring.http.reactiveclient.read-timeout' was set to '10s' before the two properties were merged.
                        spring.http.clients.read-timeout=5s
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=properties
                properties(
                        """
                        spring.http.reactiveclient.read-timeout=10s
                        """,
                        """
                        spring.http.clients.read-timeout=10s
                        """,
                        s -> s.path("src/main/resources/application-reactive.properties")),
                //language=yaml
                yaml(
                        """
                        spring:
                          http:
                            client:
                              connect-timeout: 2s
                              read-timeout: 5s
                            reactiveclient:
                              connect-timeout: 2s
                              read-timeout: 10s
                        """,
                        """
                        spring:
                          http:
                            clients.connect-timeout: 2s
                            # Review this value: 'spring.http.reactiveclient.read-timeout' was set to '10s' before the two properties were merged.
                            clients.read-timeout: 5s
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

}
