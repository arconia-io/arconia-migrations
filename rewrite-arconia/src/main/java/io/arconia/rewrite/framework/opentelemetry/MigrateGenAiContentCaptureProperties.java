package io.arconia.rewrite.framework.opentelemetry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Recipe;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.internal.ListUtils;
import org.openrewrite.properties.search.FindProperties;
import org.openrewrite.properties.tree.Properties;
import org.openrewrite.yaml.search.FindProperty;
import org.openrewrite.yaml.tree.Yaml;

import io.arconia.rewrite.spring.boot.properties.AddSpringBootProperty;
import io.arconia.rewrite.spring.boot.properties.CommentSpringBootProperty;
import io.arconia.rewrite.spring.boot.properties.DeleteSpringBootProperty;
import io.arconia.rewrite.spring.boot.properties.FindSpringBootConfigFiles;

/**
 * Replaces the content capture properties of the OpenTelemetry AI Semantic Conventions, removed in Arconia 0.34,
 * with the {@code capture-content} property, which lists where to record the content.
 * <p>
 * Each configuration file is migrated on its own. The content is captured when the messages were, in the destination
 * the file set or on span attributes, the only destination of the flavors other than opentelemetry, and capturing is
 * turned off otherwise, since the messages are the most sensitive content. The switches a file leaves unset count
 * with the default of the flavor the same file sets, the opentelemetry flavor otherwise. When only some of the
 * switches were on, the new property is marked with a comment saying what changed, and the values that can't be read
 * are marked for manual review.
 */
public class MigrateGenAiContentCaptureProperties extends Recipe {

    private static final String PREFIX = "arconia.observations.conventions.opentelemetry.ai.";

    private static final String CAPTURE_CONTENT = PREFIX + "capture-content";

    private static final List<String> SWITCHES = List.of(PREFIX + "capture-message-content",
            PREFIX + "capture-tool-definitions", PREFIX + "capture-tool-call-content");

    private static final String DESTINATION = PREFIX + "inference-content-destination";

    private static final String FLAVOR = PREFIX + "flavor";

    private static final Set<String> DESTINATIONS = Set.of("span-attributes", "span-events", "log-events");

    private static final String UNREADABLE_MESSAGE = "Arconia 0.34 replaces this property with capture-content. "
            + "Migrate it manually, since its value couldn't be read.";

    private static final String DESTINATION_ONLY_MESSAGE = "Arconia 0.34 removes this property. "
            + "To capture content, list this destination in capture-content.";

    private static final String MIXED_ON_MESSAGE = "Arconia 0.34 captures messages, tool definitions, and tool call "
            + "content together, so the ones turned off before are captured now. Review that this is fine.";

    private static final String MIXED_OFF_MESSAGE = "Arconia 0.34 captures messages, tool definitions, and tool call "
            + "content together, so the tool content captured before isn't anymore. List a destination to capture all of them.";

    @Override
    public String getDisplayName() {
        return "Migrate the content capture properties of the OpenTelemetry AI Semantic Conventions";
    }

    @Override
    public String getDescription() {
        return "Replace the `capture-message-content`, `capture-tool-definitions`, `capture-tool-call-content`, and "
                + "`inference-content-destination` properties, removed in Arconia 0.34, with the `capture-content` "
                + "property, which lists where to record the content and turns capturing off when empty. The content is "
                + "captured when the messages were, and the cases the new property can't express exactly are marked "
                + "with a comment for manual review.";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return Preconditions.check(new FindSpringBootConfigFiles(null).getVisitor(), new TreeVisitor<>() {

            @Override
            public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
                return switch (tree) {
                    case Yaml.Documents documents -> migrate(documents, values(documents), "\"\"", ctx);
                    case Properties.File file -> migrate(file, values(file), "", ctx);
                    case null, default -> tree;
                };
            }

        });
    }

    private static Tree migrate(Tree tree, Map<String, List<@Nullable String>> values, String emptyValue, ExecutionContext ctx) {
        List<String> oldKeys = new ArrayList<>(SWITCHES);
        oldKeys.add(DESTINATION);
        oldKeys.removeIf(key -> of(values, key).isEmpty());
        if (oldKeys.isEmpty() || !of(values, CAPTURE_CONTENT).isEmpty()) {
            return tree;
        }

        Map<String, @Nullable Boolean> switches = new LinkedHashMap<>();
        for (String key : SWITCHES) {
            switches.put(key, of(values, key).isEmpty() ? null : toBoolean(single(of(values, key))));
        }
        String destination = of(values, DESTINATION).isEmpty() ? null : toDestination(single(of(values, DESTINATION)));
        String flavor = of(values, FLAVOR).isEmpty() ? "opentelemetry" : toPropertyValue(single(of(values, FLAVOR)));
        boolean unreadable = oldKeys.stream().anyMatch(key -> of(values, key).size() > 1)
                || switches.entrySet().stream().anyMatch(entry -> !of(values, entry.getKey()).isEmpty() && entry.getValue() == null)
                || (!of(values, DESTINATION).isEmpty() && destination == null);
        if (flavor == null || unreadable) {
            for (String key : oldKeys) {
                tree = apply(new CommentSpringBootProperty(key, UNREADABLE_MESSAGE, false), tree, ctx);
            }
            return tree;
        }

        boolean onByDefault = !flavor.equals("opentelemetry");
        if (switches.values().stream().allMatch(value -> value == null)) {
            // Only the destination is set, which the flavors other than opentelemetry ignored
            // and which captured nothing without a switch on.
            return onByDefault ? apply(new DeleteSpringBootProperty(DESTINATION, null, null), tree, ctx)
                    : apply(new CommentSpringBootProperty(DESTINATION, DESTINATION_ONLY_MESSAGE, true), tree, ctx);
        }
        List<Boolean> effective = switches.values().stream().map(value -> value != null ? value : onByDefault).toList();
        boolean messages = effective.getFirst();
        // The flavors other than opentelemetry ignored the destination, and support span attributes only.
        String captureDestination = destination != null && !onByDefault ? destination : "span-attributes";
        String value = messages ? captureDestination : emptyValue;
        String requiredKey = oldKeys.getFirst();

        tree = tree instanceof Properties.File file ? replaceEntry(file, requiredKey, value)
                : apply(new AddSpringBootProperty(CAPTURE_CONTENT, value, requiredKey, null, null), tree, ctx);
        for (String key : oldKeys) {
            tree = apply(new DeleteSpringBootProperty(key, null, null), tree, ctx);
        }
        if (effective.contains(true) && effective.contains(false)) {
            tree = apply(new CommentSpringBootProperty(CAPTURE_CONTENT, messages ? MIXED_ON_MESSAGE : MIXED_OFF_MESSAGE, false),
                    tree, ctx);
        }
        return tree;
    }

    /**
     * Turns the entry of the given property into the new property, in place. Adding a property instead would skip
     * an empty value, which turns capturing off.
     */
    private static Properties.File replaceEntry(Properties.File file, String oldKey, String value) {
        Set<Properties.Entry> entries = FindProperties.find(file, oldKey, true);
        return file.withContent(ListUtils.map(file.getContent(), content -> entries.contains(content)
                ? ((Properties.Entry) content).withKey(CAPTURE_CONTENT).withValue(((Properties.Entry) content).getValue().withText(value))
                : content));
    }

    private static Map<String, List<@Nullable String>> values(Yaml.Documents documents) {
        Map<String, List<@Nullable String>> values = new LinkedHashMap<>();
        for (String key : allKeys()) {
            values.put(key, FindProperty.find(documents, key, true).stream()
                    .map(block -> block instanceof Yaml.Scalar scalar ? scalar.getValue() : null)
                    .toList());
        }
        return values;
    }

    private static Map<String, List<@Nullable String>> values(Properties.File file) {
        Map<String, List<@Nullable String>> values = new LinkedHashMap<>();
        for (String key : allKeys()) {
            values.put(key, FindProperties.find(file, key, true).stream()
                    .map(entry -> (@Nullable String) entry.getValue().getText())
                    .toList());
        }
        return values;
    }

    private static List<@Nullable String> of(Map<String, List<@Nullable String>> values, String key) {
        return values.getOrDefault(key, List.of());
    }

    private static List<String> allKeys() {
        List<String> keys = new ArrayList<>(SWITCHES);
        keys.addAll(List.of(DESTINATION, FLAVOR, CAPTURE_CONTENT));
        return keys;
    }

    private static @Nullable String single(List<@Nullable String> values) {
        return values.size() == 1 ? values.getFirst() : null;
    }

    private static @Nullable Boolean toBoolean(@Nullable String value) {
        String normalized = value != null ? value.trim().toLowerCase(Locale.ROOT) : null;
        if ("true".equals(normalized)) {
            return true;
        }
        return "false".equals(normalized) ? false : null;
    }

    private static @Nullable String toDestination(@Nullable String value) {
        String normalized = toPropertyValue(value);
        return normalized != null && DESTINATIONS.contains(normalized) ? normalized : null;
    }

    /**
     * Normalizes an enum value the way Spring Boot binds it leniently, such as {@code LOG_EVENTS} to
     * {@code log-events}.
     */
    private static @Nullable String toPropertyValue(@Nullable String value) {
        return value != null ? value.trim().toLowerCase(Locale.ROOT).replace('_', '-') : null;
    }

    private static Tree apply(Recipe recipe, Tree tree, ExecutionContext ctx) {
        Tree result = recipe.getVisitor().visit(tree, ctx);
        return result != null ? result : tree;
    }

}
