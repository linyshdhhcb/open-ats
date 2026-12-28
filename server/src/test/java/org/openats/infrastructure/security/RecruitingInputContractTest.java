package org.openats.infrastructure.security;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import java.lang.reflect.Modifier;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.support.ReflectionSupport;
import org.openats.modules.application.dto.ApplicationInput;
import org.openats.modules.opening.dto.OpeningInput;

import static org.junit.jupiter.api.Assertions.*;

/** A44: verify each concrete request independently of the global Jackson unknown-field setting. */
class RecruitingInputContractTest {
    @Test
    void auditColumnsCannotBeSuppliedAndRequiredValuesRejectNull() throws Exception {
        var mapper = new ObjectMapper().findAndRegisterModules()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        var inputs = ReflectionSupport.findAllClassesInPackage("org.openats.modules",
                c -> !Modifier.isAbstract(c.getModifiers()) && (ApplicationInput.class.isAssignableFrom(c)
                        || OpeningInput.class.isAssignableFrom(c)), name -> name.contains(".dto."));
        assertTrue(inputs.size() >= 30, "Opening and application request models must be discovered");
        var internal = List.of("actorId", "createdBy", "createdAssignmentId", "createdAt", "closedBy",
                "closedAssignmentId", "endedBy", "endedAssignmentId", "exitRecordedAt", "endRecordedAt",
                "verifiedBy", "verifiedAssignmentId", "recordedAt", "decidedBy", "decidedAssignmentId",
                "resolvedBy", "resolvedAssignmentId", "effectiveAt", "terminalRecordedAt", "fullNotifiedAt",
                "decisionVersion", "contentDigest", "digestVersion");
        int required = 0;
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (var type : inputs) {
                assertNotNull(mapper.readValue("{}", type));
                for (var field : internal) {
                    var value = mapper.createObjectNode().put(field, 1).toString();
                    var failure = assertThrows(JsonMappingException.class,
                            () -> mapper.readValue(value, type), type.getName() + "." + field);
                    assertInstanceOf(IllegalArgumentException.class, failure.getCause());
                }
                for (var property : validator.getConstraintsForClass(type).getConstrainedProperties()) {
                    if (property.getConstraintDescriptors().stream().noneMatch(d ->
                            List.of("NotNull", "NotBlank", "NotEmpty").contains(d.getAnnotation().annotationType().getSimpleName())))
                        continue;
                    String name = property.getPropertyName();
                    assertFalse(validator.validateValue(type, name, null).isEmpty(), type.getName() + "." + name);
                    required++;
                }
            }
        }
        assertTrue(required > 0);
        System.out.printf("A44 checked %d request types, %d internal field refusals and %d required properties%n",
                inputs.size(), inputs.size() * internal.size(), required);
    }
}
