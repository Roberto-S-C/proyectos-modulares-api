package mx.udg.cucei.proyectosmodulares.enums;
import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum ProjectStatus {
    APROBADO,
    RECHAZADO,
    REVISION,
    // The project needs changes before it can be presented this semester.
    CONDICIONADO,
    // The team didn't attend the preevaluation.
    NP,
    // Every module the project ever selected (no NA left) has been APROBADO.
    COMPLETADO,
    // Reached the preevaluation date without adding a new module this semester. Can't be
    // (pre)evaluated until it adds one, which puts it back in REVISION.
    ATRASADO;

    @JsonCreator
    public static ProjectStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ProjectStatus status : ProjectStatus.values()) {
            if (status.name().equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new BadRequestException("Invalid project status: " + value);
    }
}
