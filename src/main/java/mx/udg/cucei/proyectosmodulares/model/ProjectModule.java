package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "project_modules")
@Data
public class ProjectModule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String status; // Revisión, Rechazado, Aprovado
    @ManyToOne
    @JoinColumn(name = "project_id")
    private Project project;
    @ManyToOne
    @JoinColumn(name = "module_id")
    private Module module;
}
