package io.arconia.rewrite.spring.boot4;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.java.Assertions.srcMainJava;
import static org.openrewrite.java.Assertions.srcTestJava;

class UpgradeSpringBootModulesWebClient_4_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.boot4.MigrateWebClientModule")
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "spring-boot-3.5", "spring-boot-actuator-3.5", "spring-boot-autoconfigure-3.5",
                        "spring-boot-test-autoconfigure-3.5", "spring-web-6.2", "spring-webflux-6.2"));
    }

    @Test
    @DocumentExample
    void typeChanges() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.actuate.metrics.web.reactive.client.ObservationWebClientCustomizer;
                        import org.springframework.boot.autoconfigure.web.reactive.function.client.WebClientAutoConfiguration;
                        import org.springframework.boot.autoconfigure.web.reactive.function.client.WebClientCodecCustomizer;
                        import org.springframework.boot.autoconfigure.web.reactive.function.client.WebClientSsl;
                        import org.springframework.boot.web.reactive.function.client.WebClientCustomizer;

                        class Demo {
                            ObservationWebClientCustomizer observationWebClientCustomizer = null;
                            WebClientAutoConfiguration webClientAutoConfiguration = null;
                            WebClientCodecCustomizer webClientCodecCustomizer = null;
                            WebClientSsl webClientSsl = null;
                            WebClientCustomizer webClientCustomizer = null;
                        }
                        """,
                        """
                        import org.springframework.boot.webclient.WebClientCustomizer;
                        import org.springframework.boot.webclient.autoconfigure.WebClientAutoConfiguration;
                        import org.springframework.boot.webclient.autoconfigure.WebClientCodecCustomizer;
                        import org.springframework.boot.webclient.autoconfigure.WebClientSsl;
                        import org.springframework.boot.webclient.observation.ObservationWebClientCustomizer;

                        class Demo {
                            ObservationWebClientCustomizer observationWebClientCustomizer = null;
                            WebClientAutoConfiguration webClientAutoConfiguration = null;
                            WebClientCodecCustomizer webClientCodecCustomizer = null;
                            WebClientSsl webClientSsl = null;
                            WebClientCustomizer webClientCustomizer = null;
                        }
                        """
                )
        );
    }

    @Test
    void autoConfigureWebClientWithRestTemplate() {
        rewriteRun(
                mavenProject("demo",
                        srcMainJava(
                                //language=java
                                java(
                                        """
                                        import org.springframework.web.reactive.function.client.WebClient;

                                        class DemoClient {
                                            WebClient webClient = null;
                                        }
                                        """
                                )
                        ),
                        srcTestJava(
                                //language=java
                                java(
                                        """
                                        import org.springframework.boot.test.autoconfigure.web.client.AutoConfigureWebClient;
                                        import org.springframework.web.client.RestTemplate;

                                        @AutoConfigureWebClient
                                        class DemoTests {
                                            RestTemplate restTemplate = null;
                                        }
                                        """,
                                        """
                                        import org.springframework.boot.restclient.test.autoconfigure.AutoConfigureRestClient;
                                        import org.springframework.web.client.RestTemplate;

                                        @AutoConfigureRestClient
                                        class DemoTests {
                                            RestTemplate restTemplate = null;
                                        }
                                        """
                                )
                        )
                )
        );
    }

    @Test
    void autoConfigureWebClientWithWebClient() {
        rewriteRun(
                mavenProject("demo",
                        srcMainJava(
                                //language=java
                                java(
                                        """
                                        import org.springframework.web.reactive.function.client.WebClient;

                                        class DemoClient {
                                            WebClient webClient = null;
                                        }
                                        """
                                )
                        ),
                        srcTestJava(
                                //language=java
                                java(
                                        """
                                        import org.springframework.boot.test.autoconfigure.web.client.AutoConfigureWebClient;

                                        @AutoConfigureWebClient
                                        class DemoTests {
                                        }
                                        """,
                                        """
                                        import org.springframework.boot.webclient.test.autoconfigure.AutoConfigureWebClient;

                                        @AutoConfigureWebClient
                                        class DemoTests {
                                        }
                                        """
                                )
                        )
                )
        );
    }

    @Test
    void autoConfigureWebClientWithoutWebClient() {
        rewriteRun(
                mavenProject("demo",
                        srcTestJava(
                                //language=java
                                java(
                                        """
                                        import org.springframework.boot.test.autoconfigure.web.client.AutoConfigureWebClient;

                                        @AutoConfigureWebClient
                                        class DemoTests {
                                        }
                                        """,
                                        """
                                        import org.springframework.boot.restclient.test.autoconfigure.AutoConfigureRestClient;

                                        @AutoConfigureRestClient
                                        class DemoTests {
                                        }
                                        """
                                )
                        )
                )
        );
    }

}
