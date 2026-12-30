package org.praxisplatform.testkit.metadata;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import java.beans.Introspector;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.praxisplatform.testkit.ConformanceReport;
import org.praxisplatform.testkit.ConformanceViolation;
import org.praxisplatform.uischema.annotation.ApiResource;
import org.praxisplatform.uischema.annotation.CalculationMemory;
import org.praxisplatform.uischema.annotation.FilterCriterion;
import org.praxisplatform.uischema.annotation.MicroVisualization;
import org.praxisplatform.uischema.annotation.QuickFilter;
import org.praxisplatform.uischema.annotation.ResourceIdentity;
import org.praxisplatform.uischema.annotation.UiOption;
import org.praxisplatform.uischema.controller.base.AbstractResourceQueryController;
import org.praxisplatform.uischema.extension.annotation.UISchema;
import org.praxisplatform.uischema.filter.annotation.Filterable;
import org.praxisplatform.uischema.validation.PraxisExpressionStaticValidator;
import org.springframework.core.ResolvableType;
import org.springframework.core.annotation.AnnotatedElementUtils;

/**
 * Conformance gate verifying Praxis metadata contracts across {@link ApiResource} controllers
 * and DTO classes:
 * <ul>
 *   <li><b>{@code META-001}:</b> non-blank unique {@code @ApiResource(resourceKey = ...)}</li>
 *   <li><b>{@code META-002}:</b> {@code @ResourceIdentity} parity between controller and
 *       {@code ResponseDTO}, field existence, and no overlap between primary identity fields and
 *       {@code metadataFields}</li>
 *   <li><b>{@code META-003}:</b> {@code @QuickFilter} typed criteria vs {@code @Filterable},
 *       concise labels, lowercase {@code snake_case} icons, single {@code defaultActive}, and ban
 *       on deprecated raw JSON {@code filter}</li>
 *   <li><b>{@code META-004}:</b> {@code @UISchema} editorial hygiene (concise labels, lowercase
 *       {@code snake_case} Material icons, ban on deprecated stringified {@code options}, and
 *       {@code @UiOption} hygiene)</li>
 *   <li><b>{@code META-005}:</b> {@code @MicroVisualization} and {@code @CalculationMemory}
 *       static expression checks via {@link PraxisExpressionStaticValidator}</li>
 * </ul>
 */
public final class PraxisMetadataConformanceGate {

    private static final String PILLAR = "metadata";
    private static final Pattern LOWER_SNAKE_ICON = Pattern.compile("^[a-z][a-z0-9_]*$");

    private PraxisMetadataConformanceGate() {
    }

    /** Evaluates metadata conformance against all imported classes in {@code basePackage}. */
    public static ConformanceReport evaluate(
            String basePackage,
            JavaClasses classes,
            MetadataGateOptions options
    ) {
        Objects.requireNonNull(basePackage, "basePackage is required");
        Objects.requireNonNull(classes, "classes is required");
        Objects.requireNonNull(options, "options is required");

        List<ConformanceViolation> violations = new ArrayList<>();
        Map<String, Class<?>> resourceKeys = new LinkedHashMap<>();
        Set<Class<?>> dtoCandidates = new LinkedHashSet<>();

        for (JavaClass javaClass : classes) {
            if (javaClass.isInterface() || javaClass.isAnnotation() || javaClass.isEnum()) {
                continue;
            }
            Class<?> reflected = loadClass(javaClass);
            if (reflected == null || options.isClassExcluded(reflected)) {
                continue;
            }
            if (isDtoCandidate(reflected)) {
                dtoCandidates.add(reflected);
            }
            ApiResource apiResource = AnnotatedElementUtils.findMergedAnnotation(reflected, ApiResource.class);
            if (apiResource == null) {
                continue;
            }
            String resourceKey = apiResource.resourceKey() == null ? "" : apiResource.resourceKey().trim();
            if (!resourceKey.isEmpty() && options.excludedResourceKeys().contains(resourceKey)) {
                continue;
            }

            // META-001: unique non-blank resourceKey
            if (options.isRuleEnabled("META-001")) {
                if (resourceKey.isEmpty()) {
                    violations.add(new ConformanceViolation(
                            "META-001", PILLAR, reflected.getName(),
                            "@ApiResource declares a blank resourceKey.",
                            "Set a stable non-blank @ApiResource(resourceKey = \"domain.resource\")."));
                } else {
                    Class<?> existing = resourceKeys.putIfAbsent(resourceKey, reflected);
                    if (existing != null) {
                        violations.add(new ConformanceViolation(
                                "META-001", PILLAR, reflected.getName(),
                                "Duplicate @ApiResource(resourceKey = \"" + resourceKey
                                        + "\") also declared by " + existing.getName() + ".",
                                "Assign a unique resourceKey per @ApiResource controller."));
                    }
                }
            }

            Class<?> responseDto = resolveControllerGeneric(reflected, 0);
            Class<?> filterDto = resolveControllerGeneric(reflected, 2);
            if (responseDto != null && !options.isClassExcluded(responseDto)) {
                dtoCandidates.add(responseDto);
            }
            if (filterDto != null && !options.isClassExcluded(filterDto)) {
                dtoCandidates.add(filterDto);
            }

            // META-002: @ResourceIdentity parity & field checks
            if (options.isRuleEnabled("META-002")) {
                checkResourceIdentity(reflected, apiResource, responseDto, options, violations);
            }

            // META-003: @QuickFilter checks
            if (options.isRuleEnabled("META-003")) {
                checkQuickFilters(reflected, apiResource, filterDto, options, violations);
            }
        }

        // META-004: @UISchema editorial hygiene
        if (options.isRuleEnabled("META-004")) {
            for (Class<?> dto : dtoCandidates) {
                if (!options.isClassExcluded(dto)) {
                    checkUiSchemaHygiene(dto, options, violations);
                }
            }
        }

        // META-005: @MicroVisualization and @CalculationMemory expressions
        if (options.isRuleEnabled("META-005") && options.validateExpressions()) {
            List<Class<?>> exprTargets = dtoCandidates.stream()
                    .filter(PraxisMetadataConformanceGate::hasExpressionAnnotations)
                    .toList();
            if (!exprTargets.isEmpty()) {
                PraxisExpressionStaticValidator validator = new PraxisExpressionStaticValidator();
                for (Class<?> dto : exprTargets) {
                    try {
                        List<String> errors = validator.validateDtoClasses(List.of(dto), false);
                        for (String error : errors) {
                            violations.add(new ConformanceViolation(
                                    "META-005", PILLAR, dto.getName(),
                                    error,
                                    "Fix the @MicroVisualization/@CalculationMemory expression to reference real ResponseDTO properties without duplicate base/addition expressions."));
                        }
                    } catch (RuntimeException ex) {
                        String detail = ex.getMessage() == null || ex.getMessage().isBlank()
                                ? ex.getClass().getSimpleName()
                                : ex.getMessage();
                        violations.add(new ConformanceViolation(
                                "META-005", PILLAR, dto.getName(),
                                "Failed to resolve/validate DTO schema expressions: " + detail,
                                "Ensure @MicroVisualization/@CalculationMemory metadata (such as fallbackText) and @DomainLineage/@DomainGovernance annotations are valid for OpenAPI resolution."));
                    }
                }
            }
        }

        return new ConformanceReport(violations);
    }

    private static void checkResourceIdentity(
            Class<?> controller,
            ApiResource apiResource,
            @Nullable Class<?> responseDto,
            MetadataGateOptions options,
            List<ConformanceViolation> violations
    ) {
        ResourceIdentity controllerId = AnnotatedElementUtils.findMergedAnnotation(controller, ResourceIdentity.class);
        if (controllerId == null && isIdentityConfigured(apiResource.identity())) {
            controllerId = apiResource.identity();
        }
        ResourceIdentity dtoId = responseDto == null
                ? null
                : AnnotatedElementUtils.findMergedAnnotation(responseDto, ResourceIdentity.class);

        if (options.requireResourceIdentityOnAllResources() && controllerId == null && dtoId == null) {
            violations.add(new ConformanceViolation(
                    "META-002", PILLAR, controller.getName(),
                    "@ApiResource is missing @ResourceIdentity declaration.",
                    "Declare @ResourceIdentity on ResponseDTO (recommended single source) or on @ApiResource."));
            return;
        }

        if (responseDto != null) {
            if (options.requireControllerAndDtoIdentityParity() && (controllerId != null || dtoId != null)) {
                if (controllerId == null || dtoId == null || !identitiesEqual(controllerId, dtoId)) {
                    violations.add(new ConformanceViolation(
                            "META-002", PILLAR, controller.getName() + " <-> " + responseDto.getName(),
                            "@ResourceIdentity must be declared identically on both @ApiResource and ResponseDTO.",
                            "Keep keyField, titleField, subtitleField, avatarField, metadataFields, and displayLabelField identical on both types."));
                }
            } else if (options.requireResourceIdentityParity() && controllerId != null && dtoId != null) {
                if (!identitiesEqual(controllerId, dtoId)) {
                    violations.add(new ConformanceViolation(
                            "META-002", PILLAR, controller.getName() + " <-> " + responseDto.getName(),
                            "@ResourceIdentity differs between @ApiResource and ResponseDTO.",
                            "Declare @ResourceIdentity only on ResponseDTO (canonical single source) or keep both identical."));
                }
            }

            Set<String> dtoProps = collectPropertyNames(responseDto);
            if (dtoId != null) {
                validateIdentityFields(responseDto.getName(), dtoId, dtoProps, violations);
            }
            if (controllerId != null && (dtoId == null || !identitiesEqual(controllerId, dtoId))) {
                validateIdentityFields(
                        dtoId == null ? responseDto.getName() : controller.getName(),
                        controllerId,
                        dtoProps,
                        violations);
            }
        } else if (controllerId != null) {
            validateIdentityFields(controller.getName(), controllerId, null, violations);
        }
    }

    private static boolean isIdentityConfigured(ResourceIdentity identity) {
        return !identity.keyField().isBlank()
                || !identity.titleField().isBlank()
                || !identity.subtitleField().isBlank()
                || !identity.avatarField().isBlank()
                || identity.metadataFields().length > 0
                || !identity.displayLabelField().isBlank();
    }

    private static void validateIdentityFields(
            String location,
            ResourceIdentity identity,
            @Nullable Set<String> dtoProps,
            List<ConformanceViolation> violations
    ) {
        String keyField = identity.keyField() == null ? "" : identity.keyField().trim();
        if (keyField.isEmpty()) {
            violations.add(new ConformanceViolation(
                    "META-002", PILLAR, location,
                    "@ResourceIdentity keyField must not be blank.",
                    "Set keyField to a stable identifier property."));
        }
        String titleField = identity.titleField() == null ? "" : identity.titleField().trim();
        if (titleField.isEmpty()) {
            violations.add(new ConformanceViolation(
                    "META-002", PILLAR, location,
                    "@ResourceIdentity titleField must not be blank.",
                    "Set titleField to the primary display title property."));
        }

        Set<String> primary = new LinkedHashSet<>();
        for (String field : List.of(identity.keyField(), identity.titleField(), identity.subtitleField())) {
            String trimmed = field == null ? "" : field.trim();
            if (!trimmed.isEmpty()) {
                primary.add(trimmed);
                if (dtoProps != null && !dtoProps.contains(trimmed)) {
                    violations.add(new ConformanceViolation(
                            "META-002", PILLAR, location,
                            "@ResourceIdentity references unknown property '" + trimmed + "'.",
                            "Reference an existing property on the ResponseDTO."));
                }
            }
        }
        String avatar = identity.avatarField() == null ? "" : identity.avatarField().trim();
        if (!avatar.isEmpty() && dtoProps != null && !dtoProps.contains(avatar)) {
            violations.add(new ConformanceViolation(
                    "META-002", PILLAR, location,
                    "@ResourceIdentity avatarField references unknown property '" + avatar + "'.",
                    "Reference an existing property on the ResponseDTO."));
        }
        String displayLabel = identity.displayLabelField() == null ? "" : identity.displayLabelField().trim();
        if (!displayLabel.isEmpty() && dtoProps != null && !dtoProps.contains(displayLabel)) {
            violations.add(new ConformanceViolation(
                    "META-002", PILLAR, location,
                    "@ResourceIdentity displayLabelField references unknown property '" + displayLabel + "'.",
                    "Reference an existing property on the ResponseDTO."));
        }
        Set<String> seenMeta = new LinkedHashSet<>();
        for (String meta : identity.metadataFields()) {
            String trimmed = meta == null ? "" : meta.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (primary.contains(trimmed)) {
                violations.add(new ConformanceViolation(
                        "META-002", PILLAR, location,
                        "@ResourceIdentity metadataFields repeats primary identity field '" + trimmed + "'.",
                        "Remove keyField/titleField/subtitleField duplicates from metadataFields."));
            }
            if (!seenMeta.add(trimmed)) {
                violations.add(new ConformanceViolation(
                        "META-002", PILLAR, location,
                        "@ResourceIdentity metadataFields duplicates '" + trimmed + "'.",
                        "List each metadata field only once."));
            }
            if (dtoProps != null && !dtoProps.contains(trimmed)) {
                violations.add(new ConformanceViolation(
                        "META-002", PILLAR, location,
                        "@ResourceIdentity metadataFields references unknown property '" + trimmed + "'.",
                        "Reference an existing property on the ResponseDTO."));
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static void checkQuickFilters(
            Class<?> controller,
            ApiResource apiResource,
            @Nullable Class<?> filterDto,
            MetadataGateOptions options,
            List<ConformanceViolation> violations
    ) {
        QuickFilter[] filters = apiResource.quickFilters();
        if (filters == null || filters.length == 0) {
            return;
        }
        Set<String> filterableProps = filterDto == null ? Set.of() : collectFilterablePropertyNames(filterDto);
        Set<String> seenIds = new LinkedHashSet<>();
        int defaultActiveCount = 0;

        for (QuickFilter qf : filters) {
            String id = qf.id() == null ? "" : qf.id().trim();
            String loc = controller.getName() + "#@QuickFilter(" + (id.isEmpty() ? "<blank>" : id) + ")";
            if (id.isEmpty()) {
                violations.add(new ConformanceViolation(
                        "META-003", PILLAR, loc,
                        "@QuickFilter id must not be blank.",
                        "Provide a stable non-blank id."));
            } else if (!seenIds.add(id)) {
                violations.add(new ConformanceViolation(
                        "META-003", PILLAR, loc,
                        "Duplicate @QuickFilter id '" + id + "' on the same @ApiResource.",
                        "Ensure every @QuickFilter id is unique within the resource."));
            }

            if (qf.defaultActive()) {
                defaultActiveCount++;
            }

            String rawFilter = qf.filter() == null ? "" : qf.filter().trim();
            if (!rawFilter.isEmpty()) {
                violations.add(new ConformanceViolation(
                        "META-003", PILLAR, loc,
                        "Deprecated raw @QuickFilter(filter = \"...\") is forbidden.",
                        "Replace raw JSON/expression filter with typed criteria = {@FilterCriterion(...)}."));
            }

            checkLabel("META-003", loc, "@QuickFilter label", qf.label(), options.maxLabelLength(), violations);
            checkIcon("META-003", loc, "@QuickFilter icon", qf.icon(), violations);

            for (FilterCriterion criterion : qf.criteria()) {
                String field = criterion.field() == null ? "" : criterion.field().trim();
                if (field.isEmpty()) {
                    violations.add(new ConformanceViolation(
                            "META-003", PILLAR, loc,
                            "@FilterCriterion field must not be blank.",
                            "Specify a @Filterable field name from the resource FilterDTO."));
                    continue;
                }
                boolean hasValue = criterion.values().length > 0
                        || criterion.bool().length > 0
                        || criterion.number().length > 0
                        || criterion.decimal().length > 0;
                if (!hasValue) {
                    violations.add(new ConformanceViolation(
                            "META-003", PILLAR, loc + "." + field,
                            "@FilterCriterion has no typed value (values/bool/number/decimal).",
                            "Declare at least one typed literal value."));
                }
                if (filterDto != null && !filterableProps.contains(field)) {
                    violations.add(new ConformanceViolation(
                            "META-003", PILLAR, loc + "." + field,
                            "@QuickFilter criterion targets '" + field + "', which is not @Filterable on "
                                    + filterDto.getSimpleName() + ".",
                            "Annotate '" + field + "' with @Filterable on " + filterDto.getSimpleName()
                                    + " or fix the criterion field name."));
                }
            }
        }
        if (defaultActiveCount > 1) {
            violations.add(new ConformanceViolation(
                    "META-003", PILLAR, controller.getName(),
                    "Multiple @QuickFilter entries declare defaultActive = true (" + defaultActiveCount + ").",
                    "Keep defaultActive = true on at most one @QuickFilter per resource."));
        }
    }

    @SuppressWarnings("deprecation")
    private static void checkUiSchemaHygiene(
            Class<?> dto,
            MetadataGateOptions options,
            List<ConformanceViolation> violations
    ) {
        Set<String> checkedMembers = new LinkedHashSet<>();
        for (Class<?> type = dto; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                UISchema ui = field.getAnnotation(UISchema.class);
                if (ui != null && checkedMembers.add("field:" + type.getName() + "." + field.getName())) {
                    validateUiSchema(dto.getName() + "." + field.getName(), ui, options, violations);
                }
            }
            if (type.isRecord()) {
                for (RecordComponent component : type.getRecordComponents()) {
                    UISchema ui = component.getAnnotation(UISchema.class);
                    if (ui != null && checkedMembers.add("record:" + type.getName() + "." + component.getName())) {
                        validateUiSchema(dto.getName() + "." + component.getName(), ui, options, violations);
                    }
                }
            }
            for (Method method : type.getDeclaredMethods()) {
                UISchema ui = method.getAnnotation(UISchema.class);
                if (ui != null && checkedMembers.add("method:" + type.getName() + "." + method.getName())) {
                    validateUiSchema(dto.getName() + "#" + method.getName(), ui, options, violations);
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static void validateUiSchema(
            String location,
            UISchema ui,
            MetadataGateOptions options,
            List<ConformanceViolation> violations
    ) {
        checkLabel("META-004", location, "@UISchema label", ui.label(), options.maxLabelLength(), violations);
        checkIcon("META-004", location, "@UISchema icon", ui.icon(), violations);
        checkIcon("META-004", location, "@UISchema iconTrue", ui.iconTrue(), violations);
        checkIcon("META-004", location, "@UISchema iconFalse", ui.iconFalse(), violations);

        if (ui.options() != null && !ui.options().isBlank()) {
            violations.add(new ConformanceViolation(
                    "META-004", PILLAR, location,
                    "Deprecated stringified @UISchema(options = \"...\") is forbidden.",
                    "Use typed optionItems = {@UiOption(...)} or optionEnum = MyEnum.class."));
        }

        Set<String> optionValues = new LinkedHashSet<>();
        for (UiOption opt : ui.optionItems()) {
            String value = opt.value() == null ? "" : opt.value().trim();
            if (value.isEmpty()) {
                violations.add(new ConformanceViolation(
                        "META-004", PILLAR, location,
                        "@UiOption declares a blank value.",
                        "Provide a non-blank wire value for every @UiOption."));
            } else if (!optionValues.add(value)) {
                violations.add(new ConformanceViolation(
                        "META-004", PILLAR, location,
                        "Duplicate @UiOption value '" + value + "'.",
                        "Keep every @UiOption value unique."));
            }
            checkLabel("META-004", location + "[option=" + value + "]", "@UiOption label",
                    opt.label(), options.maxLabelLength(), violations);
            checkIcon("META-004", location + "[option=" + value + "]", "@UiOption icon",
                    opt.icon(), violations);
        }
    }

    private static void checkLabel(
            String ruleId,
            String location,
            String labelKind,
            @Nullable String rawLabel,
            int maxLength,
            List<ConformanceViolation> violations
    ) {
        if (rawLabel == null || rawLabel.isBlank()) {
            return;
        }
        String label = rawLabel.trim();
        if (label.length() > maxLength) {
            violations.add(new ConformanceViolation(
                    ruleId, PILLAR, location,
                    labelKind + " exceeds " + maxLength + " characters (" + label.length() + "): \"" + label + "\".",
                    "Use a concise 1–4 word UI label and move full sentences to @Schema(description = ...)."));
        }
        if (label.endsWith(".")) {
            violations.add(new ConformanceViolation(
                    ruleId, PILLAR, location,
                    labelKind + " must not end with a period: \"" + label + "\".",
                    "Remove the trailing period from the UI label."));
        }
    }

    private static void checkIcon(
            String ruleId,
            String location,
            String iconKind,
            @Nullable String rawIcon,
            List<ConformanceViolation> violations
    ) {
        if (rawIcon == null || rawIcon.isBlank()) {
            return;
        }
        String icon = rawIcon.trim();
        if (!LOWER_SNAKE_ICON.matcher(icon).matches()) {
            violations.add(new ConformanceViolation(
                    ruleId, PILLAR, location,
                    iconKind + " '" + icon + "' is not a valid lowercase snake_case Material icon ligature.",
                    "Use lowercase snake_case matching ^[a-z][a-z0-9_]*$ (for example \"account_balance\")."));
        }
    }

    private static boolean identitiesEqual(ResourceIdentity a, ResourceIdentity b) {
        return Objects.equals(a.keyField().trim(), b.keyField().trim())
                && Objects.equals(a.titleField().trim(), b.titleField().trim())
                && Objects.equals(a.subtitleField().trim(), b.subtitleField().trim())
                && Objects.equals(a.avatarField().trim(), b.avatarField().trim())
                && Objects.equals(a.displayLabelField().trim(), b.displayLabelField().trim())
                && Arrays.equals(
                        Arrays.stream(a.metadataFields()).map(String::trim).toArray(String[]::new),
                        Arrays.stream(b.metadataFields()).map(String::trim).toArray(String[]::new));
    }

    private static Set<String> collectPropertyNames(Class<?> dto) {
        Set<String> names = new LinkedHashSet<>();
        for (Class<?> type = dto; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                    names.add(field.getName());
                }
            }
            if (type.isRecord()) {
                for (RecordComponent component : type.getRecordComponents()) {
                    names.add(component.getName());
                }
            }
            for (Method method : type.getDeclaredMethods()) {
                if (Modifier.isStatic(method.getModifiers()) || method.getParameterCount() != 0) {
                    continue;
                }
                String name = method.getName();
                if (name.startsWith("get") && name.length() > 3 && !name.equals("getClass")) {
                    names.add(Introspector.decapitalize(name.substring(3)));
                } else if (name.startsWith("is") && name.length() > 2
                        && (method.getReturnType() == boolean.class || method.getReturnType() == Boolean.class)) {
                    names.add(Introspector.decapitalize(name.substring(2)));
                }
            }
        }
        return names;
    }

    private static Set<String> collectFilterablePropertyNames(Class<?> filterDto) {
        Set<String> names = new LinkedHashSet<>();
        for (Class<?> type = filterDto; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.isAnnotationPresent(Filterable.class)) {
                    names.add(field.getName());
                }
            }
            if (type.isRecord()) {
                for (RecordComponent component : type.getRecordComponents()) {
                    if (component.isAnnotationPresent(Filterable.class)) {
                        names.add(component.getName());
                    }
                }
            }
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Filterable.class)) {
                    String name = method.getName();
                    if (name.startsWith("get") && name.length() > 3) {
                        names.add(Introspector.decapitalize(name.substring(3)));
                    } else if (name.startsWith("is") && name.length() > 2) {
                        names.add(Introspector.decapitalize(name.substring(2)));
                    } else {
                        names.add(name);
                    }
                }
            }
        }
        return names;
    }

    private static boolean hasExpressionAnnotations(Class<?> dto) {
        if (dto.isAnnotationPresent(CalculationMemory.class)) {
            return true;
        }
        for (Class<?> type = dto; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.isAnnotationPresent(MicroVisualization.class)) {
                    return true;
                }
            }
            if (type.isRecord()) {
                for (RecordComponent component : type.getRecordComponents()) {
                    if (component.isAnnotationPresent(MicroVisualization.class)) {
                        return true;
                    }
                }
            }
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(MicroVisualization.class)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isDtoCandidate(Class<?> type) {
        if (type.isAnnotationPresent(ResourceIdentity.class) || type.isAnnotationPresent(CalculationMemory.class)) {
            return true;
        }
        String simple = type.getSimpleName();
        if (simple.endsWith("DTO") || simple.endsWith("Dto")) {
            return true;
        }
        for (Field field : type.getDeclaredFields()) {
            if (field.isAnnotationPresent(UISchema.class) || field.isAnnotationPresent(MicroVisualization.class)) {
                return true;
            }
        }
        if (type.isRecord()) {
            for (RecordComponent component : type.getRecordComponents()) {
                if (component.isAnnotationPresent(UISchema.class)
                        || component.isAnnotationPresent(MicroVisualization.class)) {
                    return true;
                }
            }
        }
        for (Method method : type.getDeclaredMethods()) {
            if (method.isAnnotationPresent(UISchema.class) || method.isAnnotationPresent(MicroVisualization.class)) {
                return true;
            }
        }
        return false;
    }

    private static @Nullable Class<?> resolveControllerGeneric(Class<?> controllerClass, int index) {
        if (!AbstractResourceQueryController.class.isAssignableFrom(controllerClass)) {
            return null;
        }
        Class<?> resolved = ResolvableType.forClass(controllerClass)
                .as(AbstractResourceQueryController.class)
                .getGeneric(index)
                .resolve();
        return (resolved == null || resolved == Object.class) ? null : resolved;
    }

    private static @Nullable Class<?> loadClass(JavaClass javaClass) {
        try {
            return Class.forName(
                    javaClass.getName(),
                    false,
                    Thread.currentThread().getContextClassLoader() != null
                            ? Thread.currentThread().getContextClassLoader()
                            : PraxisMetadataConformanceGate.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError ex) {
            return null;
        }
    }
}
