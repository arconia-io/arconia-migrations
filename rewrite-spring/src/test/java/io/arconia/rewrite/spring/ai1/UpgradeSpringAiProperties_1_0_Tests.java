package io.arconia.rewrite.spring.ai1;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

public class UpgradeSpringAiProperties_1_0_Tests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipeFromResources("io.arconia.rewrite.spring.ai1.UpgradeSpringAiProperties_1_0");
    }

    @Test
    @DocumentExample
    void updateProperties() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.ai.chat.memory.jdbc.initialize-schema=false
                        spring.ai.chat.client.observations.include-input=true
                        spring.ai.mistralai.chat.enabled=true
                        """,
                        """
                        spring.ai.chat.memory.repository.jdbc.initialize-schema=never
                        spring.ai.chat.client.observations.log-prompt=true
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

    @Test
    void modelSelection() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        spring.ai.ollama.chat.enabled=true
                        spring.ai.openai.chat.enabled=false
                        spring.ai.watsonx.ai.chat.enabled=false
                        spring.ai.openai.embedding.enabled=${EMBEDDING:true}
                        spring.ai.bedrock.titan.embedding.enabled=true
                        """,
                        """
                        # Property removed in Spring AI 1.0. Set 'spring.ai.model.chat' to the provider to use, or to 'none' to disable it.
                        # spring.ai.openai.chat.enabled=false
                        # Property removed in Spring AI 1.0. Set 'spring.ai.model.chat' to the provider to use, or to 'none' to disable it.
                        # spring.ai.watsonx.ai.chat.enabled=false
                        # Property removed in Spring AI 1.0. Set 'spring.ai.model.embedding' to the provider to use, or to 'none' to disable it.
                        # spring.ai.openai.embedding.enabled=${EMBEDDING:true}
                        # Property removed in Spring AI 1.0. Set 'spring.ai.model.embedding' to the provider to use, or to 'none' to disable it.
                        # spring.ai.bedrock.titan.embedding.enabled=true
                        """,
                        s -> s.path("src/main/resources/application.properties")),
                //language=yaml
                yaml(
                        """
                        spring:
                          ai:
                            ollama:
                              chat:
                                enabled: true
                                model: llama3
                            openai:
                              chat:
                                enabled: false
                                options.model: gpt
                        """,
                        """
                        spring:
                          ai:
                            ollama:
                              chat:
                                model: llama3
                            openai:
                              chat:
                                # Property removed in Spring AI 1.0. Set 'spring.ai.model.chat' to the provider to use, or to 'none' to disable it.
                                # enabled: false
                                options.model: gpt
                        """,
                        s -> s.path("src/main/resources/application.yml"))
        );
    }

}
