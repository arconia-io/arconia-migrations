package io.arconia.rewrite.spring.data2025;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.java.JavaParser;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.assertj.core.api.Assertions.assertThat;

import static org.openrewrite.gradle.Assertions.buildGradle;
import static org.openrewrite.gradle.toolingapi.Assertions.withToolingApi;
import static org.openrewrite.java.Assertions.java;
import static org.openrewrite.java.Assertions.mavenProject;
import static org.openrewrite.maven.Assertions.pomXml;
import static org.openrewrite.properties.Assertions.properties;

/**
 * Unit tests for "io.arconia.rewrite.spring.data2025.UpgradeSpringData_2025_1".
 */
class UpgradeSpringData_2025_1_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.data2025.UpgradeSpringData_2025_1")
                .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                        "spring-data-commons-3.5", "spring-data-jdbc-3.5", "spring-data-cassandra-4.5",
                        "spring-data-mongodb-4.5", "spring-data-jpa-3.5", "spring-data-redis-3.5",
                        "spring-data-elasticsearch-5.5", "spring-core-6.2", "reactive-streams"));
    }

    @Test
    void dependencies() {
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
                            implementation "org.springframework.data:spring-data-jpa:3.5.0"
                            implementation "org.springframework.data:spring-data-mongodb:4.5.0"
                            implementation "org.springframework.data:spring-data-rest-webmvc:4.5.0"
                            implementation "org.springframework.data:spring-data-neo4j:7.5.0"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .containsPattern("spring-data-jpa:4\\.0\\.\\d+")
                                    .containsPattern("spring-data-mongodb:5\\.0\\.\\d+")
                                    .containsPattern("spring-data-rest-webmvc:5\\.0\\.\\d+")
                                    .containsPattern("spring-data-neo4j:8\\.0\\.\\d+");
                            return actual;
                        })
                )
        );
    }

    @Test
    @DocumentExample
    void commonsTypesAndMethods() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.data.annotation.PersistenceConstructor;
                        import org.springframework.data.mapping.PersistentEntity;
                        import org.springframework.data.mapping.PersistentProperty;
                        import org.springframework.data.mapping.PersistentPropertyPath;
                        import org.springframework.data.mapping.PropertyPath;
                        import org.springframework.data.util.TypeInformation;

                        class Person {

                            @PersistenceConstructor
                            Person(String name) {
                            }

                            PropertyPath path = PropertyPath.from("name", Person.class);
                            TypeInformation<Person> type = null;

                            boolean creatorArgument(PersistentEntity<?, ?> entity, PersistentProperty<?> property) {
                                return entity.isConstructorArgument(property);
                            }

                            PersistentProperty<?> leaf(PersistentPropertyPath<PersistentProperty<?>> path) {
                                return path.getRequiredLeafProperty();
                            }
                        }
                        """,
                        """
                        import org.springframework.data.annotation.PersistenceCreator;
                        import org.springframework.data.core.PropertyPath;
                        import org.springframework.data.core.TypeInformation;
                        import org.springframework.data.mapping.PersistentEntity;
                        import org.springframework.data.mapping.PersistentProperty;
                        import org.springframework.data.mapping.PersistentPropertyPath;

                        class Person {

                            @PersistenceCreator
                            Person(String name) {
                            }

                            PropertyPath path = PropertyPath.from("name", Person.class);
                            TypeInformation<Person> type = null;

                            boolean creatorArgument(PersistentEntity<?, ?> entity, PersistentProperty<?> property) {
                                return entity.isCreatorArgument(property);
                            }

                            PersistentProperty<?> leaf(PersistentPropertyPath<PersistentProperty<?>> path) {
                                return path.getLeafProperty();
                            }
                        }
                        """
                )
        );
    }

    @Test
    void jdbcAndCassandraTypes() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.data.cassandra.config.CassandraCqlSessionFactoryBean;
                        import org.springframework.data.cassandra.core.cql.legacy.AsyncCqlTemplate;
                        import org.springframework.data.cassandra.core.legacy.AsyncCassandraOperations;
                        import org.springframework.data.cassandra.core.mapping.BasicCassandraMappingContext;
                        import org.springframework.data.jdbc.repository.QueryMappingConfiguration;

                        class DataConfig {
                            QueryMappingConfiguration mapping = null;
                            AsyncCqlTemplate cqlTemplate = null;
                            AsyncCassandraOperations operations = null;
                            BasicCassandraMappingContext mappingContext = null;
                            CassandraCqlSessionFactoryBean sessionFactory = null;
                        }
                        """,
                        """
                        import org.springframework.data.cassandra.config.CqlSessionFactoryBean;
                        import org.springframework.data.cassandra.core.AsyncCassandraOperations;
                        import org.springframework.data.cassandra.core.cql.AsyncCqlTemplate;
                        import org.springframework.data.cassandra.core.mapping.CassandraMappingContext;
                        import org.springframework.data.jdbc.core.convert.QueryMappingConfiguration;

                        class DataConfig {
                            QueryMappingConfiguration mapping = null;
                            AsyncCqlTemplate cqlTemplate = null;
                            AsyncCassandraOperations operations = null;
                            CassandraMappingContext mappingContext = null;
                            CqlSessionFactoryBean sessionFactory = null;
                        }
                        """
                )
        );
    }

    @Test
    void mongoMetaAllowDiskUse() {
        rewriteRun(
                //language=java
                java(
                        """
                        import java.util.List;

                        import org.springframework.data.mongodb.repository.Meta;
                        import org.springframework.data.repository.Repository;

                        interface PersonRepository extends Repository<Object, String> {

                            @Meta(allowDiskUse = true, maxExecutionTimeMs = 1000)
                            List<Object> findByName(String name);
                        }
                        """,
                        """
                        import java.util.List;

                        import org.springframework.data.mongodb.repository.Meta;
                        import org.springframework.data.repository.Repository;

                        interface PersonRepository extends Repository<Object, String> {

                            @Meta(allowDiskUse = "true", maxExecutionTimeMs = 1000)
                            List<Object> findByName(String name);
                        }
                        """
                )
        );
    }

    @Test
    void jpaNativeParserPropertyFlagged() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.data.jpa.query.native.parser=regex
                        """,
                        """
                        # Removed in Spring Data JPA 4.0. Configure the query enhancer through the queryEnhancerSelector attribute of @EnableJpaRepositories instead.
                        # spring.data.jpa.query.native.parser=regex
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void commonsRemovedTypes() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.data.repository.query.QueryMethodEvaluationContextProvider;
                        import org.springframework.data.util.CastUtils;
                        import org.springframework.data.util.ClassTypeInformation;

                        class Commons {
                            QueryMethodEvaluationContextProvider provider = null;
                            Object type = ClassTypeInformation.from(String.class);
                            String value = CastUtils.cast("value");
                        }
                        """,
                        """
                        import org.springframework.data.core.TypeInformation;
                        /* Removed in Spring Data Commons 4.0. Use QueryMethodValueEvaluationContextAccessor instead. */
                        import org.springframework.data.repository.query.QueryMethodEvaluationContextProvider;
                        /* Removed in Spring Data Commons 4.0 without a replacement. Cast where necessary. */
                        import org.springframework.data.util.CastUtils;

                        class Commons {
                            QueryMethodEvaluationContextProvider provider = null;
                            Object type = TypeInformation.of(String.class);
                            String value = CastUtils.cast("value");
                        }
                        """
                )
        );
    }

    @Test
    void cassandraLegacyCallbacksAndRemovedTypes() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.data.cassandra.core.convert.CustomConversions;
                        import org.springframework.data.cassandra.core.cql.CqlIdentifier;
                        import org.springframework.data.cassandra.core.cql.legacy.AsyncSessionCallback;

                        class CassandraConfig {
                            AsyncSessionCallback<String> callback = null;
                            CustomConversions conversions = null;
                            CqlIdentifier identifier = null;
                        }
                        """,
                        """
                        import org.springframework.data.cassandra.core.convert.CassandraCustomConversions;
                        import org.springframework.data.cassandra.core.cql.AsyncSessionCallback;
                        /* Removed in Spring Data for Apache Cassandra 5.0. Use com.datastax.oss.driver.api.core.CqlIdentifier instead. */
                        import org.springframework.data.cassandra.core.cql.CqlIdentifier;

                        class CassandraConfig {
                            AsyncSessionCallback<String> callback = null;
                            CassandraCustomConversions conversions = null;
                            CqlIdentifier identifier = null;
                        }
                        """
                )
        );
    }

    @Test
    void storeModulesRemovedTypes() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.data.elasticsearch.core.query.ScriptType;
                        import org.springframework.data.jpa.repository.support.QuerydslJpaRepository;
                        import org.springframework.data.mongodb.monitor.ServerInfo;

                        class Stores {
                            ScriptType scriptType = null;
                            QuerydslJpaRepository<?, ?> repository = null;
                            ServerInfo serverInfo = null;
                        }
                        """,
                        """
                        /* Removed in Spring Data Elasticsearch 6.0. To tell an inline script from a stored one, set the appropriate values in ScriptData instead. */
                        import org.springframework.data.elasticsearch.core.query.ScriptType;
                        /* Removed in Spring Data JPA 4.0. Use QuerydslJpaPredicateExecutor instead. */
                        import org.springframework.data.jpa.repository.support.QuerydslJpaRepository;
                        /* Removed in Spring Data MongoDB 5.0 without a replacement. Use Spring Boot Actuator to monitor MongoDB instead. */
                        import org.springframework.data.mongodb.monitor.ServerInfo;

                        class Stores {
                            ScriptType scriptType = null;
                            QuerydslJpaRepository<?, ?> repository = null;
                            ServerInfo serverInfo = null;
                        }
                        """
                )
        );
    }

    @Test
    void redisJacksonAndObservability() {
        rewriteRun(
                mavenProject("redis-3",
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
                                            <groupId>org.springframework.data</groupId>
                                            <artifactId>spring-data-redis</artifactId>
                                            <version>3.5.6</version>
                                        </dependency>
                                    </dependencies>
                                </project>
                                """,
                                spec -> spec.after(actual -> {
                                    assertThat(actual).containsPattern("<version>4\\.0\\.\\d+</version>");
                                    return actual;
                                })
                        ),
                        //language=java
                        java(
                                """
                                import org.springframework.data.redis.connection.lettuce.observability.MicrometerTracingAdapter;
                                import org.springframework.data.redis.serializer.JacksonObjectReader;
                                import org.springframework.data.redis.serializer.JacksonObjectWriter;

                                class RedisConfig {
                                    JacksonObjectReader reader = JacksonObjectReader.create();
                                    JacksonObjectWriter writer = JacksonObjectWriter.create();
                                    MicrometerTracingAdapter tracing = null;
                                }
                                """,
                                """
                                /* Removed in Spring Data Redis 4.0. Use Lettuce's Micrometer integration through io.lettuce.core.tracing.MicrometerTracing instead, which reports observations under a different name. */
                                import org.springframework.data.redis.connection.lettuce.observability.MicrometerTracingAdapter;
                                import org.springframework.data.redis.serializer.Jackson2ObjectReader;
                                import org.springframework.data.redis.serializer.Jackson2ObjectWriter;

                                class RedisConfig {
                                    Jackson2ObjectReader reader = Jackson2ObjectReader.create();
                                    Jackson2ObjectWriter writer = Jackson2ObjectWriter.create();
                                    MicrometerTracingAdapter tracing = null;
                                }
                                """
                        )
                ),
                mavenProject("redis-4",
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
                                            <groupId>org.springframework.data</groupId>
                                            <artifactId>spring-data-redis</artifactId>
                                            <version>4.0.0</version>
                                        </dependency>
                                    </dependencies>
                                </project>
                                """,
                                spec -> spec.after(actual -> {
                                    assertThat(actual).containsPattern("<version>4\\.0\\.\\d+</version>");
                                    return actual;
                                })
                        ),
                        //language=java
                        java(
                                """
                                import org.springframework.data.redis.serializer.JacksonObjectReader;

                                class RedisSerialization {
                                    JacksonObjectReader reader = JacksonObjectReader.create();
                                }
                                """
                        )
                )
        );
    }

}
