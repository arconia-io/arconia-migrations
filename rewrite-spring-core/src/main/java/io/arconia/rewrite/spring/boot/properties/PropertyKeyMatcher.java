package io.arconia.rewrite.spring.boot.properties;

import java.util.function.Predicate;

import org.openrewrite.internal.NameCaseConvention;
import org.openrewrite.internal.StringUtils;

/**
 * Matches the keys of properties referred to in Java code against the key a recipe is configured with, which can
 * be a glob pattern. The properties nested under the key, such as {@code <key>.name} and {@code <key>[0]}, are
 * matched exactly when included.
 */
record PropertyKeyMatcher(String key, boolean relaxedBinding, boolean includeSubProperties) implements Predicate<String> {

    @Override
    public boolean test(String candidate) {
        return matchesKey(candidate) || (includeSubProperties && isSubProperty(candidate));
    }

    // Whether the candidate is the key itself, not a property nested under it.
    boolean matchesKey(String candidate) {
        return relaxedBinding ? NameCaseConvention.matchesGlobRelaxedBinding(candidate, key) : StringUtils.matchesGlob(candidate, key);
    }

    // The candidate renamed after the key, or the candidate itself when it doesn't match.
    String rename(String candidate, String newKey) {
        if (matchesKey(candidate)) {
            return newKey;
        }
        if (includeSubProperties && isSubProperty(candidate)) {
            return newKey + candidate.substring(key.length());
        }
        return candidate;
    }

    private boolean isSubProperty(String candidate) {
        return candidate.startsWith(key + ".") || candidate.startsWith(key + "[");
    }

}
