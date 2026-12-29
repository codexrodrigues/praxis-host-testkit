package org.praxisplatform.testkit.authz;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.praxisplatform.authz.host.metadata.AuthzHostPolicyBootstrapBuilder.AuthzHostPolicyBootstrapBundle;
import org.praxisplatform.authz.host.metadata.AuthzHostReadinessReviewer;
import org.praxisplatform.authz.host.metadata.AuthzHostReadinessReviewer.ReadinessIssue;
import org.praxisplatform.authz.host.metadata.AuthzHostReadinessReviewer.ReadinessReport;
import org.praxisplatform.authz.host.metadata.AuthzResourceGovernanceSpec;
import org.praxisplatform.authz.host.metadata.MetadataDtoGovernanceIntrospector;
import org.praxisplatform.authz.spi.DomainGovernanceAuthzPolicyMatrix;
import org.praxisplatform.testkit.ConformanceViolation;

/**
 * Package-private isolation bridge encapsulating all optional {@code praxis-authz-starter} types
 * so {@link PraxisAuthzConformanceGate} never throws {@link NoClassDefFoundError} when authz is
 * absent from the test classpath.
 */
final class AuthzClasspathBridge {

    private AuthzClasspathBridge() {
    }

    static Set<String> extractGovernedResourceKeys(Object rawBundle) {
        if (!(rawBundle instanceof AuthzHostPolicyBootstrapBundle bundle)) {
            throw new IllegalArgumentException(
                    "AuthzGateOptions.bundle(...) must be an AuthzHostPolicyBootstrapBundle, got: "
                            + rawBundle.getClass().getName());
        }
        Set<String> keys = new LinkedHashSet<>();
        for (AuthzResourceGovernanceSpec<?> spec : bundle.resourceSpecs()) {
            if (spec != null && spec.resourceKey() != null && !spec.resourceKey().isBlank()) {
                keys.add(spec.resourceKey().trim());
            }
        }
        return keys;
    }

    static void checkGovernanceMatrixDrift(
            Object rawBundle,
            Object rawMatrix,
            AuthzGateOptions options,
            List<ConformanceViolation> violations
    ) {
        if (!(rawBundle instanceof AuthzHostPolicyBootstrapBundle bundle)) {
            throw new IllegalArgumentException(
                    "AuthzGateOptions.bundle(...) must be an AuthzHostPolicyBootstrapBundle, got: "
                            + rawBundle.getClass().getName());
        }
        if (!(rawMatrix instanceof DomainGovernanceAuthzPolicyMatrix matrix)) {
            throw new IllegalArgumentException(
                    "AuthzGateOptions.governanceMatrix(...) must be a DomainGovernanceAuthzPolicyMatrix, got: "
                            + rawMatrix.getClass().getName());
        }
        AuthzHostReadinessReviewer reviewer = new AuthzHostReadinessReviewer(
                new MetadataDtoGovernanceIntrospector(), null, bundle, matrix);
        ReadinessReport report = reviewer.reviewGovernanceMatrixDrift(bundle, options.responseDtoOverrides());
        for (ReadinessIssue issue : report.errors()) {
            if (options.excludedResourceKeys().contains(issue.resourceKey())) {
                continue;
            }
            violations.add(new ConformanceViolation(
                    "AUTHZ-003",
                    "authz",
                    issue.resourceKey() + " :: " + issue.targetElement(),
                    issue.ruleCode() + ": " + issue.message(),
                    issue.remediationHint()));
        }
    }
}
