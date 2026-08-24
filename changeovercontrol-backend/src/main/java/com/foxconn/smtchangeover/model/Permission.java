package com.foxconn.smtchangeover.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "permissions")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "permissionId")
public class Permission {

    @Id
    @Column(name = "permission_id")
    private String permissionId;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
}
