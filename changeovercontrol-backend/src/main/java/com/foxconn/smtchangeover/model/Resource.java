package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.ResourceCategory;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "resource")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited
@EqualsAndHashCode(of = "id", callSuper = false)
public class Resource extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "description", nullable = false, length = 50)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private ResourceCategory category;

    @Builder.Default
    @Column(name = "enable", nullable = false)
    @Audited(modifiedColumnName = "enable_mod")
    private boolean enable = true;

}

