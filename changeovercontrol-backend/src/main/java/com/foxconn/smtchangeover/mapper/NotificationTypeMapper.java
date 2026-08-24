package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.NotificationTypeDTO;
import com.foxconn.smtchangeover.model.NotificationType;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public abstract class NotificationTypeMapper {

    public abstract NotificationType toEntity(NotificationTypeDTO.Request request);

    public abstract NotificationTypeDTO.Response toResponseDTO(NotificationType entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    public abstract void updateEntityFromDto(NotificationTypeDTO.Request dto, @MappingTarget NotificationType entity);
}
