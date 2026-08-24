package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "temporary_registration")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class TemporaryRegistration extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_number")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "registration_number_mod")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "absence_sign_id")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "absence_sign_id_mod")
    private AbsenceSign absenceSign;

}
