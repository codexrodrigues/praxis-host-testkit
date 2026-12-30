package org.praxisplatform.testkit;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.praxisplatform.testkit.fixtures.broken.identity.InvalidMetadataIdentityFixtures;
import org.praxisplatform.testkit.fixtures.broken.metadata.BrokenMetadataFixtures;
import org.praxisplatform.testkit.fixtures.metadata.MetadataAlignmentFixtures;
import org.praxisplatform.testkit.metadata.MetadataGateOptions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PraxisMetadataConformanceGateTest {

    private static final String BROKEN_PACKAGE = BrokenMetadataFixtures.class.getPackageName();

    @Test
    void detectsBlankAndDuplicateResourceKeys() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(BROKEN_PACKAGE)
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .excludeRuleIds(Set.of("META-002", "META-003", "META-004", "META-005")))
                .evaluate();

        List<ConformanceViolation> meta001 = report.violationsForRule("META-001");
        assertTrue(meta001.stream().anyMatch(v -> v.message().contains("blank resourceKey")), report::formatSummary);
        assertTrue(meta001.stream().anyMatch(v -> v.message().contains("Duplicate @ApiResource")), report::formatSummary);
    }

    @Test
    void detectsResourceIdentityMismatchAndBadFields() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(BROKEN_PACKAGE)
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .excludeRuleIds(Set.of("META-001", "META-003", "META-004", "META-005")))
                .evaluate();

        List<ConformanceViolation> meta002 = report.violationsForRule("META-002");
        assertFalse(meta002.isEmpty(), report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v -> v.location().contains("IdentityMismatchController")),
                report::formatSummary);
    }

    @Test
    void detectsQuickFilterRawJsonUnknownCriterionIconLabelAndMultipleDefaults() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(BROKEN_PACKAGE)
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .excludeRuleIds(Set.of("META-001", "META-002", "META-004", "META-005")))
                .evaluate();

        List<ConformanceViolation> meta003 = report.violationsForRule("META-003");
        assertTrue(meta003.stream().anyMatch(v -> v.message().contains("raw JSON") || v.message().contains("filter")),
                report::formatSummary);
        assertTrue(meta003.stream().anyMatch(v -> v.message().contains("ghostField")),
                report::formatSummary);
        assertTrue(meta003.stream().anyMatch(v -> v.message().contains("BadIcon") || v.message().contains("snake_case")),
                report::formatSummary);
        assertTrue(meta003.stream().anyMatch(v -> v.message().contains("defaultActive")),
                report::formatSummary);
        assertTrue(meta003.stream().anyMatch(v -> v.message().contains("label") || v.message().contains("length")),
                report::formatSummary);
    }

    @Test
    void detectsUiSchemaEditorialViolationsAndDeprecatedOptions() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(BROKEN_PACKAGE)
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .excludeRuleIds(Set.of("META-001", "META-002", "META-003", "META-005")))
                .evaluate();

        List<ConformanceViolation> meta004 = report.violationsForRule("META-004");
        assertTrue(meta004.stream().anyMatch(v -> v.message().contains("BadIcon") || v.message().contains("snake_case")),
                report::formatSummary);
        assertTrue(meta004.stream().anyMatch(v -> v.message().contains("period") || v.message().contains("trailing")),
                report::formatSummary);
        assertTrue(meta004.stream().anyMatch(v -> v.message().contains("options")),
                report::formatSummary);
        assertTrue(meta004.stream().anyMatch(v -> v.message().contains("Duplicate") || v.message().contains("DUP")),
                report::formatSummary);
        assertTrue(meta004.stream().anyMatch(v ->
                        v.location().contains("RecordWithoutSuffix")),
                report::formatSummary);
        assertTrue(meta004.stream().anyMatch(v ->
                        v.location().contains("GetterModelWithoutSuffix")),
                report::formatSummary);
    }

    @Test
    void detectsInvalidMicroVisualizationExpression() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(BROKEN_PACKAGE)
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .excludeRuleIds(Set.of("META-001", "META-002", "META-003", "META-004")))
                .evaluate();

        List<ConformanceViolation> meta005 = report.violationsForRule("META-005");
        assertTrue(meta005.stream().anyMatch(v ->
                        v.location().equals(BrokenMetadataFixtures.BadExpressionResponseDTO.class.getName())
                                && v.message().contains("doesNotExist")),
                report::formatSummary);
        assertTrue(meta005.stream().anyMatch(v ->
                        v.location().equals(BrokenMetadataFixtures.MissingFallbackMicroVisDTO.class.getName())
                                && v.message().contains("fallbackText")),
                report::formatSummary);
    }

    @Test
    void allowlistsExcludeTargetedClassesAndResourceKeys() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(BROKEN_PACKAGE)
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .excludeResourceKeys(Set.of(
                                "broken.dup",
                                "broken.identity",
                                "broken.quickfilter"))
                        .excludeClasses(Set.of(
                                BrokenMetadataFixtures.BlankKeyController.class.getName(),
                                BrokenMetadataFixtures.BadUiSchemaResponseDTO.class.getName(),
                                BrokenMetadataFixtures.BadExpressionResponseDTO.class.getName(),
                                BrokenMetadataFixtures.MissingFallbackMicroVisDTO.class.getName(),
                                BrokenMetadataFixtures.RecordWithoutSuffix.class.getName(),
                                BrokenMetadataFixtures.GetterModelWithoutSuffix.class.getName())))
                .evaluate();

        assertTrue(report.isPassed(), report::formatSummary);
    }

    @Test
    void allowsSingleSourceDtoIdentityAndCollectionCommandControllerUnderDefaults() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(MetadataAlignmentFixtures.class.getPackageName())
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults())
                .evaluate();

        assertTrue(report.isPassed(), report::formatSummary);
    }

    @Test
    void requireControllerAndDtoIdentityParityFlagsSingleSourceWhenOptedIn() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(MetadataAlignmentFixtures.class.getPackageName())
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .requireControllerAndDtoIdentityParity(true))
                .evaluate();

        List<ConformanceViolation> meta002 = report.violationsForRule("META-002");
        assertTrue(meta002.stream().anyMatch(v -> v.location().contains("SingleSourceIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v -> v.location().contains("ControllerOnlyIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v -> v.location().contains("ApiResourceInlineIdentityControllerOnlyController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("ApiResourceInlineFullMatchController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("CollectionCommandNoIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("CollectionCommandWithValidIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("CollectionCommandWithInlineIdentityController")),
                report::formatSummary);
    }

    @Test
    void requireResourceIdentityOnAllResourcesFlagsMissingIdentityOnCommandController() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(MetadataAlignmentFixtures.class.getPackageName())
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .requireResourceIdentityOnAllResources(true))
                .evaluate();

        List<ConformanceViolation> meta002 = report.violationsForRule("META-002");
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("CollectionCommandNoIdentityController")
                                && v.message().contains("missing @ResourceIdentity")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("SingleSourceIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("CollectionCommandWithValidIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("CollectionCommandWithInlineIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("ApiResourceInlineIdentityControllerOnlyController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("ApiResourceInlineFullMatchController")),
                report::formatSummary);
    }

    @Test
    void collectionCommandControllerRespectsCombinedAllResourcesAndStrictParityFlags() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(MetadataAlignmentFixtures.class.getPackageName())
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .requireResourceIdentityOnAllResources(true)
                        .requireControllerAndDtoIdentityParity(true))
                .evaluate();

        List<ConformanceViolation> meta002 = report.violationsForRule("META-002");
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("CollectionCommandNoIdentityController")
                                && v.message().contains("missing @ResourceIdentity")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("CollectionCommandWithValidIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("CollectionCommandWithInlineIdentityController")),
                report::formatSummary);
        assertTrue(meta002.stream().noneMatch(v -> v.location().contains("ApiResourceInlineFullMatchController")),
                report::formatSummary);
    }

    @Test
    void validatesDeclaredIdentityFieldsOnCollectionCommandAndSingleSourceDtos() {
        ConformanceReport report = PraxisHostConformance
                .forBasePackage(InvalidMetadataIdentityFixtures.class.getPackageName())
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults())
                .evaluate();

        List<ConformanceViolation> meta002 = report.violationsForRule("META-002");
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("BlankIdentityFieldDTO")
                                && v.message().contains("keyField must not be blank")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("BlankIdentityFieldDTO")
                                && v.message().contains("titleField must not be blank")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("DtoMissingTitleOnlyDTO")
                                && v.message().contains("titleField must not be blank")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("DtoMissingKeyOnlyDTO")
                                && v.message().contains("keyField must not be blank")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("InlineApiResourceIdentityMismatchController")
                                && v.message().contains("differs between @ApiResource and ResponseDTO")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("InlineApiResourceIdentityBlankTitleController")
                                && v.message().contains("titleField must not be blank")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("CommandWithInvalidIdentityController")
                                && v.message().contains("keyField must not be blank")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("CommandWithInvalidIdentityController")
                                && v.message().contains("repeats primary identity field 'label'")),
                report::formatSummary);
        assertTrue(meta002.stream().anyMatch(v ->
                        v.location().contains("CommandWithInvalidIdentityController")
                                && v.message().contains("duplicates 'dup'")),
                report::formatSummary);

        ConformanceReport parityDisabledReport = PraxisHostConformance
                .forBasePackage(InvalidMetadataIdentityFixtures.class.getPackageName())
                .includeTests(true)
                .withMetadataGate(MetadataGateOptions.defaults()
                        .requireResourceIdentityParity(false))
                .evaluate();
        List<ConformanceViolation> parityDisabledMeta002 = parityDisabledReport.violationsForRule("META-002");
        assertTrue(parityDisabledMeta002.stream().anyMatch(v ->
                        v.location().contains("DtoMissingTitleOnlyDTO")
                                && v.message().contains("titleField must not be blank")),
                parityDisabledReport::formatSummary);
        assertTrue(parityDisabledMeta002.stream().anyMatch(v ->
                        v.location().contains("DtoMissingKeyOnlyDTO")
                                && v.message().contains("keyField must not be blank")),
                parityDisabledReport::formatSummary);
    }
}
