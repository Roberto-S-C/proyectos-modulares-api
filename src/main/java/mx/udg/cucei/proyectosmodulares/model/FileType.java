package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "file_types")
@Data
public class FileType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    String name;
    String format;
    // S3 key of this file type's public template, if one has been uploaded.
    String url;
}
