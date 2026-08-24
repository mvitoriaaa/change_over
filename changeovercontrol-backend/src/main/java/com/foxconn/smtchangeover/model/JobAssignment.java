package com.foxconn.smtchangeover.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDate;

@Entity
@Table(name = "job_assignments")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "assignmentId", callSuper = false)
public class JobAssignment extends PersistenceMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Integer assignmentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_number", nullable = false)
    @ToString.Exclude
    @Audited(modifiedColumnName = "registration_number_mod")
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    @ToString.Exclude
    @Audited(modifiedColumnName = "department_id_mod")
    private Department department;

    @Column(name = "start_date")
    @Audited(modifiedColumnName = "start_date_mod")
    private LocalDate startDate;

    @Column(name = "end_date")
    @Audited(modifiedColumnName = "end_date_mod")
    private LocalDate endDate;
}
