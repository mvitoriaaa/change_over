package com.foxconn.smtchangeover.flow;

import com.foxconn.smtchangeover.dto.flow.FlowCreateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowDTO;
import com.foxconn.smtchangeover.dto.UseToDTO;
import com.foxconn.smtchangeover.dto.UserRegistrationDTO;
import com.foxconn.smtchangeover.dto.flow.FlowUpdateWithItemsRequestDTO;
import com.foxconn.smtchangeover.dto.flow.FlowWithDepartmentsAndItemsResponseDTO;
import com.foxconn.smtchangeover.enums.UseToEnum;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.filterTerms.FlowFilterTerms;
import com.foxconn.smtchangeover.mapper.FlowMapper;
import com.foxconn.smtchangeover.mapper.UserRegistrationMapper;
import com.foxconn.smtchangeover.model.Flow;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.model.UserRegistration;
import com.foxconn.smtchangeover.repository.FlowRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import com.foxconn.smtchangeover.repository.UserResgistrationRepository;
import com.foxconn.smtchangeover.service.FlowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FlowServiceTest {

    @Mock
    private FlowRepository flowRepository;
    @Mock
    private UserResgistrationRepository userResgistrationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private FlowMapper flowMapper;
    @Mock
    private UserRegistrationMapper registrationMapper;

    @InjectMocks
    private FlowService flowService;

    private Flow mockFlow;
    private FlowDTO.ResponseWithItems mockResponseWithItems;
    private User mockUser;
    private UserRegistration mockUserRegistration;

    @BeforeEach
    void setUp() {
        mockUser = User.builder().registrationNumber("user001").build();
        mockUserRegistration = UserRegistration.builder().id(1L).responsibility(UserResponsibility.APPROVE).user(mockUser).build();
        mockFlow = Flow.builder().id(1L).title("Test Flow").sequential(true).useTo(UseToEnum.CHECKLIST).registration(new ArrayList<>(Collections.singletonList(mockUserRegistration))).build();
        mockResponseWithItems = FlowDTO.ResponseWithItems.builder().id(1L).title("Test Flow").sequential(true).useTo(UseToEnum.CHECKLIST).registration(Collections.singletonList(UserRegistrationDTO.Response.builder().id(1L).build())).build();
    }

    @Test
    void getAllFlows_WithUnsortedPageable() {
        String keyword = "test";
        Pageable pageable = PageRequest.of(0, 10);
        FlowFilterTerms filters = new FlowFilterTerms(null, null, null, null, null);
        when(flowRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(Collections.singletonList(mockFlow)));
        when(flowMapper.toResponseWithDepartmentsDTO(any())).thenReturn(FlowWithDepartmentsAndItemsResponseDTO.builder().id(1L).build());

        Page<FlowWithDepartmentsAndItemsResponseDTO> result = flowService.getAllFlows(pageable, filters);

        assertNotNull(result);
        verify(flowRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getAllFlows_NullKeyword() {
        Pageable pageable = PageRequest.of(0, 10);
        FlowFilterTerms filters = new FlowFilterTerms(null, null, null, null, null);
        when(flowRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(Collections.singletonList(mockFlow)));
        when(flowMapper.toResponseWithDepartmentsDTO(any())).thenReturn(FlowWithDepartmentsAndItemsResponseDTO.builder().id(1L).build());

        Page<FlowWithDepartmentsAndItemsResponseDTO> result = flowService.getAllFlows(pageable, filters);

        assertNotNull(result);
        verify(flowRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getFlowWithItensById_Success() {
        when(flowRepository.findByIdWithOrderedRegistrations(1L)).thenReturn(Optional.of(mockFlow));
        when(flowMapper.toResponseWithItemsDTO(mockFlow)).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.getFlowWithItensById(1L);

        assertEquals(1L, result.getId());
    }

    @Test
    void getFlowWithItensById_NotFound() {
        when(flowRepository.findByIdWithOrderedRegistrations(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> flowService.getFlowWithItensById(1L));
    }

    @Test
    void createFlow_Success() {
        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("New")
                .registration(Collections.singletonList(UserRegistrationDTO.Request.builder().registrationNumber("user001").build()))
                .build();

        when(flowMapper.toEntity(request)).thenReturn(mockFlow);
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(userRepository.findById("user001")).thenReturn(Optional.of(mockUser));
        when(userResgistrationRepository.saveAll(any())).thenReturn(Collections.singletonList(mockUserRegistration));
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Request.class))).thenReturn(mockUserRegistration);

        FlowDTO.ResponseWithItems result = flowService.createFlow(request);

        assertNotNull(result);
    }

    @Test
    void createFlow_NullRegistrations() {
        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder().title("New").registration(null).build();

        when(flowMapper.toEntity(request)).thenReturn(mockFlow);
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.createFlow(request);

        assertNotNull(result);
        verify(userResgistrationRepository, never()).saveAll(any());
    }

    @Test
    void createFlow_UserNotFound() {
        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .registration(Collections.singletonList(UserRegistrationDTO.Request.builder().registrationNumber("999").build()))
                .build();

        when(flowMapper.toEntity(request)).thenReturn(mockFlow);
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(userRepository.findById("999")).thenReturn(Optional.empty());
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Request.class))).thenReturn(mockUserRegistration);

        assertThrows(EntityNotFoundException.class, () -> flowService.createFlow(request));
    }

    @Test
    void updateFlow_Success() {
        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(Collections.singletonList(UserRegistrationDTO.Update.builder().id(1L).registrationNumber("user001").build()))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.updateFlow(updateRequest, 1L);

        assertEquals(1L, result.getId());
    }

    @Test
    void updateFlow_NewRegistration() {
        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(Collections.singletonList(UserRegistrationDTO.Update.builder().registrationNumber("user001").build()))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(userRepository.findById("user001")).thenReturn(Optional.of(mockUser));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Update.class))).thenReturn(mockUserRegistration);

        flowService.updateFlow(updateRequest, 1L);

        verify(flowRepository).save(any());
    }

    @Test
    void updateFlow_IdMismatchInRegistration() {
        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(Collections.singletonList(UserRegistrationDTO.Update.builder().id(99L).registrationNumber("user001").build()))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(userRepository.findById("user001")).thenReturn(Optional.of(mockUser));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Update.class))).thenReturn(mockUserRegistration);

        flowService.updateFlow(updateRequest, 1L);

        verify(flowRepository).save(any());
    }

    @Test
    void updateFlow_NotFound() {
        FlowUpdateWithItemsRequestDTO req = FlowUpdateWithItemsRequestDTO.builder().id(999L).build();
        when(flowRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> flowService.updateFlow(req, 999L));
    }

    @Test
    void getAllUseTo() {
        List<UseToDTO> result = flowService.getAllUseTo(true);
        assertEquals(3, result.size());
    }

    @Test
    void deleteFlow_Success() {
        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        assertDoesNotThrow(() -> flowService.deleteFlow(1L));
        verify(flowRepository).delete(mockFlow);
    }

    @Test
    void deleteFlow_NotFound() {
        when(flowRepository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> flowService.deleteFlow(999L));
    }

    @Test
    void updateFlow_WithNullRegistration() {
        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder().id(1L).registration(null).build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        flowService.updateFlow(updateRequest, 1L);

        verify(flowRepository).save(any());
    }

    @Test
    void updateFlow_DeleteExistingRegistrations() {
        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder().id(1L).registration(Collections.emptyList()).build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        flowService.updateFlow(updateRequest, 1L);

        verify(userResgistrationRepository).deleteAllById(anyList());
    }

    @Test
    void updateFlow_FilterRegistrationsWithNullId() {
        UserRegistration existingReg = UserRegistration.builder().id(1L).user(mockUser).build();
        UserRegistration newReg1 = UserRegistration.builder().id(null).build();
        UserRegistration newReg2 = UserRegistration.builder().id(null).build();
        UserRegistration existingReg2 = UserRegistration.builder().id(null).build();

        mockFlow.setRegistration(new ArrayList<>(List.of(existingReg)));

        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(List.of(
                        UserRegistrationDTO.Update.builder().id(1L).registrationNumber("user001").build(),
                        UserRegistrationDTO.Update.builder().id(null).registrationNumber("user001").build(),
                        UserRegistrationDTO.Update.builder().id(null).registrationNumber("user001").build(),
                        UserRegistrationDTO.Update.builder().id(99L).registrationNumber("user001").build()
                ))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(userRepository.findById("user001")).thenReturn(Optional.of(mockUser));
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Update.class)))
                .thenReturn(newReg1, newReg2, existingReg2);
        when(userResgistrationRepository.saveAll(any())).thenReturn(List.of(newReg1, newReg2, existingReg2));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.updateFlow(updateRequest, 1L);

        assertNotNull(result);
        verify(userResgistrationRepository).saveAll(argThat(iterable -> {
            List<UserRegistration> list = new ArrayList<>();
            iterable.forEach(list::add);
            return list.size() == 3 && list.stream().anyMatch(reg -> reg.getId() == null);
        }));
    }

    @Test
    void getAllFlows_UnsortedPageable_CreatesNewSortedPageable() {
        String keyword = "test";
        Pageable unsortedPageable = PageRequest.of(2, 5);
        FlowFilterTerms filters = new FlowFilterTerms(null, null, null, null, null);
        Page<Flow> mockPage = new PageImpl<>(Collections.singletonList(mockFlow));

        when(flowRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(mockPage);
        when(flowMapper.toResponseWithDepartmentsDTO(any())).thenReturn(FlowWithDepartmentsAndItemsResponseDTO.builder().id(1L).build());

        Page<FlowWithDepartmentsAndItemsResponseDTO> result = flowService.getAllFlows(unsortedPageable, filters);

        assertNotNull(result);
        verify(flowRepository).findAll(
                any(Specification.class),
                argThat((Pageable pageable) ->
                        pageable.getPageNumber() == 2 &&
                                pageable.getPageSize() == 5 &&
                                !pageable.getSort().isUnsorted() &&
                                pageable.getSort().getOrderFor("title") != null
                )
        );
    }

    @Test
    void getAllFlows_SortedPageable_UsesOriginalPageable() {
        String keyword = "test";
        Pageable sortedPageable = PageRequest.of(1, 10,
                org.springframework.data.domain.Sort.by("title").descending());
        FlowFilterTerms filters = new FlowFilterTerms(null, null, null, null, null);
        Page<Flow> mockPage = new PageImpl<>(Collections.singletonList(mockFlow));

        when(flowRepository.findAll(any(Specification.class), eq(sortedPageable))).thenReturn(mockPage);
        when(flowMapper.toResponseWithDepartmentsDTO(any())).thenReturn(FlowWithDepartmentsAndItemsResponseDTO.builder().id(1L).build());

        Page<FlowWithDepartmentsAndItemsResponseDTO> result = flowService.getAllFlows(sortedPageable, filters);

        assertNotNull(result);
        verify(flowRepository).findAll(any(Specification.class), eq(sortedPageable));
    }

    @Test
    void setRelationship_UserFoundInCache() {
        User cachedUser = User.builder().registrationNumber("user001").build();
        UserRegistration newReg1 = UserRegistration.builder().build();
        UserRegistration newReg2 = UserRegistration.builder().build();

        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("New Flow")
                .registration(List.of(
                        UserRegistrationDTO.Request.builder().registrationNumber("user001").build(),
                        UserRegistrationDTO.Request.builder().registrationNumber("user001").build()
                ))
                .build();

        when(flowMapper.toEntity(request)).thenReturn(mockFlow);
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(userRepository.findById("user001")).thenReturn(Optional.of(cachedUser));
        when(userResgistrationRepository.saveAll(any())).thenReturn(List.of(newReg1, newReg2));
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Request.class))).thenReturn(newReg1, newReg2);

        FlowDTO.ResponseWithItems result = flowService.createFlow(request);

        assertNotNull(result);
        verify(userRepository, times(1)).findById("user001");
        verify(registrationMapper, times(2)).toEntity(any(UserRegistrationDTO.Request.class));
    }

    @Test
    void setRelationship_UserNotInCache() {
        User user1 = User.builder().registrationNumber("user001").build();
        User user2 = User.builder().registrationNumber("user002").build();
        UserRegistration newReg1 = UserRegistration.builder().build();
        UserRegistration newReg2 = UserRegistration.builder().build();

        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("New Flow")
                .registration(List.of(
                        UserRegistrationDTO.Request.builder().registrationNumber("user001").build(),
                        UserRegistrationDTO.Request.builder().registrationNumber("user002").build()
                ))
                .build();

        when(flowMapper.toEntity(request)).thenReturn(mockFlow);
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(userRepository.findById("user001")).thenReturn(Optional.of(user1));
        when(userRepository.findById("user002")).thenReturn(Optional.of(user2));
        when(userResgistrationRepository.saveAll(any())).thenReturn(List.of(newReg1, newReg2));
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Request.class))).thenReturn(newReg1, newReg2);

        FlowDTO.ResponseWithItems result = flowService.createFlow(request);

        assertNotNull(result);
        verify(userRepository, times(1)).findById("user001");
        verify(userRepository, times(1)).findById("user002");
    }

    @Test
    void updateFlow_MixedRegistrationIds_TestsFilterLine() {
        UserRegistration existingReg = UserRegistration.builder().id(1L).user(mockUser).build();
        mockFlow.setRegistration(new ArrayList<>(List.of(existingReg)));

        UserRegistration newRegWithNullId = UserRegistration.builder().id(null).build();
        UserRegistration newRegWithId = UserRegistration.builder().id(999L).build();
        UserRegistration anotherNewRegWithNullId = UserRegistration.builder().id(null).build();

        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(List.of(
                        UserRegistrationDTO.Update.builder().id(1L).registrationNumber("user001").build(),
                        UserRegistrationDTO.Update.builder().id(null).registrationNumber("user001").build(),
                        UserRegistrationDTO.Update.builder().id(888L).registrationNumber("user001").build(),
                        UserRegistrationDTO.Update.builder().id(null).registrationNumber("user001").build()
                ))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(userRepository.findById("user001")).thenReturn(Optional.of(mockUser));
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Update.class)))
                .thenReturn(newRegWithNullId, newRegWithId, anotherNewRegWithNullId);
        when(userResgistrationRepository.saveAll(any())).thenReturn(List.of(newRegWithNullId, anotherNewRegWithNullId));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.updateFlow(updateRequest, 1L);

        assertNotNull(result);
        verify(userResgistrationRepository).saveAll(argThat(iterable -> {
            List<UserRegistration> list = new ArrayList<>();
            iterable.forEach(list::add);
            return list.size() == 2 && list.stream().allMatch(reg -> reg.getId() == null);
        }));
    }

    @Test
    void updateFlow_OnlyNullIdRegistrations() {
        UserRegistration existingReg = UserRegistration.builder().id(1L).user(mockUser).build();
        mockFlow.setRegistration(new ArrayList<>(List.of(existingReg)));

        UserRegistration newReg1 = UserRegistration.builder().id(null).build();
        UserRegistration newReg2 = UserRegistration.builder().id(null).build();

        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(List.of(
                        UserRegistrationDTO.Update.builder().id(null).registrationNumber("user001").build(),
                        UserRegistrationDTO.Update.builder().id(null).registrationNumber("user001").build()
                ))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(userRepository.findById("user001")).thenReturn(Optional.of(mockUser));
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Update.class))).thenReturn(newReg1, newReg2);
        when(userResgistrationRepository.saveAll(any())).thenReturn(List.of(newReg1, newReg2));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.updateFlow(updateRequest, 1L);

        assertNotNull(result);
        verify(userResgistrationRepository).saveAll(argThat(iterable -> {
            List<UserRegistration> list = new ArrayList<>();
            iterable.forEach(list::add);
            return list.size() == 2;
        }));
    }

    @Test
    void updateFlow_ChangeUserOfExistingRegistration() {
        User oldUser = User.builder().registrationNumber("oldUser").build();
        UserRegistration existingReg = UserRegistration.builder().id(1L).user(oldUser).build();
        mockFlow.setRegistration(new ArrayList<>(List.of(existingReg)));

        User newUser = User.builder().registrationNumber("newUser").build();
        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(List.of(
                        UserRegistrationDTO.Update.builder().id(1L).registrationNumber("newUser").build()
                ))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(userRepository.findById("newUser")).thenReturn(Optional.of(newUser));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        flowService.updateFlow(updateRequest, 1L);

        verify(userRepository).findById("newUser");
        verify(flowRepository).save(any());
    }

    @Test
    void createFlow_EmptyRegistrationList() {
        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("New Flow")
                .registration(Collections.emptyList())
                .build();

        when(flowMapper.toEntity(request)).thenReturn(mockFlow);
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(userResgistrationRepository.saveAll(any())).thenReturn(Collections.emptyList());
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.createFlow(request);

        assertNotNull(result);
        verify(userResgistrationRepository).saveAll(Collections.emptyList());
    }

    @Test
    void getAllFlows_WithEmptyKeyword() {
        Pageable pageable = PageRequest.of(0, 10);
        FlowFilterTerms filters = new FlowFilterTerms(null, null, null, null, null);
        when(flowRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.emptyList()));

        Page<FlowWithDepartmentsAndItemsResponseDTO> result = flowService.getAllFlows(pageable, filters);

        assertNotNull(result);
        verify(flowRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void createFlow_MultipleRegistrationsSameUser() {
        UserRegistration reg1 = UserRegistration.builder().id(null).build();
        UserRegistration reg2 = UserRegistration.builder().id(null).build();
        UserRegistration reg3 = UserRegistration.builder().id(null).build();

        FlowCreateWithItemsRequestDTO request = FlowCreateWithItemsRequestDTO.builder()
                .title("New Flow")
                .registration(List.of(
                        UserRegistrationDTO.Request.builder().registrationNumber("user001").build(),
                        UserRegistrationDTO.Request.builder().registrationNumber("user001").build(),
                        UserRegistrationDTO.Request.builder().registrationNumber("user001").build()
                ))
                .build();

        when(flowMapper.toEntity(request)).thenReturn(mockFlow);
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(userRepository.findById("user001")).thenReturn(Optional.of(mockUser));
        when(registrationMapper.toEntity(any(UserRegistrationDTO.Request.class))).thenReturn(reg1, reg2, reg3);
        when(userResgistrationRepository.saveAll(any())).thenReturn(List.of(reg1, reg2, reg3));
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.createFlow(request);

        assertNotNull(result);
        verify(userRepository, times(1)).findById("user001");
    }

    @Test
    void updateFlow_SameUserNoChange() {
        UserRegistration existingReg = UserRegistration.builder().id(1L).user(mockUser).build();
        mockFlow.setRegistration(new ArrayList<>(List.of(existingReg)));

        FlowUpdateWithItemsRequestDTO updateRequest = FlowUpdateWithItemsRequestDTO.builder()
                .id(1L)
                .registration(List.of(
                        UserRegistrationDTO.Update.builder().id(1L).registrationNumber("user001").build()
                ))
                .build();

        when(flowRepository.findById(1L)).thenReturn(Optional.of(mockFlow));
        when(flowRepository.save(any())).thenReturn(mockFlow);
        when(flowMapper.toResponseWithItemsDTO(any())).thenReturn(mockResponseWithItems);

        FlowDTO.ResponseWithItems result = flowService.updateFlow(updateRequest, 1L);

        assertNotNull(result);
        verify(userRepository, never()).findById(any());
    }
}
