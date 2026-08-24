package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedBy;

@Entity
@Table(name = "post")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@Audited(withModifiedFlag = true)
public class Post extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    @Audited(modifiedColumnName = "name_mod")
    private String name;

    @Column(name = "description")
    @Audited(modifiedColumnName = "description_mod")
    private String description;

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false)
    @Audited(modifiedColumnName = "created_by_mod")
    private String createdBy;
}
