package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "absence_sign")
@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class AbsenceSign extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @OneToMany(
            mappedBy = "absenceSign",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @ToString.Exclude
    @JsonManagedReference
    @Builder.Default
    @NotAudited
    private List<TemporaryRegistration> temporaryRegistrations = List.of();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_registration_id")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "user_registration_id_mod")
    private UserRegistration userRegistration;
}