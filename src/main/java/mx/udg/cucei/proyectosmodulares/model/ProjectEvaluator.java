package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "project_evaluators", uniqueConstraints = @UniqueConstraint(columnNames = {"evaluator_id", "project_id"}))
@Data
public class ProjectEvaluator {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @ManyToOne
    @JoinColumn(name = "evaluator_id")
    private Account evaluator;
    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;
}
