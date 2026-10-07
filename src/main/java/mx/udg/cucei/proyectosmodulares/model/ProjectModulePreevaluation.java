package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;
import mx.udg.cucei.proyectosmodulares.enums.ModulePreevaluationProgress;
import mx.udg.cucei.proyectosmodulares.enums.ModulePreevaluationStatus;

@Entity
@Table(name = "project_module_preevaluation")
@Data
public class ProjectModulePreevaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Enumerated(EnumType.STRING)
    private ModulePreevaluationProgress progress;
    @Enumerated(EnumType.STRING)
    private ModulePreevaluationStatus status;
    @ManyToOne
    @JoinColumn(name = "evaluator_id")
    private Account evaluator;
    @ManyToOne
    @JoinColumn(name = "project_module_id")
    private ProjectModule projectModule;
    // Which semester this preevaluation happened in.
    @ManyToOne
    @JoinColumn(name = "presentation_semester_id")
    private PresentationSemester presentationSemester;
}
