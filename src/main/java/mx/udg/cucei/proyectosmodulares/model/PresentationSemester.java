package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name = "presentation_semesters")
@Data
public class PresentationSemester {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String semester;
    private LocalDate preevaluationDate;
    private LocalDate evaluationDate;
}
