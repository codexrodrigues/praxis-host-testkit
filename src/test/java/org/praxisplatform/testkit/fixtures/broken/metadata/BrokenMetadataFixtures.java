package org.praxisplatform.testkit.fixtures.broken.metadata;

import java.math.BigDecimal;
import org.praxisplatform.uischema.annotation.ApiResource;
import org.praxisplatform.uischema.annotation.FilterCriterion;
import org.praxisplatform.uischema.annotation.MicroVisualization;
import org.praxisplatform.uischema.annotation.MicroVisualizationKind;
import org.praxisplatform.uischema.annotation.QuickFilter;
import org.praxisplatform.uischema.annotation.ResourceIdentity;
import org.praxisplatform.uischema.annotation.UiOption;
import org.praxisplatform.uischema.controller.base.AbstractReadOnlyResourceController;
import org.praxisplatform.uischema.extension.annotation.UISchema;
import org.praxisplatform.uischema.filter.annotation.Filterable;
import org.praxisplatform.uischema.filter.dto.GenericFilterDTO;
import org.praxisplatform.uischema.service.base.BaseResourceQueryService;

public final class BrokenMetadataFixtures {

    private BrokenMetadataFixtures() {
    }

    public static class SimpleFilter implements GenericFilterDTO {
        @Filterable
        public String status;
    }

    public static class SimpleResponse {
        public Long id;
        public String name;
        public String status;
    }

    @ApiResource(value = "/api/broken/blank", resourceKey = "   ")
    public static class BlankKeyController extends AbstractReadOnlyResourceController<SimpleResponse, Long, SimpleFilter> {
        @Override protected BaseResourceQueryService<SimpleResponse, Long, SimpleFilter> getService() {
            throw new UnsupportedOperationException();
        }
        @Override protected Long getResponseId(SimpleResponse dto) { return dto.id; }
    }

    @ApiResource(value = "/api/broken/dup-a", resourceKey = "broken.dup")
    public static class DupAController extends AbstractReadOnlyResourceController<SimpleResponse, Long, SimpleFilter> {
        @Override protected BaseResourceQueryService<SimpleResponse, Long, SimpleFilter> getService() {
            throw new UnsupportedOperationException();
        }
        @Override protected Long getResponseId(SimpleResponse dto) { return dto.id; }
    }

    @ApiResource(value = "/api/broken/dup-b", resourceKey = "broken.dup")
    public static class DupBController extends AbstractReadOnlyResourceController<SimpleResponse, Long, SimpleFilter> {
        @Override protected BaseResourceQueryService<SimpleResponse, Long, SimpleFilter> getService() {
            throw new UnsupportedOperationException();
        }
        @Override protected Long getResponseId(SimpleResponse dto) { return dto.id; }
    }

    @ResourceIdentity(keyField = "id", titleField = "name", metadataFields = {"name", "missingField"})
    public static class IdentityMismatchDTO {
        public Long id;
        public String name;
        public String code;
    }

    @ApiResource(value = "/api/broken/identity", resourceKey = "broken.identity")
    @ResourceIdentity(keyField = "id", titleField = "code")
    public static class IdentityMismatchController
            extends AbstractReadOnlyResourceController<IdentityMismatchDTO, Long, SimpleFilter> {
        @Override protected BaseResourceQueryService<IdentityMismatchDTO, Long, SimpleFilter> getService() {
            throw new UnsupportedOperationException();
        }
        @Override protected Long getResponseId(IdentityMismatchDTO dto) { return dto.id; }
    }

    @ApiResource(
            value = "/api/broken/quickfilter",
            resourceKey = "broken.quickfilter",
            quickFilters = {
                    @QuickFilter(
                            id = "raw",
                            label = "This label is intentionally far longer than thirty six characters",
                            icon = "BadIcon",
                            defaultActive = true,
                            filter = "{\"status\":\"ACTIVE\"}"),
                    @QuickFilter(
                            id = "bad-criterion",
                            label = "Ghost",
                            icon = "check_circle",
                            defaultActive = true,
                            criteria = @FilterCriterion(field = "ghostField", values = "X"))
            })
    public static class BadQuickFilterController
            extends AbstractReadOnlyResourceController<SimpleResponse, Long, SimpleFilter> {
        @Override protected BaseResourceQueryService<SimpleResponse, Long, SimpleFilter> getService() {
            throw new UnsupportedOperationException();
        }
        @Override protected Long getResponseId(SimpleResponse dto) { return dto.id; }
    }

    public static class BadUiSchemaResponseDTO {
        @UISchema(label = "Short label ending with period.", icon = "BadIcon", options = "[\"A\",\"B\"]")
        public String legacyField;

        @UISchema(
                label = "Status",
                icon = "check_circle",
                optionItems = {
                        @UiOption(value = "DUP", label = "First", icon = "check_circle"),
                        @UiOption(value = "DUP", label = "Second", icon = "cancel")
                })
        public String duplicatedOption;
    }

    public static class BadExpressionResponseDTO {
        public BigDecimal amount;

        @UISchema(label = "Amount", icon = "payments")
        @MicroVisualization(
                kind = MicroVisualizationKind.BULLET,
                valueExpr = "row.doesNotExist",
                targetExpr = "100",
                fallbackText = "Amount progress")
        public BigDecimal progress;
    }

    public static class MissingFallbackMicroVisDTO {
        public BigDecimal amount;

        @UISchema(label = "Amount", icon = "payments")
        @MicroVisualization(
                kind = MicroVisualizationKind.BULLET,
                valueExpr = "row.amount",
                targetExpr = "100")
        public BigDecimal progress;
    }

    public record RecordWithoutSuffix(
            @UISchema(label = "Status", icon = "BadIcon")
            String status) {
    }

    public static class GetterModelWithoutSuffix {
        @UISchema(label = "Code", icon = "BadIcon")
        public String getCode() {
            return "A";
        }
    }
}
