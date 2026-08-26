package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;
import mx.udg.cucei.proyectosmodulares.enums.FileReviewStatus;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "file_reviews")
@Data
public class FileReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    String review;
    @Enumerated(EnumType.STRING)
    FileReviewStatus status;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;
    @ManyToOne
    @JoinColumn(name = "file_id")
    ProjectFile file;
    @ManyToOne
    @JoinColumn(name = "account_id")
    Account account;
}