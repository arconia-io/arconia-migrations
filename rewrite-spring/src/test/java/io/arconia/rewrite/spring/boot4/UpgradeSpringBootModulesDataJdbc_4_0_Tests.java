package io.arconia.rewrite.spring.boot4;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.java;

class UpgradeSpringBootModulesDataJdbc_4_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.boot4.MigrateDataJdbcModule")
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "spring-boot-autoconfigure-3.5", "spring-boot-test-autoconfigure-3.5"));
    }

    @Test
    @DocumentExample
    void typeChanges() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.test.autoconfigure.data.jdbc.AutoConfigureDataJdbc;
                        import org.springframework.boot.test.autoconfigure.data.jdbc.DataJdbcTest;

                        class Demo {
                            AutoConfigureDataJdbc autoConfigureDataJdbc = null;
                            DataJdbcTest dataJdbcTest = null;
                        }
                        """,
                        """
                        import org.springframework.boot.data.jdbc.test.autoconfigure.AutoConfigureDataJdbc;
                        import org.springframework.boot.data.jdbc.test.autoconfigure.DataJdbcTest;

                        class Demo {
                            AutoConfigureDataJdbc autoConfigureDataJdbc = null;
                            DataJdbcTest dataJdbcTest = null;
                        }
                        """
                )
        );
    }

    @Test
    void autoConfigurationTypeChanges() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.boot.autoconfigure.data.jdbc.JdbcDataProperties;
                        import org.springframework.boot.autoconfigure.data.jdbc.JdbcDatabaseDialect;
                        import org.springframework.boot.autoconfigure.data.jdbc.JdbcRepositoriesAutoConfiguration;

                        class Demo {
                            JdbcDataProperties properties = null;
                            JdbcDatabaseDialect dialect = null;
                            JdbcRepositoriesAutoConfiguration autoConfiguration = null;
                        }
                        """,
                        """
                        import org.springframework.boot.data.jdbc.autoconfigure.DataJdbcDatabaseDialect;
                        import org.springframework.boot.data.jdbc.autoconfigure.DataJdbcProperties;
                        import org.springframework.boot.data.jdbc.autoconfigure.DataJdbcRepositoriesAutoConfiguration;

                        class Demo {
                            DataJdbcProperties properties = null;
                            DataJdbcDatabaseDialect dialect = null;
                            DataJdbcRepositoriesAutoConfiguration autoConfiguration = null;
                        }
                        """
                )
        );
    }

}
