package mx.udg.cucei.proyectosmodulares.enums;
import com.fasterxml.jackson.annotation.JsonCreator;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;

public enum ProjectStatus {
    APROVADO,
    RECHAZADO,
    REVISION;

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
