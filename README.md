# Praxis Host Testkit

Executable JUnit 5 and ArchUnit conformance gates for Praxis host applications (`<scope>test</scope>`).

## Gates

| Pillar | Gate Class | Rules |
| --- | --- | --- |
| `metadata` | `PraxisMetadataConformanceGate` | `META-001` unique non-blank `@ApiResource.resourceKey`; `META-002` `@ResourceIdentity` parity and field checks; `META-003` `@QuickFilter` typed criteria vs `@Filterable`, editorial hygiene, and raw `filter` ban; `META-004` `@UISchema` / `@UiOption` editorial hygiene and deprecated `options` ban; `META-005` `@MicroVisualization` / `@CalculationMemory` static expression and schema validation via `PraxisExpressionStaticValidator` |
| `authz` *(optional `praxis-authz-starter`)* | `PraxisAuthzConformanceGate` | `AUTHZ-001` 100% `@ApiResource` ↔ OPA bundle/keys coverage (fail-closed when `bundle` and `governedResourceKeys` are both absent); `AUTHZ-002` bans raw `Map.of("var", ...)` / `Collections.singletonMap("var", ...)` in `*PolicyContributor.java` / `*PolicySupport.java` (ignores comments and string literals); `AUTHZ-003` `DomainGovernanceAuthzPolicyMatrix` drift check (`AUTHZ-HOST-015`, fail-closed when `governanceMatrix` is set without `bundle`) |
| `rules` *(optional `praxis-rules-engine`)* | `PraxisRulesConformanceGate` | `RULES-001` uniqueness of `contributorId`, `ruleSetKey`, executor `implementationKey`, and trimmed `errorCode`, no orphan `RuleSetDidacticMetadata`, and clean `RuleDecisionPlan` compilation via `RuleSetBundleAssembler`; `RULES-002` optional requirement for `RuleSetDidacticMetadata` (and optional non-empty `scenarios`) |
| `architecture` | `PraxisModularSpiConformanceGate` | `ARCH-001` cross-module `.internal` isolation; `ARCH-002` `platform` and `bootstrap` isolation from domain modules; `ARCH-003` `@Component` (meta-annotation aware), ban on `@Configuration` (including `@SpringBootConfiguration`) and `@Bean` methods, and unique merged `@Order` across `*Contributor` implementations; `ARCH-004` optional JSpecify `@NullMarked` package enforcement and `@SuppressWarnings("NullAway")` ban (string-literal safe); `ARCH-005` optional wildcard import ban (string-literal safe) |

All gates accept immutable `*Options` builders with incremental allowlists (`excludeResourceKeys`, `excludeRuleSetKeys`, `excludeClasses`, `excludePackages`, `excludeRuleIds`).

## Usage

```java
PraxisHostConformance.forBasePackage("com.example.workforce")
    .sourceRoot(Path.of("src/main/java"))
    .withMetadataGate(MetadataGateOptions.defaults())
    .withAuthzGate(AuthzGateOptions.defaults()
        .bundle(authzBundle)
        .governanceMatrix(governanceMatrix))
    .withRulesGate(RulesGateOptions.defaults()
        .contributors(ruleSetContributors)
        .requireDidacticMetadata(true))
    .withModularSpiGate(ModularSpiGateOptions.defaults()
        .requireNullMarkedPackages(true)
        .forbidNullAwaySuppressions(true)
        .forbidWildcardImports(true))
    .verifyAll();
```

## Maven Coordinates

```xml
<dependency>
    <groupId>io.github.codexrodrigues</groupId>
    <artifactId>praxis-host-testkit</artifactId>
    <version>0.1.0-alpha.1</version>
    <scope>test</scope>
</dependency>
```

Optional integrations (`praxis-authz-starter` and `praxis-rules-engine`) are declared with `<optional>true</optional>` so hosts only pay for the modules they use.
