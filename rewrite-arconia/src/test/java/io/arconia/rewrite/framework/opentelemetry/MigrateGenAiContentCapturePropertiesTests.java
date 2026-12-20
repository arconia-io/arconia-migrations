package io.arconia.rewrite.framework.opentelemetry;

import org.junit.jupiter.api.Test;
import org.openrewrite.DocumentExample;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

import static org.openrewrite.java.Assertions.srcMainResources;
import static org.openrewrite.properties.Assertions.properties;
import static org.openrewrite.yaml.Assertions.yaml;

/**
 * Unit tests for {@link MigrateGenAiContentCaptureProperties}.
 */
class MigrateGenAiContentCapturePropertiesTests implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        spec.recipe(new MigrateGenAiContentCaptureProperties());
    }

    @Test
    @DocumentExample
    void capturesContentInConfiguredDestination() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                spring.application.name=demo
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=true
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-definitions=true
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-call-content=true
                                arconia.observations.conventions.opentelemetry.ai.inference-content-destination=log-events
                                """,
                                """
                                spring.application.name=demo
                                arconia.observations.conventions.opentelemetry.ai.capture-content=log-events
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void capturesContentOnSpanAttributesWithoutDestination() {
        rewriteRun(
                srcMainResources(
                        //language=yaml
                        yaml(
                                """
                                arconia:
                                  observations:
                                    conventions:
                                      opentelemetry:
                                        ai:
                                          capture-message-content: true
                                          capture-tool-definitions: true
                                          capture-tool-call-content: true
                                """,
                                """
                                arconia:
                                  observations:
                                    conventions:
                                      opentelemetry:
                                        ai:
                                          capture-content: span-attributes
                                """,
                                s -> s.path("application.yml")
                        )
                )
        );
    }

    @Test
    void normalizesDestination() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=true
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-definitions=true
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-call-content=true
                                arconia.observations.conventions.opentelemetry.ai.inference-content-destination=SPAN_EVENTS
                                """,
                                """
                                arconia.observations.conventions.opentelemetry.ai.capture-content=span-events
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void capturesAllContentWhenMessagesWereCapturedAndCommentsTheChange() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=true
                                """,
                                """
                                # Arconia 0.34 captures messages, tool definitions, and tool call content together, so the ones turned off before are captured now. Review that this is fine.
                                arconia.observations.conventions.opentelemetry.ai.capture-content=span-attributes
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void turnsCapturingOffWhenEverythingWasOff() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.flavor=langfuse
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=false
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-definitions=false
                                arconia.observations.conventions.opentelemetry.ai.capture-tool-call-content=false
                                """,
                                """
                                arconia.observations.conventions.opentelemetry.ai.flavor=langfuse
                                arconia.observations.conventions.opentelemetry.ai.capture-content=
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void turnsCapturingOffInYamlWhenEverythingWasOff() {
        rewriteRun(
                srcMainResources(
                        //language=yaml
                        yaml(
                                """
                                arconia:
                                  observations:
                                    conventions:
                                      opentelemetry:
                                        ai:
                                          flavor: langfuse
                                          capture-message-content: false
                                          capture-tool-definitions: false
                                          capture-tool-call-content: false
                                """,
                                """
                                arconia:
                                  observations:
                                    conventions:
                                      opentelemetry:
                                        ai:
                                          flavor: langfuse
                                          capture-content: ""
                                """,
                                s -> s.path("application.yml")
                        )
                )
        );
    }

    @Test
    void turnsCapturingOffWhenMessagesWereOffAndCommentsTheChange() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.flavor=langsmith
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=false
                                """,
                                """
                                arconia.observations.conventions.opentelemetry.ai.flavor=langsmith
                                # Arconia 0.34 captures messages, tool definitions, and tool call content together, so the tool content captured before isn't anymore. List a destination to capture all of them.
                                arconia.observations.conventions.opentelemetry.ai.capture-content=
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void commentsOutDestinationAloneForOpenTelemetryFlavor() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.inference-content-destination=log-events
                                """,
                                """
                                # Arconia 0.34 removes this property. To capture content, list this destination in capture-content.
                                # arconia.observations.conventions.opentelemetry.ai.inference-content-destination=log-events
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void deletesDestinationAloneForOtherFlavors() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.flavor=openlit
                                arconia.observations.conventions.opentelemetry.ai.inference-content-destination=log-events
                                """,
                                """
                                arconia.observations.conventions.opentelemetry.ai.flavor=openlit
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void commentsValuesThatCannotBeRead() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=${CAPTURE:false}
                                """,
                                """
                                # Arconia 0.34 replaces this property with capture-content. Migrate it manually, since its value couldn't be read.
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=${CAPTURE:false}
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void leavesAlreadyMigratedFilesUnchanged() {
        rewriteRun(
                srcMainResources(
                        //language=properties
                        properties(
                                """
                                arconia.observations.conventions.opentelemetry.ai.capture-content=span-attributes
                                arconia.observations.conventions.opentelemetry.ai.capture-message-content=true
                                """,
                                s -> s.path("application.properties")
                        )
                )
        );
    }

    @Test
    void ignoresDestinationForOtherFlavors() {
        rewriteRun(
                //language=properties
                properties(
                        """
                        arconia.observations.conventions.opentelemetry.ai.flavor=langsmith
                        arconia.observations.conventions.opentelemetry.ai.capture-message-content=true
                        arconia.observations.conventions.opentelemetry.ai.inference-content-destination=span-events
                        """,
                        """
                        arconia.observations.conventions.opentelemetry.ai.flavor=langsmith
                        arconia.observations.conventions.opentelemetry.ai.capture-content=span-attributes
                        """,
                        s -> s.path("src/main/resources/application.properties"))
        );
    }

}
