package com.foxconn.smtchangeover.mapper;

import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.model.UserRegistration;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        uses = {UserMapper.class}
)
public interface UserRegistrationMapper {
    @Mapping(target = "position", source = "position")
    @Mapping(target = "responsibility", source = "responsibility")
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "delayMinutes", source = "delayMinutes")
    @Mapping(target = "absenceSigns", ignore = true)
    @Mapping(target = "flow", ignore = true)
    @Mapping(target = "id", ignore = true)
    UserRegistration toEntity(UserRegistrationDTO.Request request);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "position", source = "position")
    @Mapping(target = "responsibility", source = "responsibility")
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "delayMinutes", source = "delayMinutes")
    @Mapping(target = "absenceSigns", ignore = true)
    @Mapping(target = "flow", ignore = true)
    UserRegistration toEntity(UserRegistrationDTO.Update response);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "position", source = "position")
    @Mapping(target = "user", source = "user")
    @Mapping(target = "responsibility", source = "responsibility")
    @Mapping(target = "delayMinutes", source = "delayMinutes")
    @Mapping(target = "absenceSigns", source = "absenceSigns")
    UserRegistrationDTO.Response toResponseDTO(UserRegistration entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "flow", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "absenceSigns", ignore = true)
    void updateEntityFromDto(
            UserRegistrationDTO.Update dto,
            @MappingTarget UserRegistration entity
    );
}
