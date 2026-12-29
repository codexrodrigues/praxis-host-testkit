package org.praxisplatform.testkit.fixtures.clean.workforce.internal;

import java.util.List;
import org.praxisplatform.authz.contracts.policy.dsl.OpaPolicyExpressions;
import org.praxisplatform.authz.host.metadata.AuthzResourceGovernanceSpec;
import org.praxisplatform.authz.spi.AuthzPolicyContributionContext;
import org.praxisplatform.authz.spi.AuthzResourcePolicyContributor;
import org.praxisplatform.authz.spi.AuthzResourcePolicyRegistration;
import org.praxisplatform.authz.spi.AuthzResourcePolicyRegistration.ScopeMode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(10)
public class WorkforcePolicyContributor implements AuthzResourcePolicyContributor {

    @Override
    public List<AuthzResourcePolicyRegistration> contribute(AuthzPolicyContributionContext context) {
        return List.of(AuthzResourcePolicyRegistration.builder(employeeSpec())
                .scopeMode(ScopeMode.ORGANIZATION_SCOPED)
                .scopeFactPath("resource.organizationId")
                .responseDto(EmployeeModels.EmployeeResponseDTO.class)
                .build());
    }

    public static AuthzResourceGovernanceSpec<EmployeeModels.EmployeeEntity> employeeSpec() {
        // Uses typed OpaPolicyExpressions instead of raw Map.of("var", ...)
        OpaPolicyExpressions.principalPresent();
        return AuthzResourceGovernanceSpec.<EmployeeModels.EmployeeEntity>builder("workforce.employees")
                .serviceKey("workforce-api")
                .tenantField("organizationId")
                .withSubjectRolesFact()
                .introspectFromResource(
                        EmployeeModels.EmployeeEntity.class,
                        EmployeeModels.EmployeeResponseDTO.class,
                        EmployeeModels.EmployeeFilterDTO.class,
                        EmployeeModels.EmployeeController.class)
                .build();
    }
}
