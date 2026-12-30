package org.praxisplatform.testkit.architecture;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.praxisplatform.testkit.ConformanceReport;
import org.praxisplatform.testkit.ConformanceViolation;
import org.praxisplatform.testkit.JavaSourceScanner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Conformance gate verifying modular architecture boundaries and SPI conventions:
 * <ul>
 *   <li><b>{@code ARCH-001}:</b> forbids cross-module dependencies into {@code ..internal..}</li>
 *   <li><b>{@code ARCH-002}:</b> isolates {@code platform} from other application modules and
 *       {@code bootstrap} from domain modules outside {@code platform}/{@code bootstrap}</li>
 *   <li><b>{@code ARCH-003}:</b> enforces {@code @Component}, forbids {@code @Configuration}/{@code @Bean},
 *       and requires unique explicit {@code @Order} values across {@code *Contributor} implementations</li>
 *   <li><b>{@code ARCH-004}:</b> optional JSpecify {@code @NullMarked} package enforcement and
 *       {@code @SuppressWarnings("...NullAway...")} ban</li>
 *   <li><b>{@code ARCH-005}:</b> optional ban on wildcard imports across main/test source roots</li>
 * </ul>
 */
public final class PraxisModularSpiConformanceGate {

    private static final String PILLAR = "architecture";
    private static final Pattern WILDCARD_IMPORT =
            Pattern.compile("\\bimport\\s+(?:static\\s+)?[A-Za-z0-9_.$]+\\.\\*\\s*;");
    private static final Pattern NULLAWAY_SUPPRESSION =
            Pattern.compile("@SuppressWarnings\\s*\\([^)]*NullAway", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern NULL_MARKED_IMPORT =
            Pattern.compile("^\\s*import\\s+org\\.jspecify\\.annotations\\.NullMarked\\s*;\\s*$", Pattern.MULTILINE);
    private static final Set<String> EXCLUDED_SPRING_MARKER_INTERFACES = Set.of(
            "org.springframework.core.Ordered",
            "org.springframework.core.PriorityOrdered",
            "org.springframework.beans.factory.InitializingBean",
            "org.springframework.beans.factory.DisposableBean",
            "org.springframework.beans.factory.SmartInitializingSingleton",
            "org.springframework.context.Lifecycle",
            "org.springframework.context.Phased",
            "org.springframework.context.SmartLifecycle",
            "org.springframework.beans.factory.Aware"
    );

    private PraxisModularSpiConformanceGate() {
    }

    /** Evaluates modular boundary, contributor SPI, and source hygiene rules. */
    public static ConformanceReport evaluate(
            String basePackage,
            Path sourceRoot,
            @Nullable Path testSourceRoot,
            JavaClasses classes,
            ModularSpiGateOptions options
    ) {
        Objects.requireNonNull(basePackage, "basePackage is required");
        Objects.requireNonNull(sourceRoot, "sourceRoot is required");
        Objects.requireNonNull(classes, "classes is required");
        Objects.requireNonNull(options, "options is required");

        List<ConformanceViolation> violations = new ArrayList<>();
        String prefix = basePackage + ".";

        if (options.isRuleEnabled("ARCH-001") && options.enforceInternalIsolation()) {
            checkInternalIsolation(prefix, classes, options, violations);
        }

        if (options.isRuleEnabled("ARCH-002") && options.enforcePlatformAndBootstrapIsolation()) {
            checkPlatformAndBootstrapIsolation(prefix, classes, options, violations);
        }

        if (options.isRuleEnabled("ARCH-003") && options.enforceContributorConventions()) {
            checkContributorConventions(classes, options, violations);
        }

        if (options.isRuleEnabled("ARCH-004")) {
            if (options.requireNullMarkedPackages()) {
                checkNullMarkedPackages(basePackage, sourceRoot, options, violations);
            }
            if (options.forbidNullAwaySuppressions()) {
                checkNullAwaySuppressions(basePackage, sourceRoot, options, violations);
                if (testSourceRoot != null) {
                    checkNullAwaySuppressions(basePackage, testSourceRoot, options, violations);
                }
            }
        }

        if (options.isRuleEnabled("ARCH-005") && options.forbidWildcardImports()) {
            checkWildcardImports(basePackage, sourceRoot, options, violations);
            if (testSourceRoot != null) {
                checkWildcardImports(basePackage, testSourceRoot, options, violations);
            }
        }

        return new ConformanceReport(violations);
    }

    private static void checkInternalIsolation(
            String prefix,
            JavaClasses classes,
            ModularSpiGateOptions options,
            List<ConformanceViolation> violations
    ) {
        for (JavaClass origin : classes) {
            if (options.isClassExcluded(origin.getName(), origin.getSimpleName(), origin.getPackageName())) {
                continue;
            }
            String originModule = topLevelModule(origin.getPackageName(), prefix);
            if (originModule == null) {
                continue;
            }
            for (Dependency dep : origin.getDirectDependenciesFromSelf()) {
                JavaClass target = dep.getTargetClass();
                String targetPkg = target.getPackageName();
                String targetModule = topLevelModule(targetPkg, prefix);
                if (targetModule == null || targetModule.equals(originModule)) {
                    continue;
                }
                String internalPrefix = prefix + targetModule + ".internal";
                if (targetPkg.equals(internalPrefix) || targetPkg.startsWith(internalPrefix + ".")) {
                    violations.add(new ConformanceViolation(
                            "ARCH-001", PILLAR, origin.getName(),
                            "Cross-module access to internal type " + target.getName()
                                    + " (module '" + originModule + "' -> '" + targetModule + ".internal').",
                            "Expose a stable contract/SPI outside '.internal' and depend on that public package instead."));
                }
            }
        }
    }

    private static void checkPlatformAndBootstrapIsolation(
            String prefix,
            JavaClasses classes,
            ModularSpiGateOptions options,
            List<ConformanceViolation> violations
    ) {
        String platformMod = options.platformPackage();
        String bootstrapMod = options.bootstrapPackage();

        for (JavaClass origin : classes) {
            if (options.isClassExcluded(origin.getName(), origin.getSimpleName(), origin.getPackageName())) {
                continue;
            }
            String originModule = topLevelModule(origin.getPackageName(), prefix);
            if (originModule == null) {
                continue;
            }
            boolean isPlatform = platformMod.equals(originModule);
            boolean isBootstrap = bootstrapMod.equals(originModule);
            if (!isPlatform && !isBootstrap) {
                continue;
            }
            for (Dependency dep : origin.getDirectDependenciesFromSelf()) {
                JavaClass target = dep.getTargetClass();
                String targetModule = topLevelModule(target.getPackageName(), prefix);
                if (targetModule == null) {
                    continue;
                }
                if (isPlatform && !platformMod.equals(targetModule)) {
                    violations.add(new ConformanceViolation(
                            "ARCH-002", PILLAR, origin.getName(),
                            "Platform module '" + platformMod + "' must not depend on application module '"
                                    + targetModule + "' (" + target.getName() + ").",
                            "Invert the dependency via a neutral SPI interface inside '" + platformMod + "'."));
                }
                if (isBootstrap && !platformMod.equals(targetModule) && !bootstrapMod.equals(targetModule)) {
                    violations.add(new ConformanceViolation(
                            "ARCH-002", PILLAR, origin.getName(),
                            "Bootstrap module '" + bootstrapMod + "' must not depend on domain module '"
                                    + targetModule + "' (" + target.getName() + ").",
                            "Wire domain modules through SPI contributors discovered from '" + platformMod + "'."));
                }
            }
        }
    }

    private static void checkContributorConventions(
            JavaClasses classes,
            ModularSpiGateOptions options,
            List<ConformanceViolation> violations
    ) {
        Map<String, Map<Integer, String>> seenOrderByFamily = new HashMap<>();
        List<JavaClass> candidates = new ArrayList<>();

        for (JavaClass jc : classes) {
            if (jc.isInterface() || jc.isAnnotation() || jc.isEnum()
                    || jc.getModifiers().contains(JavaModifier.ABSTRACT)) {
                continue;
            }
            if (options.isClassExcluded(jc.getName(), jc.getSimpleName(), jc.getPackageName())) {
                continue;
            }
            boolean matches;
            if (!options.contributorInterfaces().isEmpty()) {
                matches = options.contributorInterfaces().stream().anyMatch(jc::isAssignableTo);
            } else if (jc.getSimpleName().endsWith(options.contributorSuffix())) {
                matches = options.matchContributorsBySuffixOnly() || implementsSpiInterface(jc);
            } else {
                matches = false;
            }
            if (matches) {
                candidates.add(jc);
            }
        }

        candidates.sort((a, b) -> a.getName().compareTo(b.getName()));

        for (JavaClass jc : candidates) {
            Class<?> reflected = loadClass(jc);
            if (reflected == null) {
                continue;
            }
            boolean isConfiguration = AnnotatedElementUtils.hasAnnotation(reflected, Configuration.class);
            boolean isComponent = AnnotatedElementUtils.hasAnnotation(reflected, Component.class);
            if (isConfiguration) {
                violations.add(new ConformanceViolation(
                        "ARCH-003", PILLAR, reflected.getName(),
                        "Contributor class must not be annotated with @Configuration (or meta-annotations such as @SpringBootConfiguration).",
                        "Replace @Configuration with @Component (or a non-configuration @Component stereotype) to avoid duplicate bean registration."));
            } else if (!isComponent) {
                violations.add(new ConformanceViolation(
                        "ARCH-003", PILLAR, reflected.getName(),
                        "Contributor class is missing @Component annotation.",
                        "Annotate '" + reflected.getSimpleName() + "' with @Component for deterministic Spring discovery."));
            }
            for (Method method : reflected.getDeclaredMethods()) {
                if (AnnotatedElementUtils.hasAnnotation(method, Bean.class)) {
                    violations.add(new ConformanceViolation(
                            "ARCH-003", PILLAR, reflected.getName() + "#" + method.getName(),
                            "Contributor class must not declare @Bean methods.",
                            "Move @Bean factory methods to bootstrap configuration and keep contributors focused on SPI callbacks."));
                }
            }

            if (options.requireUniqueContributorOrder()) {
                Order order = AnnotatedElementUtils.findMergedAnnotation(reflected, Order.class);
                if (order == null) {
                    violations.add(new ConformanceViolation(
                            "ARCH-003", PILLAR, reflected.getName(),
                            "Contributor class is missing explicit @Order annotation.",
                            "Add @Order(<unique-int>) to guarantee deterministic composition order."));
                } else {
                    Set<String> families = resolveSpiFamilies(reflected, options);
                    for (String family : families) {
                        Map<Integer, String> byOrder =
                                seenOrderByFamily.computeIfAbsent(family, ignored -> new LinkedHashMap<>());
                        String existing = byOrder.putIfAbsent(order.value(), reflected.getName());
                        if (existing != null && !existing.equals(reflected.getName())) {
                            violations.add(new ConformanceViolation(
                                    "ARCH-003", PILLAR, reflected.getName(),
                                    "Duplicate @Order(" + order.value() + ") for SPI family '" + family
                                            + "' (already used by " + existing + ").",
                                    "Assign distinct @Order values to every contributor implementing '" + family + "'."));
                        }
                    }
                }
            }
        }
    }

    private static Set<String> resolveSpiFamilies(Class<?> contributorClass, ModularSpiGateOptions options) {
        Set<String> families = new LinkedHashSet<>();
        for (Class<?> spi : options.contributorInterfaces()) {
            if (spi.isAssignableFrom(contributorClass)) {
                families.add(spi.getName());
            }
        }
        if (families.isEmpty()) {
            for (Class<?> type = contributorClass; type != null && type != Object.class; type = type.getSuperclass()) {
                for (Class<?> iface : type.getInterfaces()) {
                    if (isSpiInterface(iface.getName())) {
                        families.add(iface.getName());
                    }
                }
                if (!families.isEmpty()) {
                    break;
                }
            }
        }
        if (families.isEmpty()) {
            families.add("suffix:" + options.contributorSuffix());
        }
        return families;
    }

    private static boolean implementsSpiInterface(JavaClass javaClass) {
        for (JavaClass iface : javaClass.getAllRawInterfaces()) {
            if (isSpiInterface(iface.getName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSpiInterface(String fqn) {
        if (fqn.startsWith("java.") || fqn.startsWith("javax.") || fqn.startsWith("jakarta.")) {
            return false;
        }
        if (EXCLUDED_SPRING_MARKER_INTERFACES.contains(fqn)) {
            return false;
        }
        if (fqn.startsWith("org.springframework.") && fqn.endsWith("Aware")) {
            return false;
        }
        return true;
    }

    private static void checkNullMarkedPackages(
            String basePackage,
            Path sourceRoot,
            ModularSpiGateOptions options,
            List<ConformanceViolation> violations
    ) {
        Path pkgRoot = JavaSourceScanner.packageDirectory(sourceRoot, basePackage);
        if (!Files.isDirectory(pkgRoot)) {
            return;
        }
        Set<Path> packageDirs = new TreeSet<>();
        for (Path javaFile : JavaSourceScanner.listJavaFiles(pkgRoot)) {
            if (javaFile.getParent() != null) {
                packageDirs.add(javaFile.getParent());
            }
        }
        Pattern packageDecl = Pattern.compile(
                "@(?:org\\.jspecify\\.annotations\\.)?NullMarked\\b[\\s\\S]*?\\bpackage\\s+"
                        + Pattern.quote(basePackage) + "(?:\\.[A-Za-z0-9_.]+)?\\s*;");

        for (Path dir : packageDirs) {
            String rel = sourceRoot.relativize(dir).toString().replace('\\', '.').replace('/', '.');
            if (options.isPackageExcluded(rel)) {
                continue;
            }
            Path packageInfo = dir.resolve("package-info.java");
            if (!Files.isRegularFile(packageInfo)) {
                violations.add(new ConformanceViolation(
                        "ARCH-004", PILLAR, rel,
                        "Package is missing package-info.java declaring @NullMarked.",
                        "Create package-info.java annotated with @org.jspecify.annotations.NullMarked."));
                continue;
            }
            String content = JavaSourceScanner.stripComments(JavaSourceScanner.readUtf8(packageInfo));
            boolean hasAnnotation = packageDecl.matcher(content).find();
            boolean hasFqn = content.contains("@org.jspecify.annotations.NullMarked");
            boolean hasImport = NULL_MARKED_IMPORT.matcher(content).find();
            if (!hasAnnotation || (!hasFqn && !hasImport)) {
                violations.add(new ConformanceViolation(
                        "ARCH-004", PILLAR, packageInfo.toString(),
                        "package-info.java does not declare JSpecify @NullMarked on the package.",
                        "Annotate the package declaration with @org.jspecify.annotations.NullMarked."));
            }
        }
    }

    private static void checkNullAwaySuppressions(
            String basePackage,
            Path sourceRoot,
            ModularSpiGateOptions options,
            List<ConformanceViolation> violations
    ) {
        Path pkgRoot = JavaSourceScanner.packageDirectory(sourceRoot, basePackage);
        for (Path file : JavaSourceScanner.listJavaFiles(pkgRoot)) {
            String pkg = relativePackage(sourceRoot, file);
            if (options.isPackageExcluded(pkg)) {
                continue;
            }
            String raw = JavaSourceScanner.readUtf8(file);
            String noComments = JavaSourceScanner.stripComments(raw);
            String masked = JavaSourceScanner.stripCommentsAndStringLiterals(raw);
            Matcher matcher = NULLAWAY_SUPPRESSION.matcher(noComments);
            while (matcher.find()) {
                int start = matcher.start();
                if (start >= masked.length() || masked.charAt(start) != '@') {
                    continue;
                }
                int line = JavaSourceScanner.lineNumberAt(noComments, start);
                violations.add(new ConformanceViolation(
                        "ARCH-004", PILLAR, file + ":" + line,
                        "Forbidden @SuppressWarnings(\"NullAway\") suppression detected.",
                        "Fix nullability explicitly using @Nullable or null guards instead of suppressing NullAway."));
            }
        }
    }

    private static void checkWildcardImports(
            String basePackage,
            Path sourceRoot,
            ModularSpiGateOptions options,
            List<ConformanceViolation> violations
    ) {
        Path pkgRoot = JavaSourceScanner.packageDirectory(sourceRoot, basePackage);
        for (Path file : JavaSourceScanner.listJavaFiles(pkgRoot)) {
            String pkg = relativePackage(sourceRoot, file);
            if (options.isPackageExcluded(pkg)) {
                continue;
            }
            String content = JavaSourceScanner.stripCommentsAndStringLiterals(JavaSourceScanner.readUtf8(file));
            Matcher matcher = WILDCARD_IMPORT.matcher(content);
            while (matcher.find()) {
                int line = JavaSourceScanner.lineNumberAt(content, matcher.start());
                violations.add(new ConformanceViolation(
                        "ARCH-005", PILLAR, file + ":" + line,
                        "Wildcard import forbidden: " + matcher.group().trim(),
                        "Replace wildcard import with explicit single-type or static imports."));
            }
        }
    }

    private static @Nullable String topLevelModule(String packageName, String prefix) {
        if (!packageName.startsWith(prefix)) {
            return null;
        }
        String remainder = packageName.substring(prefix.length());
        if (remainder.isEmpty()) {
            return null;
        }
        int dot = remainder.indexOf('.');
        return dot >= 0 ? remainder.substring(0, dot) : remainder;
    }

    private static String relativePackage(Path root, Path javaFile) {
        Path parent = javaFile.getParent();
        if (parent == null) {
            return "";
        }
        return root.relativize(parent).toString().replace('\\', '.').replace('/', '.');
    }

    private static @Nullable Class<?> loadClass(JavaClass javaClass) {
        try {
            return Class.forName(
                    javaClass.getName(),
                    false,
                    Thread.currentThread().getContextClassLoader() != null
                            ? Thread.currentThread().getContextClassLoader()
                            : PraxisModularSpiConformanceGate.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError ex) {
            return null;
        }
    }
}
