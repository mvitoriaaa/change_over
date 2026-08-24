package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.checklist.ChecklistFullDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistRequestDTO;
import com.foxconn.smtchangeover.dto.checklist.ChecklistResponseDTO;
import com.foxconn.smtchangeover.dto.checklist.ItensChecklistRequestDTO;
import com.foxconn.smtchangeover.model.Checklist;
import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.ResourceItems;
import com.foxconn.smtchangeover.model.SubItens;
import org.mapstruct.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ChecklistMapper {

    // Mapeia de DTO para a entidade Checklist
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "totalTime", source = "totalTime")
    Checklist toEntity(ChecklistRequestDTO dto);

    // Mapeia Checklist para o DTO de resposta
    @Mapping(target = "totalTime", source = "totalTime")
    @Mapping(target = "enable", source = "enable")
//    @Mapping(target = "version", source = "version")
    @Mapping(target = "uploadedAt", source = "createdAt")
    @Mapping(target = "templateName", source = "templateName")
    @Mapping(target = "isDefaultTemplate", source = "isDefaultTemplate")
//    @Mapping(target = "duplicate", source = "duplicate")
    ChecklistResponseDTO toResponse(Checklist checklist);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "templateName", source = "templateName")
    @Mapping(target = "isDefaultTemplate", source = "isDefaultTemplate")
    @Mapping(target = "enable", source = "enable")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "totalTime", source = "totalTime")
//    @Mapping(target = "version", source = "version")
    @Mapping(target = "observation", source = "observation")
    @Mapping(target = "itensChecklist", source = "checklistItens", qualifiedByName = "mapChecklistItens")
    ChecklistFullDTO toChecklistFullDTO(Checklist checklist);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "position", source = "position")
    @Mapping(target = "activityTime", source = "activityTime")
    @Mapping(target = "post", source = "post")
    @Mapping(target = "department", source = "department")
    @Mapping(target = "requirements", expression = "java(mapRequirements(entity))")
    @Mapping(target = "resourceItems", expression = "java(mapResourceItems(entity.getResourceItems()))")
    @Mapping(target = "subItens", expression = "java(mapSubItens(entity.getSubItens()))")
    ChecklistFullDTO.ChecklistItemDTO toChecklistItemDTO(ChecklistItens entity);

    @Named("mapChecklistItens")
    default List<ChecklistFullDTO.ChecklistItemDTO> mapChecklistItens(List<ChecklistItens> itens) {
        if (itens == null || itens.isEmpty()) {
            return new ArrayList<>();
        }

        return itens.stream()
                .map(item -> toChecklistItemDTO(item))
                .collect(Collectors.toList());
    }

    // Métodos auxiliares para mapear propriedades específicas
    default List<ChecklistFullDTO.RequiredDTO> mapRequirements(ChecklistItens entity) {
        if (entity.getDependentRequirements() == null || entity.getDependentRequirements().isEmpty()) {
            return new ArrayList<>();
        }

        return entity.getDependentRequirements().stream()
                .map(req -> ChecklistFullDTO.RequiredDTO.builder()
                        .idItem(req.getRequiredChecklistItem().getId())
                        .description(req.getRequiredChecklistItem().getDescription())
                        .build())
                .collect(Collectors.toList());
    }

    default List<ChecklistFullDTO.ResourceItemDTO> mapResourceItems(Set<ResourceItems> resources) {
        if (resources == null || resources.isEmpty()) {
            return new ArrayList<>();
        }

        return resources.stream()
                .map(resource -> ChecklistFullDTO.ResourceItemDTO.builder()
                        .id(resource.getId())
                        .resourceId(resource.getResource().getId())
                        .quantity(resource.getQuantity())
                        .build())
                .collect(Collectors.toList());
    }

    default List<ChecklistFullDTO.SubItemDTO> mapSubItens(Set<SubItens> subItens) {
        if (subItens == null || subItens.isEmpty()) {
            return new ArrayList<>();
        }

        return subItens.stream()
                .map(subItem -> ChecklistFullDTO.SubItemDTO.builder()
                        .id(subItem.getId())
                        .description(subItem.getDescription())
                        .build())
                .collect(Collectors.toList());
    }

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
//    @Mapping(target = "version", ignore = true)
    @Mapping(target = "checklistItens", ignore = true)
//    @Mapping(target = "checklistTemplate", ignore = true)
    @Mapping(target = "templateName", ignore = true)
    void updateEntityFromDto(
            ChecklistRequestDTO dto,
            @MappingTarget Checklist entity
    );


}
