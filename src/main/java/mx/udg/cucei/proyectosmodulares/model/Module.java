package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;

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
    // Active questions only; retired ones are kept just for the evaluations that reference them
    @OneToMany(mappedBy = "module")
    @SQLRestriction("deleted_at IS NULL")
    List<ModuleQuestion> questions;
    // Set when the module is retired: it was preevaluated or evaluated, so COMPLETADO projects
    // still reference it. Retired modules are hidden from the catalog and new projects.
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
