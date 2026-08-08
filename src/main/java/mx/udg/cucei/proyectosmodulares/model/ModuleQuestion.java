package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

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
}
