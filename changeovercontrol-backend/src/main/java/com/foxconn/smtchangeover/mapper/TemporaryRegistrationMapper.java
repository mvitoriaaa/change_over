package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.TemporaryRegistrationDTO;
import com.foxconn.smtchangeover.model.TemporaryRegistration;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        uses = {UserMapper.class}
)
public abstract class TemporaryRegistrationMapper {

    @Mapping(target = "user", ignore = true)
    public abstract TemporaryRegistration toEntity(TemporaryRegistrationDTO.Request request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "user", ignore = true)
    public abstract TemporaryRegistration toEntity(TemporaryRegistrationDTO.Update request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "user", source = "user")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedBy", source = "updatedBy")
    @Mapping(target = "updatedAt", source = "updatedAt")
    public abstract TemporaryRegistrationDTO.Response toResponseDTO(TemporaryRegistration entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "absenceSign", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    public abstract void updateEntityFromDto(
            TemporaryRegistrationDTO.Update dto,
            @MappingTarget TemporaryRegistration entity
    );
}
