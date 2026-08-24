package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.List;

@Entity
@Table(name = "roles")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "roleId", callSuper = false)
public class Role extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "role_id")
    private Integer roleId;

    @NotBlank(message = "Display name cannot be blank")
    @Column(name = "display_name", nullable = false)
    @Audited(modifiedColumnName = "display_name_mod")
    private String displayName;

    @NotBlank(message = "Internal value cannot be blank")
    @Column(name = "internal_value", nullable = false)
    @Audited(modifiedColumnName = "internal_value_mod")
    private String internalValue;

    @OneToMany(mappedBy = "role", fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<RolePermission> permissions;

}
