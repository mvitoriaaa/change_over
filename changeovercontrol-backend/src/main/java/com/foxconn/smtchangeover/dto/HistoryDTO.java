package com.foxconn.smtchangeover.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.foxconn.smtchangeover.ChangeDetail;
import com.foxconn.smtchangeover.model.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HistoryDTO {
    public enum sourceOfChange {
        FEEDER_LIST(FeederList.class.getSimpleName()),
        FILE(File.class.getSimpleName()),
        BOM(Bom.class.getSimpleName()),
        WO(WorkOrder.class.getSimpleName()),
        WF(Wf.class.getSimpleName()),
        TR_ITEM(TrItem.class.getSimpleName()),
        ASSEMBLY(Assembly.class.getSimpleName()),
        CHECKLIST(Checklist.class.getSimpleName()),
        CHECKLIST_ITENS(ChecklistItens.class.getSimpleName()),
        SUB_ITEM(SubItens.class.getSimpleName()),
        RESOURCE_ITEM(ResourceItems.class.getSimpleName()),
        REQUIREMENT(Requirements.class.getSimpleName()),
        FLOW(Flow.class.getSimpleName()),
        USER_REGISTRATION(UserRegistration.class.getSimpleName()),
        ABSENCE_SIGN(AbsenceSign.class.getSimpleName()),
        OTHER("Other");

        private final String entityName;

        private static final Map<String, sourceOfChange> LOOKUP_MAP = new HashMap<>();

        static {
            for (sourceOfChange type : values()) {
                LOOKUP_MAP.put(type.entityName, type);
            }
        }

        sourceOfChange(String entityName) {
            this.entityName = entityName;
        }

        public String getEntityName() {
            return entityName;
        }

        public static sourceOfChange fromEntityName(String name) {
            return LOOKUP_MAP.getOrDefault(name, OTHER);
        }
    }

    @JsonProperty("id")
    private Long revisionNumber;

    @JsonProperty("revisionDate")
    private LocalDateTime revisionDate;

    @JsonProperty("revisionType")
    private org.hibernate.envers.RevisionType revisionType;

    @JsonProperty("user")
    private String username;

    @JsonProperty("register")
    private String register;

    private sourceOfChange sourceOfChange;

    @JsonProperty("changedFields")
    private ChangeDetail changedFields;

    @JsonProperty("message")
    private String message;

    @JsonProperty("version")
    private String version;
}