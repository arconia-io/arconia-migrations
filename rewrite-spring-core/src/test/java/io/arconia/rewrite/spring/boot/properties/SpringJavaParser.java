package io.arconia.rewrite.spring.boot.properties;

import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;

// A Java parser with the Spring annotations and types that refer to configuration properties.
final class SpringJavaParser {

    private SpringJavaParser() {
    }

    static JavaParser.Builder<?, ?> create() {
        return JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                "spring-beans-7.0", "spring-context-7.0", "spring-test-7.0",
                "spring-boot-autoconfigure-4.0", "spring-boot-test-4.0", "spring-boot-webmvc-test-4.0");
    }

}
