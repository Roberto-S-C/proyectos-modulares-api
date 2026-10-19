package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "notifications")
@Data
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String title;
    private String content;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @ManyToOne
    @JoinColumn(name = "sender_id")
    private Account sender;
    // Excluded so toString/hashCode don't loop back through NotificationReceiver.notification
    @OneToMany(mappedBy = "notification")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<NotificationReceiver> receivers;
}
