package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "project_module_evaluation")
@Data
public class ProjectModuleEvaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int score;
    @ManyToOne
    @JoinColumn(name = "evaluator_id")
    private Account evaluator;
    @ManyToOne
    @JoinColumn(name = "project_module_id")
    private ProjectModule projectModule;
    @ManyToOne
    @JoinColumn(name = "module_question_id")
    private ModuleQuestion moduleQuestion;
}
