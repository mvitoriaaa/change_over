package com.foxconn.smtchangeover.absenceSign;

import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.mapper.AbsenceSignMapper;
import com.foxconn.smtchangeover.model.AbsenceSign;
import com.foxconn.smtchangeover.model.TemporaryRegistration;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.repository.AbsenceSignRepository;
import com.foxconn.smtchangeover.repository.TemporaryResistrationRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import com.foxconn.smtchangeover.repository.UserResgistrationRepository;
import com.foxconn.smtchangeover.service.AbsenceSignService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AbsenceSignService tests")
class AbsenceSignServiceTest {

    @Mock private AbsenceSignRepository absenceSignRepository;
    @Mock private TemporaryResistrationRepository temporaryResistrationRepository;
    @Mock private UserResgistrationRepository userResgistrationRepository;
    @Mock private UserRepository userRepository;
    @Mock private AbsenceSignMapper absenceSignMapper;

    @InjectMocks
    private AbsenceSignService absenceSignService;

    private AbsenceSign mockAbsenceSign;
    private AbsenceSignResponseWithRegistrationsDTO mockResponse;
    private UserRegistration mockUserRegistration;
    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = User.builder().registrationNumber("user001").build();

        mockUserRegistration = UserRegistration.builder().id(1L).build();

        mockAbsenceSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .userRegistration(mockUserRegistration)
                .temporaryRegistrations(new ArrayList<>())
                .build();

        mockResponse = AbsenceSignResponseWithRegistrationsDTO.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrations(new ArrayList<>())
                .build();
    }

    // ---- create ----

    @Test
    @DisplayName("createAbsenceSign saves absence sign without temporary registrations")
    void createAbsenceSign_NullTemporaryRegistrations() {
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .registrationId(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrationsNumbers(null)
                .build();

        when(userResgistrationRepository.findById(1L)).thenReturn(Optional.of(mockUserRegistration));
        when(absenceSignMapper.toEntity(request)).thenReturn(mockAbsenceSign);
        when(absenceSignRepository.save(mockAbsenceSign)).thenReturn(mockAbsenceSign);
        when(absenceSignMapper.toResponseWithRegistrationsDTO(mockAbsenceSign)).thenReturn(mockResponse);

        AbsenceSignResponseWithRegistrationsDTO result = absenceSignService.createAbsenceSign(request);

        assertThat(result).isEqualTo(mockResponse);
        verify(userRepository, never()).findAllById(anyCollection());
        verify(temporaryResistrationRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("createAbsenceSign saves temporary registrations by registration numbers")
    void createAbsenceSign_WithTemporaryRegistrations() {
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .registrationId(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrationsNumbers(List.of("user001", "user002"))
                .build();

        User user1 = User.builder().registrationNumber("user001").build();
        User user2 = User.builder().registrationNumber("user002").build();
        TemporaryRegistration tr1 = TemporaryRegistration.builder().id(1L).user(user1).build();
        TemporaryRegistration tr2 = TemporaryRegistration.builder().id(2L).user(user2).build();

        when(userResgistrationRepository.findById(1L)).thenReturn(Optional.of(mockUserRegistration));
        when(absenceSignMapper.toEntity(request)).thenReturn(mockAbsenceSign);
        when(absenceSignRepository.save(mockAbsenceSign)).thenReturn(mockAbsenceSign);
        when(userRepository.findAllById(anyCollection())).thenReturn(List.of(user1, user2));
        when(temporaryResistrationRepository.saveAll(anyList())).thenReturn(List.of(tr1, tr2));
        when(absenceSignMapper.toResponseWithRegistrationsDTO(mockAbsenceSign)).thenReturn(mockResponse);

        AbsenceSignResponseWithRegistrationsDTO result = absenceSignService.createAbsenceSign(request);

        assertThat(result).isEqualTo(mockResponse);
        verify(userRepository).findAllById(anyCollection());
        verify(temporaryResistrationRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("createAbsenceSign throws when user registration not found")
    void createAbsenceSign_UserRegistrationNotFound() {
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .registrationId(99L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .build();

        when(userResgistrationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> absenceSignService.createAbsenceSign(request));
        verify(absenceSignRepository, never()).save(any());
    }

    @Test
    @DisplayName("createAbsenceSign throws when a temporary user is not found")
    void createAbsenceSign_UserNotFound() {
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .registrationId(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrationsNumbers(List.of("user001", "999"))
                .build();

        when(userResgistrationRepository.findById(1L)).thenReturn(Optional.of(mockUserRegistration));
        when(absenceSignMapper.toEntity(request)).thenReturn(mockAbsenceSign);
        when(absenceSignRepository.save(mockAbsenceSign)).thenReturn(mockAbsenceSign);
        when(userRepository.findAllById(anyCollection()))
                .thenReturn(List.of(User.builder().registrationNumber("user001").build()));

        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> absenceSignService.createAbsenceSign(request));

        assertThat(ex.getMessage()).contains("Users not found for IDs:");
        verify(temporaryResistrationRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("createAbsenceSign throws when temporary registrations exceed limit of 5")
    void createAbsenceSign_ExceedsTemporaryRegistrationsLimit() {
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .registrationId(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrationsNumbers(List.of("u1", "u2", "u3", "u4", "u5", "u6"))
                .build();

        when(userResgistrationRepository.findById(1L)).thenReturn(Optional.of(mockUserRegistration));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> absenceSignService.createAbsenceSign(request));

        assertThat(ex.getMessage()).contains("Maximum number of temporary registrations is 5");
        verify(userRepository, never()).findAllById(anyCollection());
    }

    @Test
    @DisplayName("createAbsenceSign throws when startDate is after endDate")
    void createAbsenceSign_InvalidDates() {
        AbsenceSignRequestWithRegistrationsDTO request = AbsenceSignRequestWithRegistrationsDTO.builder()
                .registrationId(1L)
                .startDate(LocalDate.now().plusDays(5))
                .endDate(LocalDate.now())
                .build();

        when(userResgistrationRepository.findById(1L)).thenReturn(Optional.of(mockUserRegistration));

        assertThrows(IllegalArgumentException.class, () -> absenceSignService.createAbsenceSign(request));
    }

    // ---- update ----

    @Test
    @DisplayName("updateAbsenceSign updates dates without changing temporary registrations when null")
    void updateAbsenceSign_NullTemporaryRegistrations() {
        AbsenceSign existingSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(3))
                .userRegistration(mockUserRegistration)
                .temporaryRegistrations(new ArrayList<>())
                .build();

        AbsenceSignDTO.UpdateWithRegistrations updateRequest = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(10))
                .temporaryRegistrationsNumbers(null)
                .build();

        when(absenceSignRepository.findById(1L)).thenReturn(Optional.of(existingSign));
        when(absenceSignRepository.save(existingSign)).thenReturn(existingSign);
        when(absenceSignMapper.toResponseWithRegistrationsDTO(existingSign)).thenReturn(mockResponse);

        AbsenceSignResponseWithRegistrationsDTO result = absenceSignService.updateAbsenceSign(updateRequest, 1L);

        assertThat(result).isEqualTo(mockResponse);
        verify(temporaryResistrationRepository, never()).deleteAll(anyList());
        verify(temporaryResistrationRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("updateAbsenceSign adds new temporary registrations")
    void updateAbsenceSign_AddsNewRegistrations() {
        AbsenceSign existingSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .userRegistration(mockUserRegistration)
                .temporaryRegistrations(new ArrayList<>())
                .build();

        User user1 = User.builder().registrationNumber("user001").build();
        TemporaryRegistration tr1 = TemporaryRegistration.builder().id(10L).user(user1).build();

        AbsenceSignDTO.UpdateWithRegistrations updateRequest = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrationsNumbers(List.of("user001"))
                .build();

        when(absenceSignRepository.findById(1L)).thenReturn(Optional.of(existingSign));
        when(userRepository.findAllById(anyCollection())).thenReturn(List.of(user1));
        when(temporaryResistrationRepository.saveAll(anyList())).thenReturn(List.of(tr1));
        when(absenceSignRepository.save(existingSign)).thenReturn(existingSign);
        when(absenceSignMapper.toResponseWithRegistrationsDTO(existingSign)).thenReturn(mockResponse);

        absenceSignService.updateAbsenceSign(updateRequest, 1L);

        verify(temporaryResistrationRepository).saveAll(anyList());
        verify(temporaryResistrationRepository, never()).deleteAll(anyList());
    }

    @Test
    @DisplayName("updateAbsenceSign removes temporary registrations no longer in the list")
    void updateAbsenceSign_RemovesStaleRegistrations() {
        User user1 = User.builder().registrationNumber("user001").build();
        User user2 = User.builder().registrationNumber("user002").build();
        TemporaryRegistration tr1 = TemporaryRegistration.builder().id(1L).user(user1).build();
        TemporaryRegistration tr2 = TemporaryRegistration.builder().id(2L).user(user2).build();

        AbsenceSign existingSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .userRegistration(mockUserRegistration)
                .temporaryRegistrations(new ArrayList<>(List.of(tr1, tr2)))
                .build();

        // Only keeping user001, removing user002
        AbsenceSignDTO.UpdateWithRegistrations updateRequest = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrationsNumbers(List.of("user001"))
                .build();

        when(absenceSignRepository.findById(1L)).thenReturn(Optional.of(existingSign));
        when(absenceSignRepository.save(existingSign)).thenReturn(existingSign);
        when(absenceSignMapper.toResponseWithRegistrationsDTO(existingSign)).thenReturn(mockResponse);

        absenceSignService.updateAbsenceSign(updateRequest, 1L);

        verify(temporaryResistrationRepository).deleteAll(argThat(list ->
                ((List<?>) list).size() == 1));
        verify(temporaryResistrationRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("updateAbsenceSign throws when absence sign not found")
    void updateAbsenceSign_NotFound() {
        when(absenceSignRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> absenceSignService.updateAbsenceSign(
                        AbsenceSignDTO.UpdateWithRegistrations.builder()
                                .startDate(LocalDate.now())
                                .endDate(LocalDate.now().plusDays(5))
                                .build(),
                        99L));
    }

    @Test
    @DisplayName("updateAbsenceSign throws when temporary registrations exceed limit of 5")
    void updateAbsenceSign_ExceedsTemporaryRegistrationsLimit() {
        AbsenceSign existingSign = AbsenceSign.builder()
                .id(1L)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .userRegistration(mockUserRegistration)
                .temporaryRegistrations(new ArrayList<>())
                .build();

        AbsenceSignDTO.UpdateWithRegistrations updateRequest = AbsenceSignDTO.UpdateWithRegistrations.builder()
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(5))
                .temporaryRegistrationsNumbers(List.of("u1", "u2", "u3", "u4", "u5", "u6"))
                .build();

        when(absenceSignRepository.findById(1L)).thenReturn(Optional.of(existingSign));

        assertThrows(IllegalArgumentException.class,
                () -> absenceSignService.updateAbsenceSign(updateRequest, 1L));
    }

    // ---- delete ----

    @Test
    @DisplayName("deleteAbsenceSign removes the absence sign")
    void deleteAbsenceSign_Success() {
        when(absenceSignRepository.findById(1L)).thenReturn(Optional.of(mockAbsenceSign));

        absenceSignService.deleteAbsenceSign(1L);

        verify(absenceSignRepository).delete(mockAbsenceSign);
    }

    @Test
    @DisplayName("deleteAbsenceSign throws when not found")
    void deleteAbsenceSign_NotFound() {
        when(absenceSignRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> absenceSignService.deleteAbsenceSign(99L));
    }

    // ---- getAbsenceSignById ----

    @Test
    @DisplayName("getAbsenceSignById returns mapped response")
    void getAbsenceSignById_Success() {
        when(absenceSignRepository.findById(1L)).thenReturn(Optional.of(mockAbsenceSign));
        when(absenceSignMapper.toResponseWithRegistrationsDTO(mockAbsenceSign)).thenReturn(mockResponse);

        AbsenceSignResponseWithRegistrationsDTO result = absenceSignService.getAbsenceSignById(1L);

        assertThat(result).isEqualTo(mockResponse);
    }

    @Test
    @DisplayName("getAbsenceSignById throws when not found")
    void getAbsenceSignById_NotFound() {
        when(absenceSignRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> absenceSignService.getAbsenceSignById(99L));
    }
}