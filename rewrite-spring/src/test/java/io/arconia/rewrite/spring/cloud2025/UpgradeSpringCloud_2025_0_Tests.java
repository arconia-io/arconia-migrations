package io.arconia.rewrite.spring.cloud2025;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.assertj.core.api.Assertions.assertThat;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.maven.Assertions.pomXml;
import static org.openrewrite.properties.Assertions.properties;

class UpgradeSpringCloud_2025_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.cloud2025.UpgradeSpringCloud_2025_0");
    }

    @Test
    @DocumentExample
    void gatewayDependencyChanges() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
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
                            implementation "org.springframework.cloud:spring-cloud-gateway-server"
                            implementation "org.springframework.cloud:spring-cloud-gateway-server-mvc"
                            implementation "org.springframework.cloud:spring-cloud-starter-gateway"
                            implementation "org.springframework.cloud:spring-cloud-starter-gateway-mvc"
                            implementation "org.springframework.cloud:spring-cloud-gateway-mvc"
                            implementation "org.springframework.cloud:spring-cloud-gateway-webflux"
                        }
                        """,
                        """
                        plugins {
                            id "java-library"
                        }

                        repositories {
                            mavenCentral()
                        }

                        dependencies {
                            implementation "org.springframework.cloud:spring-cloud-gateway-server-webflux"
                            implementation "org.springframework.cloud:spring-cloud-gateway-server-webmvc"
                            implementation "org.springframework.cloud:spring-cloud-starter-gateway-server-webflux"
                            implementation "org.springframework.cloud:spring-cloud-starter-gateway-server-webmvc"
                            implementation "org.springframework.cloud:spring-cloud-gateway-proxyexchange-webmvc"
                            implementation "org.springframework.cloud:spring-cloud-gateway-proxyexchange-webflux"
                        }
                        """
                )
        );
    }

    @Test
    void gatewayEndpointAccessEnabled() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        management.endpoint.gateway.enabled=true
                        """,
                        """
                        management.endpoint.gateway.access=unrestricted
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void gatewayEndpointAccessDisabled() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        management.endpoint.gateway.enabled=false
                        """,
                        """
                        management.endpoint.gateway.access=none
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void gatewayServerPropertyRename() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.cloud.gateway.default-filters=AddRequestHeader=X-Request-Foo, Bar
                        """,
                        """
                        spring.cloud.gateway.server.webflux.default-filters=AddRequestHeader=X-Request-Foo, Bar
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void gatewayStarterWithExplicitVersion() {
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
                            implementation "org.springframework.cloud:spring-cloud-starter-gateway:4.2.4"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("starter renamed and upgraded")
                                    .containsPattern("org\\.springframework\\.cloud:spring-cloud-starter-gateway-server-webflux:4\\.3\\.\\d+");
                            return actual;
                        })
                )
        );
    }

    @Test
    void gatewayProxyPropertiesWithWebMvc() {
        rewriteRun(
                mavenProject("demo",
                    //language=xml
                    pomXml(
                            """
                            <project>
                                <modelVersion>4.0.0</modelVersion>
                                <groupId>com.example</groupId>
                                <artifactId>demo</artifactId>
                                <version>1.0.0</version>
                                <dependencies>
                                    <dependency>
                                        <groupId>org.springframework.cloud</groupId>
                                        <artifactId>spring-cloud-gateway-mvc</artifactId>
                                        <version>4.2.4</version>
                                    </dependency>
                                </dependencies>
                            </project>
                            """,
                            spec -> spec.after(actual -> actual)),
                    //language=properties
                    properties(
                            """
                            spring.cloud.gateway.proxy.sensitive=cookie
                            spring.cloud.gateway.proxy.headers.X-Demo=demo
                            """,
                            """
                            spring.cloud.gateway.proxy-exchange.webmvc.sensitive=cookie
                            spring.cloud.gateway.proxy-exchange.webmvc.headers.X-Demo=demo
                            """,
                            s -> s.path("src/main/resources/application.properties")))
        );
    }

    @Test
    void gatewayProxyPropertiesWithWebFlux() {
        rewriteRun(
                mavenProject("demo",
                    //language=xml
                    pomXml(
                            """
                            <project>
                                <modelVersion>4.0.0</modelVersion>
                                <groupId>com.example</groupId>
                                <artifactId>demo</artifactId>
                                <version>1.0.0</version>
                                <dependencies>
                                    <dependency>
                                        <groupId>org.springframework.cloud</groupId>
                                        <artifactId>spring-cloud-gateway-webflux</artifactId>
                                        <version>4.2.4</version>
                                    </dependency>
                                </dependencies>
                            </project>
                            """,
                            spec -> spec.after(actual -> actual)),
                    //language=properties
                    properties(
                            """
                            spring.cloud.gateway.proxy.sensitive=cookie
                            spring.cloud.gateway.proxy.headers.X-Demo=demo
                            """,
                            """
                            spring.cloud.gateway.proxy-exchange.webflux.sensitive=cookie
                            spring.cloud.gateway.proxy-exchange.webflux.headers.X-Demo=demo
                            """,
                            s -> s.path("src/main/resources/application.properties")))
        );
    }

    @Test
    void gatewayProxyPropertiesWithoutProxyExchange() {
        rewriteRun(
                mavenProject("demo",
                    //language=xml
                    pomXml(
                            """
                            <project>
                                <modelVersion>4.0.0</modelVersion>
                                <groupId>com.example</groupId>
                                <artifactId>demo</artifactId>
                                <version>1.0.0</version>
                                <dependencies>
                                    <dependency>
                                        <groupId>org.springframework.cloud</groupId>
                                        <artifactId>spring-cloud-starter-gateway</artifactId>
                                        <version>4.2.4</version>
                                    </dependency>
                                </dependencies>
                            </project>
                            """,
                            spec -> spec.after(actual -> actual)),
                    //language=properties
                    properties(
                            """
                            spring.cloud.gateway.proxy.sensitive=cookie
                            spring.cloud.gateway.proxy.headers.X-Demo=demo
                            """,
                            s -> s.path("src/main/resources/application.properties")))
        );
    }

}
