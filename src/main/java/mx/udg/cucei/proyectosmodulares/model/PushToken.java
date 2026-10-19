package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;

@Entity
@Table(name = "push_tokens")
@Data
public class PushToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String token;
    @ManyToOne
    @JoinColumn(name = "account_id")
    private Account account;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
