package io.arconia.rewrite.framework;

import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openrewrite.ExecutionContext;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.maven.MavenExecutionContextView;
import org.openrewrite.maven.cache.InMemoryMavenPomCache;
import org.openrewrite.maven.cache.MavenPomCache;
import org.openrewrite.test.RewriteTest;
import org.openrewrite.test.SourceSpecs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.maven.Assertions.pomXml;

/**
 * Tests for the renamed modules, in builds declaring the version of each module and in builds importing the BOM.
 * <p>
 * Each rename runs with the release introducing it as the target, and some of them run through the whole chain of
 * recipes up to 1.0. A single cycle must be enough, as in practice.
 */
class RenamedModulesTests implements RewriteTest {

    // Shared by all the tests to limit the requests to Maven Central.
    private static final MavenPomCache POM_CACHE = new InMemoryMavenPomCache();

    @ParameterizedTest
    @CsvSource(textBlock = """
            # Recipe, from,   old module,                                                      new module,                                    target
            0_14,     0.13.0, arconia-multitenancy-spring-boot-autoconfigure,                  arconia-multitenancy-core,                     0\\.14\\.\\d+
            0_14,     0.13.0, arconia-opentelemetry-sdk-spring-boot-autoconfigure,             arconia-opentelemetry,                         0\\.14\\.\\d+
            0_14,     0.13.0, arconia-opentelemetry-instrumentation-spring-boot-autoconfigure, arconia-opentelemetry-spring-boot-starter,     0\\.14\\.\\d+
            0_14,     0.13.0, arconia-spring-boot-autoconfigure,                               arconia-spring-boot,                           0\\.14\\.\\d+
            0_27,     0.26.0, arconia-langsmith-semantic-conventions,                          arconia-opentelemetry-ai-semantic-conventions, 0\\.27\\.\\d+
            0_27,     0.26.0, arconia-openinference-semantic-conventions,                      arconia-openinference-ai-semantic-conventions, 0\\.27\\.\\d+
            0_28,     0.27.1, arconia-dev-services-valkey,                                     arconia-dev-services-redis,                    0\\.28\\.\\d+
            0_32,     0.31.0, arconia-spring-boot,                                             arconia-core-bootstrap,                        0\\.32\\.\\d+
            0_34,     0.33.0, arconia-observation,                                             arconia-ai-semantic-conventions,               0\\.34\\.\\d+
            0_35,     0.34.0, arconia-core-annotations,                                        arconia-core,                                  0\\.35\\.\\d+
            0_35,     0.34.0, arconia-dev-services-floci,                                      arconia-dev-services-floci-aws,                0\\.35\\.\\d+
            0_35,     0.34.0, arconia-ai-docling-document-reader,                              arconia-docling-document-reader,               0\\.35\\.\\d+
            # The target is the last release before 1.0, or 1.0 itself once it's available from Maven Central.
            1_0,      0.13.0, arconia-spring-boot-autoconfigure,                               arconia-core-bootstrap,                        (0\\.35|1\\.0)\\.\\d+
            1_0,      0.26.0, arconia-openinference-semantic-conventions,                      arconia-openinference-ai-semantic-conventions, (0\\.35|1\\.0)\\.\\d+
            1_0,      0.34.0, arconia-dev-services-floci,                                      arconia-dev-services-floci-aws,                (0\\.35|1\\.0)\\.\\d+
            """)
    void renamedModuleReachesTheTargetVersion(String recipe, String version, String oldModule, String newModule, String targetVersion) {
        ExecutionContext ctx = new InMemoryExecutionContext();
        MavenExecutionContextView.view(ctx).setPomCache(POM_CACHE);
        rewriteRun(
                spec -> spec.recipeFromResources("io.arconia.rewrite.framework.UpgradeArconia_" + recipe)
                        .cycles(1)
                        .expectedCyclesThatMakeChanges(1)
                        .executionContext(ctx)
                        .beforeRecipe(withToolingApi()),
                mavenProject("maven-versions", mavenBuild(version, oldModule, newModule, targetVersion)),
                mavenProject("maven-bom", mavenBuildWithBom(version, oldModule, newModule, targetVersion)),
                mavenProject("gradle-versions", gradleBuild(version, oldModule, newModule, targetVersion)),
                mavenProject("gradle-bom", gradleBuildWithBom(version, oldModule, newModule, targetVersion))
        );
    }

    private static SourceSpecs mavenBuild(String version, String oldModule, String newModule, String targetVersion) {
        return pomXml(pom("", dependency(oldModule, version) + dependency("arconia-dev-services-postgresql", version)),
                spec -> spec.after(actual -> {
                    assertThat(actual).contains("<artifactId>%s</artifactId>".formatted(newModule))
                            .doesNotContain("<artifactId>%s</artifactId>".formatted(oldModule));
                    assertThat(versions(actual, "<version>(0\\..+|1\\..+)</version>")).hasSizeGreaterThan(1)
                            .allSatisfy(value -> assertThat(value).matches(targetVersion));
                    return actual;
                }));
    }

    private static SourceSpecs mavenBuildWithBom(String version, String oldModule, String newModule, String targetVersion) {
        return pomXml(pom("""
                    <dependencyManagement>
                        <dependencies>
                            <dependency>
                                <groupId>io.arconia</groupId>
                                <artifactId>arconia-bom</artifactId>
                                <version>%s</version>
                                <type>pom</type>
                                <scope>import</scope>
                            </dependency>
                        </dependencies>
                    </dependencyManagement>
                """.formatted(version), dependency(oldModule, null) + dependency("arconia-dev-services-postgresql", null)),
                spec -> spec.after(actual -> {
                    assertThat(actual).contains("<artifactId>%s</artifactId>".formatted(newModule))
                            .doesNotContain("<artifactId>%s</artifactId>".formatted(oldModule))
                            .doesNotContain("~~");
                    // Only the project and the BOM have a version.
                    assertThat(versions(actual, "<version>(.+)</version>")).containsOnlyOnce("SNAPSHOT").hasSize(2)
                            .allSatisfy(value -> assertThat(value).matches(targetVersion + "|SNAPSHOT"));
                    return actual;
                }));
    }

    private static SourceSpecs gradleBuild(String version, String oldModule, String newModule, String targetVersion) {
        return buildGradle(gradle("""
                    implementation "io.arconia:%s:%s"
                    implementation "io.arconia:arconia-dev-services-postgresql:%s"
                """.formatted(oldModule, version, version)),
                spec -> spec.after(actual -> {
                    assertThat(actual).contains("\"io.arconia:%s:".formatted(newModule)).doesNotContain(":%s:".formatted(oldModule));
                    assertThat(versions(actual, "\"io\\.arconia:[^:\"]+:([^\"]+)\"")).hasSizeGreaterThan(1)
                            .allSatisfy(value -> assertThat(value).matches(targetVersion));
                    return actual;
                }));
    }

    private static SourceSpecs gradleBuildWithBom(String version, String oldModule, String newModule, String targetVersion) {
        return buildGradle(gradle("""
                    implementation platform("io.arconia:arconia-bom:%s")
                    implementation "io.arconia:%s"
                    implementation "io.arconia:arconia-dev-services-postgresql"
                """.formatted(version, oldModule)),
                spec -> spec.after(actual -> {
                    // Only the BOM has a version.
                    assertThat(actual).contains("\"io.arconia:%s\"".formatted(newModule));
                    assertThat(versions(actual, "\"io\\.arconia:[^:\"]+:([^\"]+)\"")).hasSize(1)
                            .allSatisfy(value -> assertThat(value).matches(targetVersion));
                    return actual;
                }));
    }

    private static List<String> versions(String build, String pattern) {
        return Pattern.compile(pattern).matcher(build).results().map((MatchResult result) -> result.group(1)).toList();
    }

    private static String pom(String dependencyManagement, String dependencies) {
        return """
                <project>
                    <modelVersion>4.0.0</modelVersion>
                    <groupId>com.example</groupId>
                    <artifactId>demo</artifactId>
                    <version>SNAPSHOT</version>
                %s    <dependencies>
                %s    </dependencies>
                </project>
                """.formatted(dependencyManagement, dependencies);
    }

    private static String dependency(String module, @Nullable String version) {
        return """
                        <dependency>
                            <groupId>io.arconia</groupId>
                            <artifactId>%s</artifactId>%s
                        </dependency>
                """.formatted(module, version == null ? "" : "\n            <version>%s</version>".formatted(version));
    }

    private static String gradle(String dependencies) {
        return """
                plugins {
                    id 'java-library'
                }

                repositories {
                    mavenCentral()
                }

                dependencies {
                %s}
                """.formatted(dependencies);
    }

}
