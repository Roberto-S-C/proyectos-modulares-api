package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "module_questions")
@Data
public class ModuleQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    String question;
    @ManyToOne
    @JoinColumn(name = "module_id")
    Module module;
    // Set when the question is retired: COMPLETADO projects still have evaluations of it.
    // Retired questions are left out of Module.questions, so they're no longer shown or required.
    @Column(name = "deleted_at")
    LocalDateTime deletedAt;
}
