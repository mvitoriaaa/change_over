package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "modules")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id", callSuper = false)
public class ChangeOverModule extends PersistenceMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    @Audited(modifiedColumnName = "name_mod")
    @Size(max = 30, min = 3)
    private String name;

    @Column(name = "internal_value")
    @Audited(modifiedColumnName = "internal_value_mod")
    @Size(max = 30, min = 3)
    private String internalValue;

    @Column(name = "enabled", nullable = false)
    @Audited(modifiedColumnName = "enabled_mod")
    private Boolean enabled;

    @Column(name = "role_blacklist", nullable = false)
    @Audited(modifiedColumnName = "role_blacklist_mod")
    private String roleBlacklist;
}
