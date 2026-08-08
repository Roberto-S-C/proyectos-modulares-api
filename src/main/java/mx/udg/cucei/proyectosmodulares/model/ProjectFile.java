package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;
import mx.udg.cucei.proyectosmodulares.enums.ProjectFileStatus;

@Entity
@Table(name = "project_files")
@Data
public class ProjectFile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    String url;
    @Enumerated(EnumType.STRING)
    ProjectFileStatus status;
    @Column(name = "mime_type_check")
    String mimeTypeCheck; // PASADO, FALLIDO
    @Column(name = "malware_check")
    String malwareCheck; // PASADO, FALLIDO
    @ManyToOne
    @JoinColumn(name = "file_type_id")
    FileType fileType;
    @ManyToOne
    @JoinColumn(name = "project_id")
    Project project;
}
