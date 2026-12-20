package io.arconia.rewrite.framework.bootstrap;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

/**
 * Unit tests for {@link UseBootstrapModeDetectMethod}.
 */
class UseBootstrapModeDetectMethodTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new UseBootstrapModeDetectMethod())
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "arconia-core-bootstrap-0.35"));
    }

    @Test
    @DocumentExample
    void useDetectMethod() {
        rewriteRun(
                //language=java
                java(
                        """
                        import io.arconia.core.bootstrap.BootstrapMode;

                        class Demo {
                            void run() {
                                if (BootstrapMode.isDev()) {
                                    System.out.println("dev");
                                }
                                if (!BootstrapMode.isTest()) {
                                    System.out.println("not test");
                                }
                            }
                        }
                        """,
                        """
                        import io.arconia.core.bootstrap.BootstrapMode;

                        class Demo {
                            void run() {
                                if (BootstrapMode.detect() == BootstrapMode.DEV) {
                                    System.out.println("dev");
                                }
                                if (BootstrapMode.detect() != BootstrapMode.TEST) {
                                    System.out.println("not test");
                                }
                            }
                        }
                        """
                )
        );
    }

    @Test
    void useDetectMethodWithinLargerExpressions() {
        rewriteRun(
                //language=java
                java(
                        """
                        import io.arconia.core.bootstrap.BootstrapMode;

                        class Demo {
                            boolean either = BootstrapMode.isDev() || BootstrapMode.isTest();
                            boolean negated = !(BootstrapMode.isDev() || either);
                            String message = "dev: " + BootstrapMode.isDev();
                        }
                        """,
                        """
                        import io.arconia.core.bootstrap.BootstrapMode;

                        class Demo {
                            boolean either = BootstrapMode.detect() == BootstrapMode.DEV || BootstrapMode.detect() == BootstrapMode.TEST;
                            boolean negated = !(BootstrapMode.detect() == BootstrapMode.DEV || either);
                            String message = "dev: " + (BootstrapMode.detect() == BootstrapMode.DEV);
                        }
                        """
                )
        );
    }

    @Test
    void useDetectMethodWhenStaticallyImported() {
        rewriteRun(
                //language=java
                java(
                        """
                        import static io.arconia.core.bootstrap.BootstrapMode.isDev;

                        class Demo {
                            boolean dev = isDev();
                        }
                        """,
                        """
                        import io.arconia.core.bootstrap.BootstrapMode;

                        class Demo {
                            boolean dev = BootstrapMode.detect() == BootstrapMode.DEV;
                        }
                        """
                )
        );
    }

    @Test
    void doesNotChangeUnrelatedType() {
        rewriteRun(
                //language=java
                java(
                        """
                        class Demo {
                            static class BootstrapMode {
                                static boolean isDev() {
                                    return true;
                                }
                            }

                            boolean dev = BootstrapMode.isDev();
                        }
                        """
                )
        );
    }

}
