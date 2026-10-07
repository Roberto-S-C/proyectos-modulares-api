package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;
import mx.udg.cucei.proyectosmodulares.enums.ProjectModuleStatus;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name = "project_modules")
@Data
public class ProjectModule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @Enumerated(EnumType.STRING)
    private ProjectModuleStatus status;
    private BigDecimal score;
    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;
    @ManyToOne
    @JoinColumn(name = "module_id")
    private Module module;
    // Which semester this module is currently scheduled for; null while NA (not scheduled).
    @ManyToOne
    @JoinColumn(name = "presentation_semester_id")
    private PresentationSemester presentationSemester;
    @OneToMany(mappedBy = "projectModule")
    private List<ProjectModulePreevaluation> preevaluations;
}
