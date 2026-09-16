package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;

import java.math.BigDecimal;
import java.util.List;

@Entity
@Table(name = "projects")
@Data
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String name;
    private String description;
    @Enumerated(EnumType.STRING)
    private ProjectStatus status; // REVISION, RECHAZADO, ACEPTADO
    @ManyToOne
    @JoinColumn(name = "presentation_semester_id")
    private PresentationSemester presentationSemester;
    private BigDecimal score;
    @ManyToOne
    @JoinColumn(name = "advisor_id")
    private Account advisor;
   @OneToMany(mappedBy = "project")
    private List<ProjectFile> files;
   @OneToMany(mappedBy = "project")
    private List<ProjectMember> members;
   @OneToMany(mappedBy = "project")
    private List<ProjectEvaluator> evaluators;
   @OneToMany(mappedBy = "project")
    private List<ProjectModule> modules;
}
