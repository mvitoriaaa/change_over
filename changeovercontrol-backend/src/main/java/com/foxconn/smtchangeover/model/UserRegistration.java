package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.util.List;


@Entity
@Table(name = "user_registration")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class UserRegistration extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Responsibility can not be null")
    @Enumerated(EnumType.STRING)
    @Column(name = "responsibility")
    private UserResponsibility responsibility;

    @Column(name = "position", nullable = true)
    private Integer position;

    @Column(name = "delay_minutes")
    private Integer delayMinutes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_number")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "registration_number_mod")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flow_id")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "flow_id_mod")
    private Flow flow;

    @OneToMany(
            mappedBy = "userRegistration",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @JsonManagedReference
    @Builder.Default
    @NotAudited
    private List<AbsenceSign> absenceSigns = List.of();
}