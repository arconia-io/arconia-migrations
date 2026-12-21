package io.arconia.rewrite.spring.boot.properties;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.openrewrite.Cursor;
import org.openrewrite.ExecutionContext;
import org.openrewrite.Preconditions;
import org.openrewrite.Tree;
import org.openrewrite.TreeVisitor;
import org.openrewrite.java.JavaIsoVisitor;
import org.openrewrite.java.JavaVisitor;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.JavaSourceFile;
import org.openrewrite.java.tree.Statement;

import io.arconia.rewrite.spring.boot.properties.trait.DynamicPropertyRegistration;
import io.arconia.rewrite.spring.boot.properties.trait.InlinedTestProperties;
import io.arconia.rewrite.spring.boot.properties.trait.PropertyCondition;
import io.arconia.rewrite.spring.boot.properties.trait.PropertyPlaceholders;

/**
 * Support for the recipes on Spring Boot configuration properties to also change the places in Java code that refer
 * to the properties: the properties set inline by test annotations, the placeholders in annotations, the properties
 * registered dynamically in tests, and the conditions on properties.
 * <p>
 * Thousands of such recipes run in a migration, so the keys each Java source file refers to are found once and
 * cached, and a recipe only visits the files that refer to its key.
 */
final class JavaPropertyReferences {

    static final InlinedTestProperties.Matcher TEST_PROPERTIES = new InlinedTestProperties.Matcher();
    static final PropertyCondition.Matcher CONDITIONS = new PropertyCondition.Matcher();
    static final PropertyPlaceholders.Matcher PLACEHOLDERS = new PropertyPlaceholders.Matcher();
    static final DynamicPropertyRegistration.Matcher REGISTRATIONS = new DynamicPropertyRegistration.Matcher();

    private static final String KEYS_CACHE = JavaPropertyReferences.class.getName() + ".keys";

    private JavaPropertyReferences() {
    }

    /**
     * A visitor applying the given visitor to the Spring Boot configuration files and the given Java visitor to the
     * Java source files referring to a matching key. When path expressions are given, only the configuration files
     * they match are visited.
     */
    static TreeVisitor<?, ExecutionContext> visitor(@Nullable List<String> pathExpressions, TreeVisitor<?, ExecutionContext> configVisitor,
            Predicate<String> keyFilter, Supplier<Visitor> javaVisitor) {
        TreeVisitor<?, ExecutionContext> configFiles = Preconditions.check(new FindSpringBootConfigFiles(pathExpressions).getVisitor(), configVisitor);
        if (pathExpressions != null && !pathExpressions.isEmpty()) {
            return configFiles;
        }
        return new TreeVisitor<Tree, ExecutionContext>() {
            @Override
            public @Nullable Tree visit(@Nullable Tree tree, ExecutionContext ctx) {
                if (tree instanceof JavaSourceFile sourceFile) {
                    return keys(sourceFile, ctx).stream().anyMatch(keyFilter) ? javaVisitor.get().visit(tree, ctx) : tree;
                }
                return configFiles.visit(tree, ctx);
            }
        };
    }

    // The keys of the properties a Java source file refers to, found once per version of the file.
    static Set<String> keys(JavaSourceFile sourceFile, ExecutionContext ctx) {
        Map<UUID, CachedKeys> cache = ctx.computeMessageIfAbsent(KEYS_CACHE, key -> new ConcurrentHashMap<>());
        CachedKeys cached = cache.get(sourceFile.getId());
        if (cached != null && cached.sourceFile().get() == sourceFile) {
            return cached.keys();
        }
        Set<String> keys = new LinkedHashSet<>();
        new JavaIsoVisitor<Set<String>>() {
            @Override
            public J.Annotation visitAnnotation(J.Annotation annotation, Set<String> keys) {
                J.Annotation a = super.visitAnnotation(annotation, keys);
                TEST_PROPERTIES.get(getCursor()).ifPresent(properties ->
                        properties.getProperties().forEach(property -> keys.add(property.key())));
                CONDITIONS.get(getCursor()).ifPresent(condition -> keys.addAll(condition.getKeys()));
                return a;
            }

            @Override
            public J.Literal visitLiteral(J.Literal literal, Set<String> keys) {
                PLACEHOLDERS.get(getCursor()).ifPresent(placeholders -> keys.addAll(placeholders.getKeys()));
                return literal;
            }

            @Override
            public J.MethodInvocation visitMethodInvocation(J.MethodInvocation method, Set<String> keys) {
                J.MethodInvocation m = super.visitMethodInvocation(method, keys);
                REGISTRATIONS.get(getCursor()).ifPresent(registration -> keys.add(registration.getKey()));
                return m;
            }
        }.visit(sourceFile, keys);
        cache.put(sourceFile.getId(), new CachedKeys(new WeakReference<>(sourceFile), keys));
        return keys;
    }

    private record CachedKeys(WeakReference<JavaSourceFile> sourceFile, Set<String> keys) {
    }

    /**
     * A visitor of the places in Java code that refer to properties. Each method receives one kind of place, after
     * its children were visited, and returns it unchanged by default.
     */
    abstract static class Visitor extends JavaVisitor<ExecutionContext> {

        protected J.Annotation visitTestProperties(InlinedTestProperties properties, ExecutionContext ctx) {
            return properties.getTree();
        }

        protected J.Annotation visitCondition(PropertyCondition condition, ExecutionContext ctx) {
            return condition.getTree();
        }

        protected J.Literal visitPlaceholders(PropertyPlaceholders placeholders, ExecutionContext ctx) {
            return placeholders.getTree();
        }

        protected J visitRegistration(DynamicPropertyRegistration registration, ExecutionContext ctx) {
            return registration.getTree();
        }

        // Whether to remove a registration that is a statement of its own.
        protected boolean removeRegistration(DynamicPropertyRegistration registration, ExecutionContext ctx) {
            return false;
        }

        // The same tree in place of the one in the cursor, for a trait to see the changes made to the tree.
        protected Cursor cursor(J tree) {
            return new Cursor(getCursor().getParentOrThrow(), tree);
        }

        // The properties an annotation changed by a previous step still sets inline.
        protected Optional<InlinedTestProperties> testProperties(J.Annotation annotation) {
            return TEST_PROPERTIES.get(cursor(annotation));
        }

        @Override
        public J visitAnnotation(J.Annotation annotation, ExecutionContext ctx) {
            J.Annotation a = (J.Annotation) super.visitAnnotation(annotation, ctx);
            InlinedTestProperties properties = TEST_PROPERTIES.get(cursor(a)).orElse(null);
            if (properties != null) {
                a = visitTestProperties(properties, ctx);
            }
            PropertyCondition condition = CONDITIONS.get(cursor(a)).orElse(null);
            if (condition != null) {
                a = visitCondition(condition, ctx);
            }
            return a;
        }

        @Override
        public J visitLiteral(J.Literal literal, ExecutionContext ctx) {
            PropertyPlaceholders placeholders = PLACEHOLDERS.get(getCursor()).orElse(null);
            return placeholders != null ? visitPlaceholders(placeholders, ctx) : literal;
        }

        @Override
        public J visitBlock(J.Block block, ExecutionContext ctx) {
            J.Block b = (J.Block) super.visitBlock(block, ctx);
            Cursor blockCursor = cursor(b);
            List<Statement> statements = new ArrayList<>();
            for (Statement statement : b.getStatements()) {
                DynamicPropertyRegistration registration = statement instanceof J.MethodInvocation
                        ? REGISTRATIONS.get(new Cursor(blockCursor, statement)).orElse(null)
                        : null;
                if (registration == null || !removeRegistration(registration, ctx)) {
                    statements.add(statement);
                }
            }
            return statements.size() == b.getStatements().size() ? b : b.withStatements(statements);
        }

        @Override
        public J visitMethodInvocation(J.MethodInvocation method, ExecutionContext ctx) {
            J m = super.visitMethodInvocation(method, ctx);
            DynamicPropertyRegistration registration = m instanceof J.MethodInvocation invocation
                    ? REGISTRATIONS.get(cursor(invocation)).orElse(null)
                    : null;
            return registration != null ? visitRegistration(registration, ctx) : m;
        }

    }

}
