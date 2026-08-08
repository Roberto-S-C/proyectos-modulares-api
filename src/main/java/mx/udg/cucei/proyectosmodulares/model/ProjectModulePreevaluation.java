package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;

@Entity
@Table(name = "project_module_preevaluation")
public class ProjectModulePreevaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String progress;
    @ManyToOne
    @JoinColumn(name = "evaluator_id")
    private Account evaluator;
    @ManyToOne
    @JoinColumn(name = "project_module_id")
    private Module  module;
}
