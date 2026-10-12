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
    // Which semester this module is currently presented/evaluated in; null while NA. The
    // rollover moves it forward every semester.
    @ManyToOne
    @JoinColumn(name = "evaluation_semester_id")
    private PresentationSemester evaluationSemester;
    // Which semester this module was added to the project in (NA -> REVISION); null while NA.
    // Never touched by the rollover, it's what tells a new module from a carried-over one.
    @ManyToOne
    @JoinColumn(name = "created_semester_id")
    private PresentationSemester createdSemester;
    @OneToMany(mappedBy = "projectModule")
    private List<ProjectModulePreevaluation> preevaluations;
}
