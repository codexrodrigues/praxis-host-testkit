package org.praxisplatform.testkit.fixtures.metadata;

import org.praxisplatform.uischema.annotation.ApiResource;
import org.praxisplatform.uischema.annotation.ResourceIdentity;
import org.praxisplatform.uischema.controller.base.AbstractCollectionCommandResourceController;
import org.praxisplatform.uischema.controller.base.AbstractReadOnlyResourceController;
import org.praxisplatform.uischema.filter.annotation.Filterable;
import org.praxisplatform.uischema.filter.dto.GenericFilterDTO;
import org.praxisplatform.uischema.service.base.BaseResourceQueryService;

public final class MetadataAlignmentFixtures {

    private MetadataAlignmentFixtures() {
    }

    public static class AlignedFilterDTO implements GenericFilterDTO {
        @Filterable
        public String name;
    }

    @ResourceIdentity(
            keyField = "id",
            titleField = "name",
            subtitleField = "status",
            metadataFields = {"code"})
    public static class SingleSourceResponseDTO {
        public Long id;
        public String name;
        public String status;
        public String code;
    }

    @ApiResource(value = "/api/aligned/single-source", resourceKey = "aligned.single-source")
    public static class SingleSourceIdentityController
            extends AbstractReadOnlyResourceController<SingleSourceResponseDTO, Long, AlignedFilterDTO> {

        @Override
        protected BaseResourceQueryService<SingleSourceResponseDTO, Long, AlignedFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(SingleSourceResponseDTO dto) {
            return dto.id;
        }
    }

    public static class ControllerOnlyResponseDTO {
        public Long id;
        public String name;
    }

    @ApiResource(value = "/api/aligned/controller-only", resourceKey = "aligned.controller-only")
    @ResourceIdentity(keyField = "id", titleField = "name")
    public static class ControllerOnlyIdentityController
            extends AbstractReadOnlyResourceController<ControllerOnlyResponseDTO, Long, AlignedFilterDTO> {

        @Override
        protected BaseResourceQueryService<ControllerOnlyResponseDTO, Long, AlignedFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(ControllerOnlyResponseDTO dto) {
            return dto.id;
        }
    }

    @ApiResource(value = "/api/aligned/commands", resourceKey = "aligned.commands")
    public static class CollectionCommandNoIdentityController
            extends AbstractCollectionCommandResourceController {
    }

    @ApiResource(value = "/api/aligned/commands-valid-id", resourceKey = "aligned.commands.valid.id")
    @ResourceIdentity(keyField = "batchId", titleField = "label", metadataFields = {"status"})
    public static class CollectionCommandWithValidIdentityController
            extends AbstractCollectionCommandResourceController {
    }

    @ApiResource(
            value = "/api/aligned/api-resource-identity-full-match",
            resourceKey = "aligned.api-resource-identity-full-match",
            identity = @ResourceIdentity(
                    keyField = "id",
                    titleField = "name",
                    subtitleField = "status",
                    metadataFields = {"code"}))
    public static class ApiResourceInlineFullMatchController
            extends AbstractReadOnlyResourceController<SingleSourceResponseDTO, Long, AlignedFilterDTO> {

        @Override
        protected BaseResourceQueryService<SingleSourceResponseDTO, Long, AlignedFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(SingleSourceResponseDTO dto) {
            return dto.id;
        }
    }

    @ApiResource(
            value = "/api/aligned/api-resource-identity-controller-only",
            resourceKey = "aligned.api-resource-identity-controller-only",
            identity = @ResourceIdentity(keyField = "id", titleField = "name"))
    public static class ApiResourceInlineIdentityControllerOnlyController
            extends AbstractReadOnlyResourceController<ControllerOnlyResponseDTO, Long, AlignedFilterDTO> {

        @Override
        protected BaseResourceQueryService<ControllerOnlyResponseDTO, Long, AlignedFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(ControllerOnlyResponseDTO dto) {
            return dto.id;
        }
    }

    @ApiResource(
            value = "/api/aligned/commands-inline-id",
            resourceKey = "aligned.commands.inline.id",
            identity = @ResourceIdentity(keyField = "batchId", titleField = "label"))
    public static class CollectionCommandWithInlineIdentityController
            extends AbstractCollectionCommandResourceController {
    }
}
