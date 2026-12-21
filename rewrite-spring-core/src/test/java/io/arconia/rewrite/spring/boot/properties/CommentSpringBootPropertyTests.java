package io.arconia.rewrite.spring.boot.properties;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Unit tests for {@link CommentSpringBootProperty}.
 */
class CommentSpringBootPropertyTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new CommentSpringBootProperty(
                "arconia.feature.toggle",
                "This property has been removed from this version",
                true));
    }

    @Test
    @DocumentExample
    void yamlCommentedOutWithComment() {
        rewriteRun(
                //language=yaml
                yaml(
                        """
                        arconia:
                          feature:
                            toggle: true
                            tier: platinum
                        """,
                        """
                        arconia:
                          feature:
                            # This property has been removed from this version
                            # toggle: true
                            tier: platinum
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void yamlWithComment() {
        rewriteRun(
                spec -> spec.recipe(new CommentSpringBootProperty(
                        "arconia.feature.toggle",
                        "This property has been removed from this version",
                        false)),
                //language=yaml
                yaml(
                        """
                        arconia:
                          feature:
                            toggle: true
                        """,
                        """
                        arconia:
                          feature:
                            # This property has been removed from this version
                            toggle: true
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

    @Test
    void propertyCommentedOutWithComment() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.feature.toggle=true
                        """,
                        """
                        # This property has been removed from this version
                        # arconia.feature.toggle=true
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void propertyWithComment() {
        rewriteRun(
                spec -> spec.recipe(new CommentSpringBootProperty(
                        "arconia.feature.toggle",
                        "This property has been removed from this version",
                        false)),
                //language=properties
                properties(
                        """
                        arconia.feature.toggle=true
                        """,
                        """
                        # This property has been removed from this version
                        arconia.feature.toggle=true
                        """,
                        s -> s.path("src/main/resources/application-custom.properties"))
        );
    }

    @Test
    void propertyWithCommentIsIdempotent() {
        rewriteRun(
                spec -> spec.recipe(new CommentSpringBootProperty(
                        "arconia.feature.toggle",
                        "This property has been removed from this version",
                        false)),
                //language=properties
                properties(
                        """
                        # This property has been removed from this version
                        arconia.feature.toggle=true
                        """,
                        s -> s.path("src/main/resources/application-custom.properties"))
        );
    }

    @Test
    void includeSubProperties() {
        rewriteRun(
                spec -> spec.recipe(new CommentSpringBootProperty(
                        "arconia.feature.toggle",
                        "This property has been removed from this version",
                        true,
                        true)),
                //language=properties
                properties(
                        """
                        arconia.feature.toggle=true
                        arconia.feature.toggle.name=demo
                        arconia.feature.toggle[0]=first
                        arconia.feature.toggles=other
                        """,
                        """
                        # This property has been removed from this version
                        # arconia.feature.toggle=true
                        # This property has been removed from this version
                        # arconia.feature.toggle.name=demo
                        # This property has been removed from this version
                        # arconia.feature.toggle[0]=first
                        arconia.feature.toggles=other
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        arconia:
                          feature:
                            toggle:
                              name: demo
                              size: 1
                            tier: platinum
                        """,
                        """
                        arconia:
                          feature:
                            # This property has been removed from this version
                            # toggle:
                            #   name: demo
                            #   size: 1
                            tier: platinum
                        """,
                        s -> s.path("src/main/resources/application.yml")),
                //language=yaml
                yaml(
                        """
                        arconia.feature.tier: platinum
                        arconia.feature.toggle.name: demo
                        arconia.feature.size: 1
                        """,
                        """
                        arconia.feature.tier: platinum
                        # This property has been removed from this version
                        # arconia.feature.toggle.name: demo
                        arconia.feature.size: 1
                        """,
                        s -> s.path("src/main/resources/application-flat.yml"))
        );
    }

    @Test
    void javaReferences() {
        rewriteRun(
                spec -> spec.parser(SpringJavaParser.create()),
                //language=java
                java(
                        """
                        import org.springframework.beans.factory.annotation.Value;
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;

                        @SpringBootTest(properties = { "server.port=0", "arconia.feature.toggle=true" })
                        class DemoTests {
                            @Value("${arconia.feature.toggle:false}")
                            boolean toggle;

                            @ConditionalOnProperty(prefix = "arconia.feature", name = "toggle")
                            static class Conditional {
                            }

                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add("arconia.feature.toggle", () -> true);
                            }
                        }
                        """,
                        """
                        import org.springframework.beans.factory.annotation.Value;
                        import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
                        import org.springframework.boot.test.context.SpringBootTest;
                        import org.springframework.test.context.DynamicPropertyRegistry;

                        @SpringBootTest(properties = { "server.port=0", /* This property has been removed from this version */ "arconia.feature.toggle=true" })
                        class DemoTests {
                            @Value(/* This property has been removed from this version */ "${arconia.feature.toggle:false}")
                            boolean toggle;

                            @ConditionalOnProperty(prefix = "arconia.feature", name = /* This property has been removed from this version */ "toggle")
                            static class Conditional {
                            }

                            static void properties(DynamicPropertyRegistry registry) {
                                registry.add(/* This property has been removed from this version */ "arconia.feature.toggle", () -> true);
                            }
                        }
                        """
                )
        );
    }

}
