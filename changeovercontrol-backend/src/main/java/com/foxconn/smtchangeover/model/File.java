package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.annotations.HistorySummaryField;
import com.foxconn.smtchangeover.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "files")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Audited(withModifiedFlag = true)
@EqualsAndHashCode(of = "id")
@HistorySummaryField(fields = "name", format = "File Name: %s")
public class File {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "file_name")
    @Audited(modifiedColumnName = "file_name_mod")
    private String name;

    @Column(name = "min_io_object_name")
    @Audited(modifiedColumnName = "min_io_object_name_mod")
    private String miniIOObjectName;

    @Column(name = "file_kb")
    @Audited(modifiedColumnName = "file_kb_mod")
    private Long size;

    @Column(name = "content_type")
    @Audited(modifiedColumnName = "content_type_mod")
    private String contentType;

    @Column(name = "upload_date", updatable = false)
    @CreatedDate
    @Audited(modifiedColumnName = "upload_date_mod")
    private LocalDateTime uploadDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Audited(modifiedColumnName = "document_type_mod")
    private DocumentType documentType;

    @Column(name = "user_upload_id")
    @Audited(modifiedColumnName = "user_upload_id_mod")
    private String user;
}