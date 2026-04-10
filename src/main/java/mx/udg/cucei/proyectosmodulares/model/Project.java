package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

import java.util.List;

@Entity
@Table(name = "projects")
@Data
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private int id;
    private String name;
    private String description;
    private String status; // Revisión, Rechazado, Aceptado
    private String presentation_date;
    @OneToOne
    @JoinColumn(name = "advisor_id")
    private Account advisor;
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL)
    private List<ProjectImage> images;
   @OneToMany(mappedBy = "project")
    private List<ProjectFile> files;
   @OneToMany(mappedBy = "project")
    private List<ProjectMember> members;
   @OneToMany(mappedBy = "project")
    private List<ProjectEvaluator> evaluators;
   @OneToMany(mappedBy = "project")
    private List<Comment> comments;
   @OneToMany(mappedBy = "project")
    private List<ProjectModule> modules;
}
