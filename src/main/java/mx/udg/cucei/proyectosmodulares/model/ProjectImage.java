package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "project_images")
@Data
public class ProjectImage {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private int id;
    private String url;
    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;
}
