package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;

@Data
@NoArgsConstructor
public class UpdateProjectDto {
    @Size(max = 100)
    private String name;
    @Size(max = 500)
    private String description;
    private ProjectStatus status;
    @Size(max = 5)
    private String presentationSemester;
    @Size(max = 36)
    private String advisorId;
}