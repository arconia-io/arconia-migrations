package io.arconia.rewrite.spring.trait;

import org.junit.jupiter.api.Test;
import org.openrewrite.ExecutionContext;
import org.openrewrite.marker.SearchResult;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.test.RewriteTest.toRecipe;

/**
 * Unit tests for {@link InjectionPoint}.
 */
class InjectionPointTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(toRecipe(() -> new InjectionPoint.Matcher()
                .<ExecutionContext>asVisitor((injectionPoint, ctx) -> SearchResult.found(injectionPoint.getTree()))));
    }

    @Test
    void uninitializedFieldsAndParameters() {
        rewriteRun(
                //language=java
                java(
                        """
                        class Demo {
                            private String injected;
                            private final Integer assigned;

                            Demo(Integer assigned) {
                                this.assigned = assigned;
                            }

                            void setInjected(String injected) {
                                this.injected = injected;
                            }
                        }
                        """,
                        """
                        class Demo {
                            /*~~>*/private String injected;
                            /*~~>*/private final Integer assigned;

                            Demo(/*~~>*/Integer assigned) {
                                this.assigned = assigned;
                            }

                            void setInjected(/*~~>*/String injected) {
                                this.injected = injected;
                            }
                        }
                        """
                )
        );
    }

    @Test
    void variablesTheClassAssignsItself() {
        rewriteRun(
                //language=java
                java(
                        """
                        import java.util.function.Function;

                        class Demo {
                            private String field = "value";
                            private static final Integer CONSTANT = 42;

                            void run() {
                                String local;
                                String initialized = "value";
                                Function<String, String> function = (String value) -> value;
                                for (String item : new String[0]) {
                                }
                            }
                        }
                        """
                )
        );
    }

    @Test
    void nestedClasses() {
        rewriteRun(
                //language=java
                java(
                        """
                        class Demo {
                            class Inner {
                                String injected;
                            }
                        }
                        """,
                        """
                        class Demo {
                            class Inner {
                                /*~~>*/String injected;
                            }
                        }
                        """
                )
        );
    }

    @Test
    void ofGivenType() {
        rewriteRun(
                spec -> spec.recipe(toRecipe(() -> new InjectionPoint.Matcher("java.lang.Integer")
                        .<ExecutionContext>asVisitor((injectionPoint, ctx) -> SearchResult.found(injectionPoint.getTree())))),
                //language=java
                java(
                        """
                        class Demo {
                            String text;
                            Integer number;

                            void run(String text, Integer number) {
                            }
                        }
                        """,
                        """
                        class Demo {
                            String text;
                            /*~~>*/Integer number;

                            void run(String text, /*~~>*/Integer number) {
                            }
                        }
                        """
                )
        );
    }

}
