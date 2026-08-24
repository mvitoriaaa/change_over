package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.List;

@Entity
@Table(name = "department")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@Audited(withModifiedFlag = true)
public class Department extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    @Audited(modifiedColumnName = "name_mod")
    private String name;

    @Column(name = "description")
    @Audited(modifiedColumnName = "description_mod")
    private String description;

    @OneToMany(mappedBy = "department", fetch = FetchType.LAZY)
    @ToString.Exclude
    private List<JobAssignment> jobAssignments;
}
