package com.foxconn.smtchangeover.userRegistration;

import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.mapper.UserRegistrationMapper;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class UserRegistrationMapperTest {

    @Autowired
    private UserRegistrationMapper mapper;

    @Test
    void shouldMapRequestDtoToEntity() {
        // given
        UserRegistrationDTO.Request request = new UserRegistrationDTO.Request();
        request.setRegistrationNumber("user001");
        request.setPosition(1);
        request.setResponsibility(UserResponsibility.APPROVE);

        // when
        UserRegistration result = mapper.toEntity(request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getPosition()).isEqualTo(request.getPosition());
        assertThat(result.getResponsibility()).isEqualTo(request.getResponsibility());
        assertThat(result.getUser()).isNull();
        assertThat(result.getId()).isNull();
    }

    @Test
    void shouldMapUpdateDtoToEntity() {
        // given
        UserRegistrationDTO.Update update = new UserRegistrationDTO.Update();
        update.setId(1L);
        update.setRegistrationNumber("user002");
        update.setPosition(2);
        update.setResponsibility(UserResponsibility.OBSERVER);

        // when
        UserRegistration result = mapper.toEntity(update);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(update.getId());
        assertThat(result.getPosition()).isEqualTo(update.getPosition());
        assertThat(result.getResponsibility()).isEqualTo(update.getResponsibility());
        assertThat(result.getUser()).isNull();
    }

    @Test
    void shouldMapEntityToResponseDto() {
        // given
        User user = User.builder()
                .registrationNumber("user001")
                .build();

        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setUser(user);
        entity.setPosition(1);
        entity.setResponsibility(UserResponsibility.APPROVE);

        // when
        UserRegistrationDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(entity.getId());
        assertThat(result.getPosition()).isEqualTo(entity.getPosition());
        assertThat(result.getResponsibility()).isEqualTo(entity.getResponsibility());
        assertThat(result.getUser()).isNotNull();
        assertThat(result.getUser().getRegistrationNumber()).isEqualTo(user.getUsername());
    }

    @Test
    void shouldUpdateEntityFromDto() {
        // given
        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setPosition(1);
        entity.setResponsibility(UserResponsibility.APPROVE);

        UserRegistrationDTO.Update update = new UserRegistrationDTO.Update();
        update.setPosition(2);
        update.setResponsibility(UserResponsibility.OBSERVER);

        // when
        mapper.updateEntityFromDto(update, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L); // should not change (ignored)
        assertThat(entity.getPosition()).isEqualTo(2); // should change
        assertThat(entity.getResponsibility()).isEqualTo(UserResponsibility.OBSERVER); // should change
        assertThat(entity.getUser()).isNull(); // should not change (ignored)
    }

    @Test
    void shouldHandleNullInputForRequestToEntity() {
        // when
        UserRegistration result = mapper.toEntity((UserRegistrationDTO.Request) null);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldHandleNullInputForUpdateToEntity() {
        // when
        UserRegistration result = mapper.toEntity((UserRegistrationDTO.Update) null);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldHandleNullInputForEntityToResponse() {
        // when
        UserRegistrationDTO.Response result = mapper.toResponseDTO(null);

        // then
        assertThat(result).isNull();
    }

    @Test
    void shouldHandleNullInputForUpdateEntityFromDto() {
        // given
        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setPosition(1);
        entity.setResponsibility(UserResponsibility.APPROVE);

        // when
        mapper.updateEntityFromDto(null, entity);

        // then
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getPosition()).isEqualTo(1);
        assertThat(entity.getResponsibility()).isEqualTo(UserResponsibility.APPROVE);
    }

    @Test
    void shouldHandleNullTargetForUpdateEntityFromDto() {
        // given
        UserRegistrationDTO.Update update = new UserRegistrationDTO.Update();
        update.setPosition(2);

        // when & then
        assertThatThrownBy(() -> mapper.updateEntityFromDto(update, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldHandleEntityWithNullUser() {
        // given
        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setUser(null);
        entity.setPosition(1);
        entity.setResponsibility(UserResponsibility.APPROVE);

        // when
        UserRegistrationDTO.Response result = mapper.toResponseDTO(entity);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(entity.getId());
        assertThat(result.getUser()).isNull();
        assertThat(result.getPosition()).isEqualTo(entity.getPosition());
        assertThat(result.getResponsibility()).isEqualTo(entity.getResponsibility());
    }

    @Test
    void shouldUpdateEntityFromDtoWithNullFields() {
        // given
        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setPosition(1);
        entity.setResponsibility(UserResponsibility.APPROVE);

        UserRegistrationDTO.Update updateWithNulls = new UserRegistrationDTO.Update();
        // all fields null by default

        // when
        mapper.updateEntityFromDto(updateWithNulls, entity);

        // then (IGNORE null strategy: nothing changes)
        assertThat(entity.getId()).isEqualTo(1L);
        assertThat(entity.getPosition()).isEqualTo(1); // should not change
        assertThat(entity.getResponsibility()).isEqualTo(UserResponsibility.APPROVE); // should not change
    }

    @Test
    void shouldMapRequestDtoWithAllResponsibilityValues() {
        UserRegistrationDTO.Request approveRequest = new UserRegistrationDTO.Request();
        approveRequest.setRegistrationNumber("user001");
        approveRequest.setResponsibility(UserResponsibility.APPROVE);

        UserRegistrationDTO.Request observerRequest = new UserRegistrationDTO.Request();
        observerRequest.setRegistrationNumber("user002");
        observerRequest.setResponsibility(UserResponsibility.OBSERVER);

        UserRegistration result1 = mapper.toEntity(approveRequest);
        UserRegistration result2 = mapper.toEntity(observerRequest);

        assertThat(result1.getResponsibility()).isEqualTo(UserResponsibility.APPROVE);
        assertThat(result2.getResponsibility()).isEqualTo(UserResponsibility.OBSERVER);
    }

    @Test
    void shouldMapUpdateDtoWithDifferentPositionValues() {
        UserRegistrationDTO.Update update1 = new UserRegistrationDTO.Update();
        update1.setPosition(0);

        UserRegistrationDTO.Update update2 = new UserRegistrationDTO.Update();
        update2.setPosition(999);

        UserRegistration result1 = mapper.toEntity(update1);
        UserRegistration result2 = mapper.toEntity(update2);

        assertThat(result1.getPosition()).isEqualTo(0);
        assertThat(result2.getPosition()).isEqualTo(999);
    }

    @Test
    void shouldUpdateOnlyPositionField() {
        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setPosition(1);
        entity.setResponsibility(UserResponsibility.APPROVE);

        UserRegistrationDTO.Update update = new UserRegistrationDTO.Update();
        update.setPosition(5);

        mapper.updateEntityFromDto(update, entity);

        assertThat(entity.getPosition()).isEqualTo(5);
        assertThat(entity.getResponsibility()).isEqualTo(UserResponsibility.APPROVE); // unchanged
    }

    @Test
    void shouldMapEntityWithAllFieldsPopulated() {
        User user = User.builder()
                .registrationNumber("jsmith")
                .build();

        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setUser(user);
        entity.setPosition(5);
        entity.setResponsibility(UserResponsibility.OBSERVER);

        UserRegistrationDTO.Response result = mapper.toResponseDTO(entity);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUser().getRegistrationNumber()).isEqualTo("jsmith");
        assertThat(result.getPosition()).isEqualTo(5);
        assertThat(result.getResponsibility()).isEqualTo(UserResponsibility.OBSERVER);
    }

    @Test
    void shouldUpdateMultipleFieldsSimultaneously() {
        UserRegistration entity = new UserRegistration();
        entity.setId(1L);
        entity.setPosition(1);
        entity.setResponsibility(UserResponsibility.APPROVE);

        UserRegistrationDTO.Update update = new UserRegistrationDTO.Update();
        update.setPosition(2);
        update.setResponsibility(UserResponsibility.OBSERVER);

        mapper.updateEntityFromDto(update, entity);

        assertThat(entity.getPosition()).isEqualTo(2);
        assertThat(entity.getResponsibility()).isEqualTo(UserResponsibility.OBSERVER);
    }
}
