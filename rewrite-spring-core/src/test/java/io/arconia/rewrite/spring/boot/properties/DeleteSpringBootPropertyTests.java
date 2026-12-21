package io.arconia.rewrite.spring.boot.properties;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;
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

    @Test
    void javaTestPropertiesAndDynamicProperties() {
        rewriteRun(
                spec -> spec.parser(SpringJavaParser.create()),
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.DynamicPropertySource;

                        @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
                                properties = { "server.port=0", "arconia.modes.name=dev" })
                        class DemoTests {
                            @DynamicPropertySource
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("arconia.modes.name", () -> "dev");
                                registry.add("server.port", () -> 0);
                            }
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.DynamicPropertySource;

                        @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
                                properties = { "server.port=0" })
                        class DemoTests {
                            @DynamicPropertySource
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("server.port", () -> 0);
                            }
                        }
                        """
                )
        );
    }

    @Test
    void javaTestPropertyAttributeRemovedWhenEmpty() {
        rewriteRun(
                spec -> spec.parser(SpringJavaParser.create()),
                //language=java
                java(
                        """
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.TestPropertySource;

                        @SpringBootTest(properties = "arconia.modes.name=dev", webEnvironment = SpringBootTest.WebEnvironment.MOCK)
                        @TestPropertySource(properties = { "arconia.modes.name=dev" })
                        class DemoTests {
                        }
                        """,
                        """
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.TestPropertySource;

                        @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
                        @TestPropertySource
                        class DemoTests {
                        }
                        """
                )
        );
    }

    @Test
    void javaOnlyWithValue() {
        rewriteRun(
                spec -> spec.recipe(new DeleteSpringBootProperty("arconia.modes.name", true, List.of(), "dev"))
                        .parser(SpringJavaParser.create()),
                //language=java
                java(
                        """
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.TestPropertySource;

                        @TestPropertySource(properties = \"""
                                arconia.modes.name=dev
                                server.port=0
                                \""")
                        class DevTests {
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("arconia.modes.name", () -> "dev");
                            }
                        }
                        """,
                        """
                        import org.springframework.test.context.DynamicPropertyRegistry;
                        import org.springframework.test.context.TestPropertySource;

                        @TestPropertySource(properties = \"""
                                server.port=0
                                \""")
                        class DevTests {
                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("arconia.modes.name", () -> "dev");
                            }
                        }
                        """
                ),
                //language=java
                java(
                        """
                        import org.springframework.test.context.TestPropertySource;

                        @TestPropertySource(properties = "arconia.modes.name=prod")
                        class ProdTests {
                        }
                        """
                )
        );
    }

}
