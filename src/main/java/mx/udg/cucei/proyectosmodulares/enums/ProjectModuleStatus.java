package mx.udg.cucei.proyectosmodulares.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum ProjectModuleStatus {
    APROBADO,
    REVISION,
    // Not selected by the student for the current presentation semester - it's still part of
    // the project and will be picked up (moved to REVISION) in a future semester.
    NA,
    // The evaluators didn't consider the module's preevaluation progress sufficient to include
    // it this semester.
    NP;

    @JsonCreator
    public static ProjectModuleStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ProjectModuleStatus status : ProjectModuleStatus.values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new BadRequestException("Invalid project module status: " + value);
    }
}
