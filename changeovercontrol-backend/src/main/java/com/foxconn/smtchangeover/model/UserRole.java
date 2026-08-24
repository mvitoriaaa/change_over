package com.foxconn.smtchangeover.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "user_roles")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class UserRole extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "role_id_mod")
    private Role role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "module_id_mod")
    private ChangeOverModule module;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_number")
    @ToString.Exclude
    @JsonBackReference
    @Audited(modifiedColumnName = "registration_number_mod")
    private User user;
}
