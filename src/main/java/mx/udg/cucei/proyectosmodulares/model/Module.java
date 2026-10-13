package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "modules")
@Data
public class Module {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String name;
    @OneToMany(mappedBy = "module")
    List<ModuleQuestion> questions;
    // Set when the module is retired: it was preevaluated or evaluated, so COMPLETADO projects
    // still reference it. Retired modules are hidden from the catalog and new projects.
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
