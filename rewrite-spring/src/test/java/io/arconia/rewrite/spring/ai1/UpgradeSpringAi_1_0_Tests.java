package io.arconia.rewrite.spring.ai1;

import org.intellij.lang.annotations.Language;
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
import static org.openrewrite.java.Assertions.srcMainJava;
import static org.openrewrite.maven.Assertions.pomXml;

public class UpgradeSpringAi_1_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.ai1.UpgradeSpringAi_1_0")
            .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(), "spring-ai-core-1.0.0-M6"));
    }

    // Package Name Changes

    @Test
    void keywordMetadataEnricherM7() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.transformer.KeywordMetadataEnricher;

                        class Demo {
                            KeywordMetadataEnricher enricher = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.model.transformer.KeywordMetadataEnricher;

                        class Demo {
                            KeywordMetadataEnricher enricher = null;
                        }
                        """
                )
        );
    }

    @Test
    void keywordMetadataEnricherM8() {
        rewriteRun(r -> r.parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(), "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.transformer.KeywordMetadataEnricher;

                        class Demo {
                            KeywordMetadataEnricher enricher = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.model.transformer.KeywordMetadataEnricher;

                        class Demo {
                            KeywordMetadataEnricher enricher = null;
                        }
                        """
                )
        );
    }

    @Test
    void summaryMetadataEnricherM7() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.transformer.SummaryMetadataEnricher;

                        class Demo {
                            SummaryMetadataEnricher enricher = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.model.transformer.SummaryMetadataEnricher;

                        class Demo {
                            SummaryMetadataEnricher enricher = null;
                        }
                        """
                )
        );
    }

    @Test
    void summaryMetadataEnricherM8() {
        rewriteRun(r -> r.parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(), "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.transformer.SummaryMetadataEnricher;

                        class Demo {
                            SummaryMetadataEnricher enricher = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.model.transformer.SummaryMetadataEnricher;

                        class Demo {
                            SummaryMetadataEnricher enricher = null;
                        }
                        """
                )
        );
    }

    @Test
    void renamesStarterDependencies() {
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
                            implementation "org.springframework.ai:spring-ai-anthropic-spring-boot-starter"
                            implementation "org.springframework.ai:spring-ai-openai-spring-boot-starter"
                            implementation "org.springframework.ai:spring-ai-redis-store-spring-boot-starter"
                            implementation "org.springframework.ai:spring-ai-mcp-client-spring-boot-starter"
                            implementation "org.springframework.ai:spring-ai-bedrock-converse-spring-boot-starter"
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
                            implementation "org.springframework.ai:spring-ai-starter-model-anthropic"
                            implementation "org.springframework.ai:spring-ai-starter-model-openai"
                            implementation "org.springframework.ai:spring-ai-starter-vector-store-redis"
                            implementation "org.springframework.ai:spring-ai-starter-mcp-client"
                            implementation "org.springframework.ai:spring-ai-starter-model-bedrock-converse"
                        }
                        """
                )
        );
    }

    @Test
    @DocumentExample
    void factCheckingEvaluator() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.evaluation.FactCheckingEvaluator;

                        class Demo {
                            FactCheckingEvaluator factCheckingEvaluator = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;

                        class Demo {
                            FactCheckingEvaluator factCheckingEvaluator = null;
                        }
                        """
                )
        );
    }

    @Test
    void relevancyEvaluator() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.evaluation.RelevancyEvaluator;

                        class Demo {
                            RelevancyEvaluator relevancyEvaluator = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.evaluation.RelevancyEvaluator;

                        class Demo {
                            RelevancyEvaluator relevancyEvaluator = null;
                        }
                        """
                )
        );
    }

    @Test
    void content() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.model.Content;

                        class Demo {
                            Content content = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.content.Content;

                        class Demo {
                            Content content = null;
                        }
                        """
                )
        );
    }

    @Test
    void media() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.model.Media;

                        class Demo {
                            Media media = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.content.Media;

                        class Demo {
                            Media media = null;
                        }
                        """
                )
        );
    }

    @Test
    void mediaContent() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.model.MediaContent;

                        class Demo {
                            MediaContent mediaContent = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.content.MediaContent;

                        class Demo {
                            MediaContent mediaContent = null;
                        }
                        """
                )
        );
    }

    @Test
    void promptAssert() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.util.PromptAssert;

                        class Demo {
                            PromptAssert promptAssert = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.rag.util.PromptAssert;

                        class Demo {
                            PromptAssert promptAssert = null;
                        }
                        """
                )
        );
    }

    @Test
    void retrievalAugmentationAdvisor() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.advisor.RetrievalAugmentationAdvisor;

                        class Demo {
                            RetrievalAugmentationAdvisor advisor = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;

                        class Demo {
                            RetrievalAugmentationAdvisor advisor = null;
                        }
                        """
                )
        );
    }

    @Test
    void questionAnswerAdvisor() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;

                        class Demo {
                            QuestionAnswerAdvisor advisor = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;

                        class Demo {
                            QuestionAnswerAdvisor advisor = null;
                        }
                        """
                )
        );
    }

    @Test
    void vectorStoreChatMemoryAdvisor() {
        rewriteRun(
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.advisor.VectorStoreChatMemoryAdvisor;

                        class Demo {
                            VectorStoreChatMemoryAdvisor advisor = null;
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.advisor.vectorstore.VectorStoreChatMemoryAdvisor;

                        class Demo {
                            VectorStoreChatMemoryAdvisor advisor = null;
                        }
                        """
                )
        );
    }

    // Additional Dependencies

    @Language("java")
    private final String usingSimpleVectorStore = """
        package com.yourorg;

        import org.springframework.ai.vectorstore.SimpleVectorStore;

        class Demo {
          SimpleVectorStore store = null;
        }
        """;

    @Test
    void addsVectorStoreDependency() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
                        srcMainJava(
                                java(usingSimpleVectorStore)
                        ),
                        //language=groovy
                        buildGradle(
                                  """
                                  plugins {
                                      id "java-library"
                                  }

                                  repositories {
                                      mavenCentral()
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
                                      implementation "org.springframework.ai:spring-ai-vector-store"
                                  }
                                  """
                        )
                )
        );
    }

    @Test
    void addsRagDependencyWhenAdvisor() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
                        srcMainJava(
                                //language=java
                                java("""
                                    package com.yourorg;

                                    import org.springframework.ai.chat.client.advisor.RetrievalAugmentationAdvisor;

                                    class Demo {
                                      RetrievalAugmentationAdvisor advisor = null;
                                    }
                                    """,
                                    """
                                    package com.yourorg;

                                    import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;

                                    class Demo {
                                      RetrievalAugmentationAdvisor advisor = null;
                                    }
                                    """)
                        ),
                        //language=groovy
                        buildGradle(
                                """
                                plugins {
                                    id "java-library"
                                }

                                repositories {
                                    mavenCentral()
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
                                      implementation "org.springframework.ai:spring-ai-rag"
                                  }
                                  """
                        )
                )
        );
    }

    @Test
    void addsRagDependencyWhenComponent() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
                        srcMainJava(
                                //language=java
                                java("""
                                    package com.yourorg;

                                    import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;

                                    class Demo {
                                      VectorStoreDocumentRetriever retriever = null;
                                    }
                                    """)
                        ),
                        //language=groovy
                        buildGradle(
                                """
                                plugins {
                                    id "java-library"
                                }

                                repositories {
                                    mavenCentral()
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
                                      implementation "org.springframework.ai:spring-ai-rag"
                                  }
                                  """
                        )
                )
        );
    }

    @Test
    void addsVectorStoreAdvisorsDependencyWhenQuestionAnswer() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
                        srcMainJava(
                                //language=java
                                java("""
                                    package com.yourorg;

                                    import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;

                                    class Demo {
                                      QuestionAnswerAdvisor advisor = null;
                                    }
                                    """,
                                        """
                                    package com.yourorg;

                                    import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;

                                    class Demo {
                                      QuestionAnswerAdvisor advisor = null;
                                    }
                                    """)
                        ),
                        //language=groovy
                        buildGradle(
                                """
                                plugins {
                                    id "java-library"
                                }

                                repositories {
                                    mavenCentral()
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
                                      implementation "org.springframework.ai:spring-ai-advisors-vector-store"
                                  }
                                  """
                        )
                )
        );
    }

    @Test
    void addsVectorStoreAdvisorsDependencyWhenChatMemory() {
        rewriteRun(
                spec -> spec.beforeRecipe(withToolingApi()),
                mavenProject("project",
                        srcMainJava(
                                //language=java
                                java("""
                                    package com.yourorg;

                                    import org.springframework.ai.chat.client.advisor.VectorStoreChatMemoryAdvisor;

                                    class Demo {
                                      VectorStoreChatMemoryAdvisor advisor = null;
                                    }
                                    """,
                                        """
                                    package com.yourorg;

                                    import org.springframework.ai.chat.client.advisor.vectorstore.VectorStoreChatMemoryAdvisor;

                                    class Demo {
                                      VectorStoreChatMemoryAdvisor advisor = null;
                                    }
                                    """)
                        ),
                        //language=groovy
                        buildGradle(
                                """
                                plugins {
                                    id "java-library"
                                }

                                repositories {
                                    mavenCentral()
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
                                      implementation "org.springframework.ai:spring-ai-advisors-vector-store"
                                  }
                                  """
                        )
                )
        );
    }

    // Method Changes

    @Test
    void chatClientToolNames() {
        rewriteRun(r -> r
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "spring-ai-model-1.0.0-M7", "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;

                        class Demo {
                          private void example(ChatClient.ChatClientRequestSpec requestSpec) {
                            requestSpec.tools("lizard", "George");
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec) {
                            requestSpec.tools(new MyTools());
                          }

                          public static class MyTools {
                            public String getLizard() {
                              return "lizard";
                            }
                          }
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;

                        class Demo {
                          private void example(ChatClient.ChatClientRequestSpec requestSpec) {
                            requestSpec.toolNames("lizard", "George");
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec) {
                            requestSpec.tools(new MyTools());
                          }

                          public static class MyTools {
                            public String getLizard() {
                              return "lizard";
                            }
                          }
                        }
                        """
                )
        );
    }

    @Test
    void chatClientToolCallbacks() {
        rewriteRun(r -> r
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "spring-ai-model-1.0.0-M7", "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import java.util.List;
                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallback;
                        import org.springframework.ai.tool.function.FunctionToolCallback;
                        import org.springframework.ai.tool.method.MethodToolCallback;

                        class Demo {
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, org.springframework.ai.model.function.FunctionCallback toolCallback1, org.springframework.ai.model.function.FunctionCallback toolCallback2) {
                            requestSpec.tools(toolCallback1, toolCallback2);
                          }
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            requestSpec.tools(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec, MethodToolCallback toolCallback1, MethodToolCallback toolCallback2) {
                            requestSpec.tools(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec, FunctionToolCallback toolCallback1, FunctionToolCallback toolCallback2) {
                            requestSpec.tools(toolCallback1);
                          }
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            requestSpec.tools(List.of(toolCallback1, toolCallback2));
                          }
                        }
                        """,
                        """
                        package com.yourorg;

                        import java.util.List;
                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallback;
                        import org.springframework.ai.tool.function.FunctionToolCallback;
                        import org.springframework.ai.tool.method.MethodToolCallback;

                        class Demo {
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, org.springframework.ai.model.function.FunctionCallback toolCallback1, org.springframework.ai.model.function.FunctionCallback toolCallback2) {
                            requestSpec.toolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            requestSpec.toolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec, MethodToolCallback toolCallback1, MethodToolCallback toolCallback2) {
                            requestSpec.toolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec, FunctionToolCallback toolCallback1, FunctionToolCallback toolCallback2) {
                            requestSpec.toolCallbacks(toolCallback1);
                          }
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            requestSpec.toolCallbacks(List.of(toolCallback1, toolCallback2));
                          }
                        }
                        """
                )
        );
    }

    @Test
    void chatClientToolCallbackProviders() {
        rewriteRun(r -> r
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "spring-ai-model-1.0.0-M7", "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallbackProvider;
                        import org.springframework.ai.tool.method.MethodToolCallbackProvider;

                        class Demo {
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, ToolCallbackProvider toolCallback1, ToolCallbackProvider toolCallback2) {
                            requestSpec.tools(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec, MethodToolCallbackProvider toolCallback1, MethodToolCallbackProvider toolCallback2) {
                            requestSpec.tools(toolCallback1, toolCallback2);
                          }
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallbackProvider;
                        import org.springframework.ai.tool.method.MethodToolCallbackProvider;

                        class Demo {
                          private void example(ChatClient.ChatClientRequestSpec requestSpec, ToolCallbackProvider toolCallback1, ToolCallbackProvider toolCallback2) {
                            requestSpec.toolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.ChatClientRequestSpec requestSpec, MethodToolCallbackProvider toolCallback1, MethodToolCallbackProvider toolCallback2) {
                            requestSpec.toolCallbacks(toolCallback1, toolCallback2);
                          }
                        }
                        """
                )
        );
    }

    @Test
    void chatClientDefaultToolNames() {
        rewriteRun(r -> r
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "spring-ai-model-1.0.0-M7", "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;

                        class Demo {
                          private void example(ChatClient.Builder builder) {
                            builder.defaultTools("lizard", "George");
                          }
                          private void example2(ChatClient.Builder builder) {
                            builder.defaultTools(new MyTools());
                          }

                          public static class MyTools {
                            public String getLizard() {
                              return "lizard";
                            }
                          }
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;

                        class Demo {
                          private void example(ChatClient.Builder builder) {
                            builder.defaultToolNames("lizard", "George");
                          }
                          private void example2(ChatClient.Builder builder) {
                            builder.defaultTools(new MyTools());
                          }

                          public static class MyTools {
                            public String getLizard() {
                              return "lizard";
                            }
                          }
                        }
                        """
                )
        );
    }

    @Test
    void chatClientDefaultToolCallbacks() {
        rewriteRun(r -> r
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "spring-ai-model-1.0.0-M7", "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import java.util.List;
                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallback;
                        import org.springframework.ai.tool.function.FunctionToolCallback;
                        import org.springframework.ai.tool.method.MethodToolCallback;

                        class Demo {
                          private void example(ChatClient.Builder builder, org.springframework.ai.model.function.FunctionCallback toolCallback1, org.springframework.ai.model.function.FunctionCallback toolCallback2) {
                            builder.defaultTools(toolCallback1, toolCallback2);
                          }
                          private void example(ChatClient.Builder builder, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            builder.defaultTools(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.Builder builder, MethodToolCallback toolCallback1, MethodToolCallback toolCallback2) {
                            builder.defaultTools(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.Builder builder, FunctionToolCallback toolCallback1, FunctionToolCallback toolCallback2) {
                            builder.defaultTools(toolCallback1);
                          }
                          private void example(ChatClient.Builder builder, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            builder.defaultTools(List.of(toolCallback1, toolCallback2));
                          }
                        }
                        """,
                        """
                        package com.yourorg;

                        import java.util.List;
                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallback;
                        import org.springframework.ai.tool.function.FunctionToolCallback;
                        import org.springframework.ai.tool.method.MethodToolCallback;

                        class Demo {
                          private void example(ChatClient.Builder builder, org.springframework.ai.model.function.FunctionCallback toolCallback1, org.springframework.ai.model.function.FunctionCallback toolCallback2) {
                            builder.defaultToolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example(ChatClient.Builder builder, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            builder.defaultToolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.Builder builder, MethodToolCallback toolCallback1, MethodToolCallback toolCallback2) {
                            builder.defaultToolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.Builder builder, FunctionToolCallback toolCallback1, FunctionToolCallback toolCallback2) {
                            builder.defaultToolCallbacks(toolCallback1);
                          }
                          private void example(ChatClient.Builder builder, ToolCallback toolCallback1, ToolCallback toolCallback2) {
                            builder.defaultToolCallbacks(List.of(toolCallback1, toolCallback2));
                          }
                        }
                        """
                )
        );
    }

    @Test
    void chatClientDefaultToolCallbackProviders() {
        rewriteRun(r -> r
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "spring-ai-model-1.0.0-M7", "spring-ai-client-chat-1.0.0-M7")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallbackProvider;
                        import org.springframework.ai.tool.method.MethodToolCallbackProvider;

                        class Demo {
                          private void example(ChatClient.Builder builder, ToolCallbackProvider toolCallback1, ToolCallbackProvider toolCallback2) {
                            builder.defaultTools(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.Builder builder, MethodToolCallbackProvider toolCallback1, MethodToolCallbackProvider toolCallback2) {
                            builder.defaultTools(toolCallback1, toolCallback2);
                          }
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.chat.client.ChatClient;
                        import org.springframework.ai.tool.ToolCallbackProvider;
                        import org.springframework.ai.tool.method.MethodToolCallbackProvider;

                        class Demo {
                          private void example(ChatClient.Builder builder, ToolCallbackProvider toolCallback1, ToolCallbackProvider toolCallback2) {
                            builder.defaultToolCallbacks(toolCallback1, toolCallback2);
                          }
                          private void example2(ChatClient.Builder builder, MethodToolCallbackProvider toolCallback1, MethodToolCallbackProvider toolCallback2) {
                            builder.defaultToolCallbacks(toolCallback1, toolCallback2);
                          }
                        }
                        """
                )
        );
    }

    @Test
    void mistralAiResponseFormat() {
        rewriteRun(r -> r
                        .parser(JavaParser.fromJavaVersion().classpathFromResources(new InMemoryExecutionContext(),
                                "spring-ai-mistral-ai-1.0.0-M6")),
                //language=java
                java(
                        """
                        package com.yourorg;

                        import org.springframework.ai.mistralai.api.MistralAiApi;

                        class Demo {
                          private MistralAiApi.ChatCompletionRequest.ResponseFormat example() {
                            return new MistralAiApi.ChatCompletionRequest.ResponseFormat("json_object");
                          }
                        }
                        """,
                        """
                        package com.yourorg;

                        import org.springframework.ai.mistralai.api.MistralAiApi;

                        class Demo {
                          private MistralAiApi.ChatCompletionRequest.ResponseFormat example() {
                            return new MistralAiApi.ChatCompletionRequest.ResponseFormat("json_object", null);
                          }
                        }
                        """
                )
        );
    }

    @Test
    void chatMemoryRetrieveSizeKey() {
        rewriteRun(
                //language=java
                java(
                        """
                        import org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor;

                        class Demo {
                            String key = AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVE_SIZE_KEY;
                        }
                        """,
                        """
                        import org.springframework.ai.chat.client.advisor.vectorstore.VectorStoreChatMemoryAdvisor;

                        class Demo {
                            String key = VectorStoreChatMemoryAdvisor.TOP_K;
                        }
                        """
                )
        );
    }

    @Test
    void renamedDependencyManagedByGradlePlatform() {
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
                            implementation platform("org.springframework.ai:spring-ai-bom:1.0.0-M6")
                            implementation "org.springframework.ai:spring-ai-openai-spring-boot-starter"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("BOM upgraded")
                                    .containsPattern("org\\.springframework\\.ai:spring-ai-bom:1\\.0\\.\\d+");
                            assertThat(actual)
                                    .as("dependency renamed without a version")
                                    .contains("\"org.springframework.ai:spring-ai-starter-model-openai\"");
                            return actual;
                        })
                )
        );
    }

    @Test
    void renamedDependencyWithExplicitVersion() {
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
                            implementation "org.springframework.ai:spring-ai-openai-spring-boot-starter:1.0.0-M6"
                        }
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("dependency renamed and upgraded")
                                    .containsPattern("org\\.springframework\\.ai:spring-ai-starter-model-openai:1\\.0\\.\\d+");
                            return actual;
                        })
                )
        );
    }

    @Test
    void renamedDependencyManagedByMavenBom() {
        rewriteRun(
                //language=xml
                pomXml(
                        """
                        <project>
                            <modelVersion>4.0.0</modelVersion>
                            <groupId>com.example</groupId>
                            <artifactId>demo</artifactId>
                            <version>1.0.0</version>
                            <dependencyManagement>
                                <dependencies>
                                    <dependency>
                                        <groupId>org.springframework.ai</groupId>
                                        <artifactId>spring-ai-bom</artifactId>
                                        <version>1.0.0-M6</version>
                                        <type>pom</type>
                                        <scope>import</scope>
                                    </dependency>
                                </dependencies>
                            </dependencyManagement>
                            <dependencies>
                                <dependency>
                                    <groupId>org.springframework.ai</groupId>
                                    <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
                                </dependency>
                            </dependencies>
                        </project>
                        """,
                        spec -> spec.after(actual -> {
                            assertThat(actual)
                                    .as("spring-ai-starter-model-openai stays managed by the BOM")
                                    .containsPattern("<artifactId>spring-ai-starter-model-openai</artifactId>\\s*</dependency>");
                            assertThat(actual)
                                    .as("no resolution warnings")
                                    .doesNotContain("~~>");
                            return actual;
                        })
                )
        );
    }

}
