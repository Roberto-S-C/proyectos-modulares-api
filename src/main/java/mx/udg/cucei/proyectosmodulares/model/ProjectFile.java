package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "project_files")
@Data
public class ProjectFile {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    int id;
    String link;
    String status;
    @ManyToOne
    @JoinColumn(name = "file_type_id")
    FileType fileType;
    @ManyToOne
    @JoinColumn(name = "project_id")
    Project project;
}
