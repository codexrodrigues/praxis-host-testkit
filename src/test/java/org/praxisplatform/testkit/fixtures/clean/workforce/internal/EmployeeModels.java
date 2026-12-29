package org.praxisplatform.testkit.fixtures.clean.workforce.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import org.praxisplatform.authz.contracts.annotation.AuthzTenantScope;
import org.praxisplatform.authz.contracts.annotation.AuthzTenantScopeMode;
import org.praxisplatform.uischema.annotation.ApiResource;
import org.praxisplatform.uischema.annotation.DomainGovernance;
import org.praxisplatform.uischema.annotation.DomainGovernancePreset;
import org.praxisplatform.uischema.annotation.DomainLineage;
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

public final class EmployeeModels {

    private EmployeeModels() {
    }

    @Entity
    @AuthzTenantScope(mode = AuthzTenantScopeMode.ORGANIZATIONAL_UNIT, tenantField = "organizationId")
    public static class EmployeeEntity {
        @Id
        public Long id;
        public Long organizationId;
        public String fullName;
        public String status;
        public BigDecimal salary;
    }

    @ResourceIdentity(
            keyField = "id",
            titleField = "fullName",
            subtitleField = "status",
            metadataFields = {"organizationId"})
    @DomainGovernance(preset = DomainGovernancePreset.INTERNAL_OPERATIONAL, reason = "Workforce record")
    public static class EmployeeResponseDTO {
        @DomainLineage(attributeId = "workforce.employees.id")
        @DomainGovernance(preset = DomainGovernancePreset.INTERNAL_OPERATIONAL, reason = "Workforce record identifier")
        public Long id;

        @DomainLineage(attributeId = "workforce.employees.organization_id")
        @DomainGovernance(preset = DomainGovernancePreset.INTERNAL_OPERATIONAL, reason = "Organizational scope")
        public Long organizationId;

        @DomainLineage(attributeId = "workforce.employees.full_name")
        @DomainGovernance(preset = DomainGovernancePreset.INTERNAL_OPERATIONAL, reason = "Employee display name")
        @UISchema(label = "Full Name", icon = "badge")
        public String fullName;

        @DomainLineage(attributeId = "workforce.employees.status")
        @DomainGovernance(preset = DomainGovernancePreset.INTERNAL_OPERATIONAL, reason = "Employment status")
        @UISchema(
                label = "Status",
                icon = "verified_user",
                optionItems = {
                        @UiOption(value = "ACTIVE", label = "Active", icon = "check_circle"),
                        @UiOption(value = "INACTIVE", label = "Inactive", icon = "cancel")
                })
        public String status;

        @DomainLineage(attributeId = "workforce.employees.salary")
        @DomainGovernance(preset = DomainGovernancePreset.CONFIDENTIAL_FINANCIAL, reason = "Employee compensation")
        @UISchema(label = "Salary", icon = "payments")
        @MicroVisualization(
                kind = MicroVisualizationKind.BULLET,
                valueExpr = "row.salary",
                targetExpr = "10000",
                fallbackText = "Salary progress")
        public BigDecimal salary;
    }

    public static class EmployeeFilterDTO implements GenericFilterDTO {
        @Filterable
        public String status;

        @Filterable
        public String fullName;
    }

    @ApiResource(
            value = "/api/workforce/employees",
            resourceKey = "workforce.employees",
            quickFilters = {
                    @QuickFilter(
                            id = "active",
                            label = "Active",
                            icon = "check_circle",
                            defaultActive = true,
                            criteria = @FilterCriterion(field = "status", values = "ACTIVE")),
                    @QuickFilter(
                            id = "inactive",
                            label = "Inactive",
                            icon = "cancel",
                            criteria = @FilterCriterion(field = "status", values = "INACTIVE"))
            })
    @ResourceIdentity(
            keyField = "id",
            titleField = "fullName",
            subtitleField = "status",
            metadataFields = {"organizationId"})
    public static class EmployeeController
            extends AbstractReadOnlyResourceController<EmployeeResponseDTO, Long, EmployeeFilterDTO> {

        @Override
        protected BaseResourceQueryService<EmployeeResponseDTO, Long, EmployeeFilterDTO> getService() {
            throw new UnsupportedOperationException("Fixture controller only");
        }

        @Override
        protected Long getResponseId(EmployeeResponseDTO dto) {
            return dto == null ? null : dto.id;
        }
    }
}
