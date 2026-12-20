package io.arconia.rewrite.spring.framework7;

import org.junit.jupiter.api.Test;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

/**
 * Unit tests for "io.arconia.rewrite.spring.framework7.UpgradeSpringFramework_7_0".
 */
class UpgradeSpringFramework_7_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.framework7.UpgradeSpringFramework_7_0")
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "spring-core-6.2", "spring-test-6.2", "spring-web-6.2", "spring-webflux-6.2",
                        "spring-webmvc-6.2", "jakarta.servlet-api", "reactive-streams"));
    }

    @Test
    void springCoreModule() {
        rewriteRun(
            //language=java
            java(
                """
                import org.springframework.aot.hint.support.FilePatternResourceHintsRegistrar;
                import org.springframework.aot.hint.MemberCategory;
                import org.springframework.lang.NonNull;
                import org.springframework.lang.Nullable;

                class Demo {
                    @NonNull
                    void test(@Nullable FilePatternResourceHintsRegistrar.Builder registrarBuilder) {
                        registrarBuilder.withClasspathLocations("location");
                        System.out.println(MemberCategory.DECLARED_FIELDS);
                        System.out.println(MemberCategory.PUBLIC_FIELDS);
                    }
                }
                """,
                """
                import org.springframework.aot.hint.support.FilePatternResourceHintsRegistrar;
                import org.jspecify.annotations.NonNull;
                import org.jspecify.annotations.Nullable;
                import org.springframework.aot.hint.MemberCategory;

                class Demo {
                    @NonNull
                    void test(@Nullable FilePatternResourceHintsRegistrar.Builder registrarBuilder) {
                        registrarBuilder.withClassPathLocations("location");
                        System.out.println(MemberCategory.ACCESS_DECLARED_FIELDS);
                        System.out.println(MemberCategory.ACCESS_PUBLIC_FIELDS);
                    }
                }
                """
            )
        );
    }

    @Test
    void springTestModule() {
        rewriteRun(
            //language=java
            java(
                """
                import org.springframework.test.web.servlet.result.StatusResultMatchers;

                class Demo {
                    void test(StatusResultMatchers matchers) {
                        matchers.isPayloadTooLarge();
                        matchers.isUnprocessableEntity();
                    }
                }
                """,
                """
                import org.springframework.test.web.servlet.result.StatusResultMatchers;

                class Demo {
                    void test(StatusResultMatchers matchers) {
                        matchers.isContentTooLarge();
                        matchers.isUnprocessableContent();
                    }
                }
                """
            )
        );
    }

    @Test
    void springWebModule() {
        rewriteRun(
            //language=java
            java(
                """
                import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
                import org.springframework.http.HttpStatus;
                import org.springframework.http.ResponseEntity;
                import org.springframework.web.client.HttpClientErrorException;
                import org.springframework.web.server.PayloadTooLargeException;

                class Demo {
                    void test(Jackson2ObjectMapperBuilder builder) {
                        var a = HttpStatus.PAYLOAD_TOO_LARGE;
                        var b = HttpStatus.UNPROCESSABLE_ENTITY;
                    }
                    void other() throws PayloadTooLargeException {
                        ResponseEntity.unprocessableEntity();
                    }
                }
                """,
                """
                import org.springframework.http.HttpStatus;
                import org.springframework.http.ResponseEntity;
                import org.springframework.web.client.HttpClientErrorException;
                import org.springframework.web.server.ContentTooLargeException;
                import tools.jackson.databind.json.JsonMapper;

                class Demo {
                    void test(JsonMapper.Builder builder) {
                        var a = HttpStatus.CONTENT_TOO_LARGE;
                        var b = HttpStatus.UNPROCESSABLE_CONTENT;
                    }
                    void other() throws ContentTooLargeException {
                        ResponseEntity.unprocessableContent();
                    }
                }
                """
            )
        );
    }

    @Test
    void springWebFluxModule() {
        rewriteRun(
            //language=java
            java(
                """
                import org.springframework.web.reactive.function.server.ServerResponse;
                import org.springframework.web.reactive.result.view.FragmentsRendering;

                class Demo {
                    void other() {
                        ServerResponse.unprocessableEntity();
                    }
                    void fragments() {
                        FragmentsRendering.with("fragment");
                        FragmentsRendering.withCollection(null);
                        FragmentsRendering.withPublisher(null);
                        FragmentsRendering.withProducer(null);
                    }
                }
                """,
                """
                import org.springframework.web.reactive.function.server.ServerResponse;
                import org.springframework.web.reactive.result.view.FragmentsRendering;

                class Demo {
                    void other() {
                        ServerResponse.unprocessableContent();
                    }
                    void fragments() {
                        FragmentsRendering.fragment("fragment");
                        FragmentsRendering.fragments(null);
                        FragmentsRendering.fragmentsPublisher(null);
                        FragmentsRendering.fragmentsProducer(null);
                    }
                }
                """
            )
        );
    }

    @Test
    void springWebMvcModule() {
        rewriteRun(
            //language=java
            java(
                """
                import jakarta.servlet.http.HttpServletRequest;
                import org.springframework.web.servlet.function.ServerResponse;
                import org.springframework.web.servlet.support.RequestContext;
                import org.springframework.web.servlet.view.FragmentsRendering;

                import java.util.List;
                import java.util.Map;

                class Demo {
                    void other() {
                        ServerResponse.unprocessableEntity();
                    }
                    void fragments() {
                        FragmentsRendering.with("fragment");
                        FragmentsRendering.with("fragment", Map.of());
                        FragmentsRendering.with(List.of());
                    }
                    static class MyRequestContext extends RequestContext {
                        public MyRequestContext(HttpServletRequest request) {
                            super(request);
                            System.out.println(RequestContext.jstlPresent);
                        }
                    }
                }
                """,
                """
                import jakarta.servlet.http.HttpServletRequest;
                import org.springframework.web.servlet.function.ServerResponse;
                import org.springframework.web.servlet.support.RequestContext;
                import org.springframework.web.servlet.view.FragmentsRendering;

                import java.util.List;
                import java.util.Map;

                class Demo {
                    void other() {
                        ServerResponse.unprocessableContent();
                    }
                    void fragments() {
                        FragmentsRendering.fragment("fragment");
                        FragmentsRendering.fragment("fragment", Map.of());
                        FragmentsRendering.fragments(List.of());
                    }
                    static class MyRequestContext extends RequestContext {
                        public MyRequestContext(HttpServletRequest request) {
                            super(request);
                            System.out.println(RequestContext.JSTL_PRESENT);
                        }
                    }
                }
                """
            )
        );
    }

    @Test
    void hibernate5Support() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "spring-orm-6.2")),
                //language=java
                java(
                        """
                        import org.springframework.orm.hibernate5.HibernateTemplate;
                        import org.springframework.orm.hibernate5.HibernateTransactionManager;
                        import org.springframework.orm.hibernate5.LocalSessionFactoryBean;

                        class Demo {
                            HibernateTemplate template = null;
                            HibernateTransactionManager transactionManager = null;
                            LocalSessionFactoryBean sessionFactory = null;
                        }
                        """,
                        """
                        /* Removed in Spring Framework 7.0 without a replacement in org.springframework.orm.jpa.hibernate. Use the Hibernate API or JPA directly. */
                        import org.springframework.orm.hibernate5.HibernateTemplate;
                        import org.springframework.orm.jpa.hibernate.HibernateTransactionManager;
                        import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean;

                        class Demo {
                            HibernateTemplate template = null;
                            HibernateTransactionManager transactionManager = null;
                            LocalSessionFactoryBean sessionFactory = null;
                        }
                        """
                )
        );
    }

    @Test
    void removedConcurrencySupport() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.core.task.AsyncListenableTaskExecutor;
                        import org.springframework.util.concurrent.ListenableFuture;
                        import org.springframework.util.concurrent.ListenableFutureCallback;

                        class Tasks {
                            AsyncListenableTaskExecutor executor = null;
                            ListenableFuture<String> future = null;
                            ListenableFutureCallback<String> callback = null;
                        }
                        """,
                        """
                        /* Removed in Spring Framework 7.0. Use AsyncTaskExecutor and its submitCompletable methods instead. */
                        import org.springframework.core.task.AsyncListenableTaskExecutor;
                        /* Removed in Spring Framework 7.0. Use java.util.concurrent.CompletableFuture instead. */
                        import org.springframework.util.concurrent.ListenableFuture;
                        /* Removed in Spring Framework 7.0. Use CompletableFuture#whenComplete instead. */
                        import org.springframework.util.concurrent.ListenableFutureCallback;

                        class Tasks {
                            AsyncListenableTaskExecutor executor = null;
                            ListenableFuture<String> future = null;
                            ListenableFutureCallback<String> callback = null;
                        }
                        """
                )
        );
    }

    @Test
    void removedWebTypes() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.http.client.ReactorNettyClientRequestFactory;
                        import org.springframework.http.client.reactive.ReactorResourceFactory;
                        import org.springframework.web.servlet.ThemeResolver;
                        import org.springframework.web.servlet.resource.WebJarsResourceResolver;
                        import org.springframework.web.util.CookieGenerator;

                        class WebConfig {
                            ReactorResourceFactory resourceFactory = null;
                            ReactorNettyClientRequestFactory requestFactory = null;
                            CookieGenerator cookieGenerator = null;
                            WebJarsResourceResolver resolver = null;
                            ThemeResolver themeResolver = null;
                        }
                        """,
                        """
                        import org.springframework.http.client.ReactorClientHttpRequestFactory;
                        import org.springframework.http.client.ReactorResourceFactory;
                        /* Removed in Spring Framework 7.0 without a replacement. Use CSS instead. */
                        import org.springframework.web.servlet.ThemeResolver;
                        /* Removed in Spring Framework 7.0. Use LiteWebJarsResourceResolver with org.webjars:webjars-locator-lite instead of webjars-locator-core. */
                        import org.springframework.web.servlet.resource.WebJarsResourceResolver;
                        /* Removed in Spring Framework 7.0. Use ResponseCookie instead. */
                        import org.springframework.web.util.CookieGenerator;

                        class WebConfig {
                            ReactorResourceFactory resourceFactory = null;
                            ReactorClientHttpRequestFactory requestFactory = null;
                            CookieGenerator cookieGenerator = null;
                            WebJarsResourceResolver resolver = null;
                            ThemeResolver themeResolver = null;
                        }
                        """
                )
        );
    }

    @Test
    void webSocketUpgradeStrategies() {
        rewriteRun(
                spec -> spec.parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "spring-websocket-6.2", "spring-core-6.2", "spring-web-6.2", "jakarta.servlet-api")),
                //language=java
                java(
                        """
                        import org.springframework.web.socket.server.standard.GlassFishRequestUpgradeStrategy;
                        import org.springframework.web.socket.server.standard.TomcatRequestUpgradeStrategy;

                        class WebSocketConfig {
                            TomcatRequestUpgradeStrategy tomcat = new TomcatRequestUpgradeStrategy();
                            GlassFishRequestUpgradeStrategy glassFish = null;
                        }
                        """,
                        """
                        /* Removed in Spring Framework 7.0. Use StandardWebSocketUpgradeStrategy, which relies on the standard Jakarta WebSocket API, instead. */
                        import org.springframework.web.socket.server.standard.GlassFishRequestUpgradeStrategy;
                        import org.springframework.web.socket.server.standard.StandardWebSocketUpgradeStrategy;

                        class WebSocketConfig {
                            StandardWebSocketUpgradeStrategy tomcat = new StandardWebSocketUpgradeStrategy();
                            GlassFishRequestUpgradeStrategy glassFish = null;
                        }
                        """
                )
        );
    }

}
