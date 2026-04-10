package mx.udg.cucei.proyectosmodulares.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;


@Entity
@Table(name = "accounts")
@Getter @Setter
public class Account {
    @Id
    private String id;
    private String name;
    private String lastname;
    private String email;
    @Column(name = "profile_picture")
    private String profilePicture;
    private String role;
    @OneToOne(mappedBy = "member")
    private ProjectMember projectMembership;
    @OneToMany(mappedBy = "evaluator")
    private List<ProjectEvaluator> projectEvaluations;
}
