
package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "lineSmt")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id", callSuper = false)
@EntityListeners(AuditingEntityListener.class)
@Audited(withModifiedFlag = true)
@ToString(onlyExplicitlyIncluded = true)
public class LineSmt extends PersistenceMetadata {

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

    @CreatedDate
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    @Audited(modifiedColumnName = "uploaded_at_mod")
    private LocalDateTime uploadedAt;

//    @OneToMany(mappedBy = "lineSmt", orphanRemoval = true, fetch = FetchType.LAZY)
//    @JsonIgnore
//    @AuditMappedBy(mappedBy = "lineSmt")
//    @ToString.Exclude
//    private List<Checklist> checklists = new ArrayList<>();

}