package org.praxisplatform.testkit.fixtures.broken.identity;

import org.praxisplatform.uischema.annotation.ApiResource;
import org.praxisplatform.uischema.annotation.ResourceIdentity;
import org.praxisplatform.uischema.controller.base.AbstractCollectionCommandResourceController;
import org.praxisplatform.uischema.controller.base.AbstractReadOnlyResourceController;
import org.praxisplatform.uischema.filter.dto.GenericFilterDTO;
import org.praxisplatform.uischema.service.base.BaseResourceQueryService;

public final class InvalidMetadataIdentityFixtures {

    private InvalidMetadataIdentityFixtures() {
    }

    public static class EmptyFilterDTO implements GenericFilterDTO {
    }

    @ResourceIdentity(keyField = "", titleField = "")
    public static class BlankIdentityFieldDTO {
        public Long id;
        public String name;
    }

    @ApiResource(value = "/api/invalid/blank-identity", resourceKey = "invalid.blank-identity")
    public static class BlankIdentityFieldController
            extends AbstractReadOnlyResourceController<BlankIdentityFieldDTO, Long, EmptyFilterDTO> {

        @Override
        protected BaseResourceQueryService<BlankIdentityFieldDTO, Long, EmptyFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(BlankIdentityFieldDTO dto) {
            return dto.id;
        }
    }

    @ApiResource(value = "/api/invalid/commands", resourceKey = "invalid.commands")
    @ResourceIdentity(keyField = "", titleField = "label", metadataFields = {"label", "dup", "dup"})
    public static class CommandWithInvalidIdentityController
            extends AbstractCollectionCommandResourceController {
    }

    @ResourceIdentity(keyField = "id")
    public static class DtoMissingTitleOnlyDTO {
        public Long id;
        public String name;
    }

    @ApiResource(value = "/api/invalid/dto-missing-title", resourceKey = "invalid.dto-missing-title")
    public static class DtoMissingTitleOnlyController
            extends AbstractReadOnlyResourceController<DtoMissingTitleOnlyDTO, Long, EmptyFilterDTO> {

        @Override
        protected BaseResourceQueryService<DtoMissingTitleOnlyDTO, Long, EmptyFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(DtoMissingTitleOnlyDTO dto) {
            return dto.id;
        }
    }

    @ResourceIdentity(titleField = "name")
    public static class DtoMissingKeyOnlyDTO {
        public Long id;
        public String name;
    }

    @ApiResource(value = "/api/invalid/dto-missing-key", resourceKey = "invalid.dto-missing-key")
    public static class DtoMissingKeyOnlyController
            extends AbstractReadOnlyResourceController<DtoMissingKeyOnlyDTO, Long, EmptyFilterDTO> {

        @Override
        protected BaseResourceQueryService<DtoMissingKeyOnlyDTO, Long, EmptyFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(DtoMissingKeyOnlyDTO dto) {
            return dto.id;
        }
    }

    @ResourceIdentity(keyField = "id", titleField = "name")
    public static class ValidDtoForInlineMismatchDTO {
        public Long id;
        public String name;
    }

    @ApiResource(
            value = "/api/invalid/inline-mismatch",
            resourceKey = "invalid.inline-mismatch",
            identity = @ResourceIdentity(keyField = "id", titleField = "otherTitle"))
    public static class InlineApiResourceIdentityMismatchController
            extends AbstractReadOnlyResourceController<ValidDtoForInlineMismatchDTO, Long, EmptyFilterDTO> {

        @Override
        protected BaseResourceQueryService<ValidDtoForInlineMismatchDTO, Long, EmptyFilterDTO> getService() {
            throw new UnsupportedOperationException();
        }

        @Override
        protected Long getResponseId(ValidDtoForInlineMismatchDTO dto) {
            return dto.id;
        }
    }

    @ApiResource(
            value = "/api/invalid/inline-blank-title",
            resourceKey = "invalid.inline-blank-title",
            identity = @ResourceIdentity(keyField = "id"))
    public static class InlineApiResourceIdentityBlankTitleController
            extends AbstractCollectionCommandResourceController {
    }
}
