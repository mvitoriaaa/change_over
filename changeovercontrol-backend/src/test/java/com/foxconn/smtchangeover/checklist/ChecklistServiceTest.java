package com.foxconn.smtchangeover.checklist;

import com.foxconn.smtchangeover.dto.checklist.*;
import com.foxconn.smtchangeover.enums.UserResponsibility;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.ResourceAlreadyExistsException;
import com.foxconn.smtchangeover.mapper.ChecklistMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.*;
import com.foxconn.smtchangeover.service.ChecklistService;
import com.foxconn.smtchangeover.service.CrudChecklistItensService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChecklistServiceTest {

    @InjectMocks
    private ChecklistService checklistService;

    @InjectMocks
    private CrudChecklistItensService crudChecklistItensService;

    @Mock
    private ChecklistRepository checklistRepository;

    @Mock
    private ChecklistItensRepository checklistItensRepository;

    @Mock
    private ChecklistMapper mapper;

    @Mock
    private FlowRepository flowRepository;

    @Mock
    private ChecklistItensRepository itensChecklistRepository;

    @Mock
    private RequirementsRepository requirementsRepository;

    @Mock
    private PostRepository postRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private CommentsItensRepository commentsItensRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    private Checklist checklist;

    @BeforeEach
    void setUp() {
        checklist = Checklist.builder()
                .id(1L)
                .templateName("Template A")
                .enable(true)
                .observation("Test Observation")
                .checklistItens(Collections.emptyList())
                .build();
    }

    @Test
    void shouldCreateChecklist() {
        ChecklistRequestDetailsDTO dto = new ChecklistRequestDetailsDTO();
        ChecklistRequestDTO checklistRequestDTO = mock(ChecklistRequestDTO.class);

        when(checklistRequestDTO.getTemplateName()).thenReturn("Template A");
        when(checklistRequestDTO.toEntity()).thenReturn(checklist);
        dto.setChecklist(checklistRequestDTO);

        when(checklistRepository.existsByTemplateName("Template A")).thenReturn(false);
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(i -> i.getArgument(0));

        Checklist createdChecklist = checklistService.createChecklist(dto);

        assertThat(createdChecklist).isNotNull();
        verify(checklistRepository, times(1)).save(any(Checklist.class));
    }

    @Test
    void shouldThrowExceptionWhenChecklistAlreadyExists() {
        ChecklistRequestDetailsDTO dto = new ChecklistRequestDetailsDTO();
        ChecklistRequestDTO checklistRequestDTO = mock(ChecklistRequestDTO.class);

        when(checklistRequestDTO.getTemplateName()).thenReturn("Template A");
        dto.setChecklist(checklistRequestDTO);

        when(checklistRepository.existsByTemplateName("Template A")).thenReturn(true);

        assertThrows(ResourceAlreadyExistsException.class, () -> checklistService.createChecklist(dto));
        verify(checklistRepository, never()).save(any(Checklist.class));
    }

    @Test
    void shouldDuplicateChecklist() {
        Flow flow = Flow.builder()
                .id(1L)
                .title("Approval Flow 1")
                .createdBy("User 1")
                .build();

        checklist.setFlow(flow);
        checklist.setChecklistItens(Collections.emptyList());

        ChecklistFullDTO checklistFullDTO = ChecklistFullDTO.builder()
                .id(1L)
                .templateName("Template A")
                .enable(true)
                .status("NEW")
                .observation("Test Observation")
                .itensChecklist(Collections.emptyList())
                .build();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(flowRepository.findById(1L)).thenReturn(Optional.of(flow));
        when(mapper.toChecklistFullDTO(any(Checklist.class))).thenReturn(checklistFullDTO);
        when(checklistRepository.save(any(Checklist.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChecklistFullDTO duplicatedChecklist = checklistService.duplicateChecklist(1L);

        assertThat(duplicatedChecklist).isNotNull();
        assertThat(duplicatedChecklist.getTemplateName()).isEqualTo("Template A");
        verify(checklistRepository, times(1)).save(any(Checklist.class));
        verify(checklistItensRepository, never()).save(any(ChecklistItens.class));
    }

    @Test
    void shouldThrowExceptionWhenChecklistToDuplicateNotFound() {
        when(checklistRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> checklistService.duplicateChecklist(1L));
        verify(checklistRepository, never()).save(any(Checklist.class));
    }

    @Test
    void shouldCreateChecklistWithChecklistTemplate() {
        ChecklistRequestDetailsDTO dto = new ChecklistRequestDetailsDTO();
        ChecklistRequestDTO checklistRequestDTO = mock(ChecklistRequestDTO.class);

        when(checklistRequestDTO.getTemplateName()).thenReturn("Template A");
        when(checklistRequestDTO.toEntity()).thenReturn(checklist);
        dto.setChecklist(checklistRequestDTO);

        when(checklistRepository.existsByTemplateName("Template A")).thenReturn(false);
        when(checklistRepository.save(any(Checklist.class))).thenReturn(checklist);

        Checklist createdChecklist = checklistService.createChecklist(dto);

        assertThat(createdChecklist).isNotNull();
        verify(checklistRepository).save(any(Checklist.class));
    }

    @Test
    void shouldCreateChecklistWithApprovalFlow() {
        ChecklistRequestDetailsDTO dto = new ChecklistRequestDetailsDTO();
        ChecklistRequestDTO checklistRequestDTO = mock(ChecklistRequestDTO.class);
        ChecklistApprovalDTO approvalDTO = new ChecklistApprovalDTO();
        approvalDTO.setId(1L);
        dto.setChecklistApproval(approvalDTO);

        Employee approvalEmployee = new Employee();
        approvalEmployee.setFullName("Test Approver");
        User approvalUser = User.builder().registrationNumber("user001").build();
        approvalUser.setEmployee(approvalEmployee);

        Flow approvalFlow = Flow.builder()
                .id(1L)
                .registration(Collections.singletonList(
                        UserRegistration.builder()
                                .responsibility(UserResponsibility.APPROVE)
                                .user(approvalUser)
                                .build()
                ))
                .build();

        when(checklistRequestDTO.getTemplateName()).thenReturn("Template A");
        when(checklistRequestDTO.toEntity()).thenReturn(checklist);
        when(checklistRepository.existsByTemplateName("Template A")).thenReturn(false);
        when(flowRepository.findById(1L)).thenReturn(Optional.of(approvalFlow));
        when(checklistRepository.save(any(Checklist.class))).thenReturn(checklist);

        dto.setChecklist(checklistRequestDTO);

        Checklist createdChecklist = checklistService.createChecklist(dto);

        assertThat(createdChecklist).isNotNull();
        verify(checklistRepository, atLeast(1)).save(any(Checklist.class));
    }

    @Test
    void shouldCreateChecklistWithItens() {
        ChecklistRequestDetailsDTO<ItensChecklistRequestDTO> dto = new ChecklistRequestDetailsDTO<>();
        ChecklistRequestDTO checklistRequestDTO = mock(ChecklistRequestDTO.class);
        List<ItensChecklistRequestDTO> itens = Collections.singletonList(
                ItensChecklistRequestDTO.builder()
                        .position(1L)
                        .postId(1L)
                        .departmentId(1L)
                        .description("Test Item")
                        .build()
        );

        Post post = new Post();
        post.setId(1L);
        Department department = new Department();
        department.setId(1L);

        when(checklistRequestDTO.getTemplateName()).thenReturn("Template A");
        when(checklistRequestDTO.toEntity()).thenReturn(checklist);
        when(checklistRepository.existsByTemplateName("Template A")).thenReturn(false);
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(checklistRepository.save(any(Checklist.class))).thenReturn(checklist);

        dto.setChecklist(checklistRequestDTO);
        dto.setItensChecklist(itens);

        Checklist createdChecklist = checklistService.createChecklist(dto);

        assertThat(createdChecklist).isNotNull();
        verify(checklistItensRepository, times(1)).saveAll(anyList());
    }

    @Test
    void shouldThrowExceptionWhenApprovalFlowNotFound() {
        ChecklistRequestDetailsDTO dto = new ChecklistRequestDetailsDTO();
        ChecklistRequestDTO checklistRequestDTO = mock(ChecklistRequestDTO.class);
        ChecklistApprovalDTO approvalDTO = new ChecklistApprovalDTO();
        approvalDTO.setId(1L);
        dto.setChecklistApproval(approvalDTO);

        when(checklistRequestDTO.getTemplateName()).thenReturn("Template A");
        when(checklistRequestDTO.toEntity()).thenReturn(checklist);
        when(checklistRepository.existsByTemplateName("Template A")).thenReturn(false);
        when(flowRepository.findById(1L)).thenReturn(Optional.empty());

        dto.setChecklist(checklistRequestDTO);

        assertThrows(IllegalArgumentException.class, () -> checklistService.createChecklist(dto));
        verify(checklistRepository, never()).save(any(Checklist.class));
    }

    @Test
    void shouldCreateItensChecklistSuccessfully() {
        LocalTime activityTime = LocalTime.of(1, 30, 0);
        ItensChecklistRequestDTO dto = ItensChecklistRequestDTO.builder()
                .checklistId(1L)
                .postId(1L)
                .departmentId(1L)
                .description("Test Item")
                .position(1L)
                .activityTime(activityTime)
                .build();

        Checklist checklist = Checklist.builder()
                .id(1L)
                .templateName("Test Checklist")
                .totalTime(null)
                .build();

        Post post = Post.builder().id(1L).name("Test Post").build();
        Department department = Department.builder().id(1L).name("Test Department").build();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(checklistItensRepository.save(any(ChecklistItens.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(checklistRepository.save(any(Checklist.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ItensChecklistResponseDTO response = crudChecklistItensService.createItensChecklist(dto);

        assertThat(response).isNotNull();
        assertThat(response.getChecklistName()).isEqualTo("Test Checklist");
        assertThat(response.getPostName()).isEqualTo("Test Post");
        assertThat(response.getDepartmentName()).isEqualTo("Test Department");
        assertThat(response.getActivityTime()).isEqualTo(activityTime);

        verify(checklistRepository).save(argThat(savedChecklist ->
                savedChecklist.getTotalTime().equals(activityTime)
        ));
    }

    @Test
    void shouldUpdateTotalTimeWhenAddingNewItem() {
        LocalTime existingTotalTime = LocalTime.of(2, 0, 0);
        LocalTime newActivityTime = LocalTime.of(1, 30, 0);
        LocalTime expectedTotalTime = LocalTime.of(3, 30, 0);

        ItensChecklistRequestDTO dto = ItensChecklistRequestDTO.builder()
                .checklistId(1L)
                .postId(1L)
                .departmentId(1L)
                .description("Test Item")
                .position(1L)
                .activityTime(newActivityTime)
                .build();

        Checklist checklist = Checklist.builder()
                .id(1L)
                .templateName("Test Checklist")
                .totalTime(existingTotalTime)
                .build();

        Post post = Post.builder().id(1L).name("Test Post").build();
        Department department = Department.builder().id(1L).name("Test Department").build();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(checklistItensRepository.save(any(ChecklistItens.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(checklistRepository.save(any(Checklist.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ItensChecklistResponseDTO response = crudChecklistItensService.createItensChecklist(dto);

        assertThat(response).isNotNull();
        verify(checklistRepository).save(argThat(savedChecklist ->
                savedChecklist.getTotalTime().equals(expectedTotalTime)
        ));
    }

    @Test
    void shouldThrowExceptionWhenChecklistNotFound() {
        ItensChecklistRequestDTO dto = ItensChecklistRequestDTO.builder()
                .checklistId(1L)
                .build();

        when(checklistRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                crudChecklistItensService.createItensChecklist(dto));

        verify(checklistItensRepository, never()).save(any());
        verify(checklistRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenPostNotFound() {
        ItensChecklistRequestDTO dto = ItensChecklistRequestDTO.builder()
                .checklistId(1L)
                .postId(1L)
                .build();

        Checklist checklist = Checklist.builder().id(1L).build();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(postRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                crudChecklistItensService.createItensChecklist(dto));

        verify(checklistItensRepository, never()).save(any());
        verify(checklistRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenDepartmentNotFound() {
        ItensChecklistRequestDTO dto = ItensChecklistRequestDTO.builder()
                .checklistId(1L)
                .postId(1L)
                .departmentId(1L)
                .build();

        Checklist checklist = Checklist.builder().id(1L).build();
        Post post = Post.builder().id(1L).build();

        when(checklistRepository.findById(1L)).thenReturn(Optional.of(checklist));
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                crudChecklistItensService.createItensChecklist(dto));

        verify(checklistItensRepository, never()).save(any());
        verify(checklistRepository, never()).save(any());
    }

    // --- Testes: CommentsItens ---

    @Test
    void shouldAddCommentToChecklistItemSuccessfully() {
        ChecklistItens item = ChecklistItens.builder().id(1L).build();
        Employee employee = Employee.builder()
                .registrationNumber("12345")
                .fullName("João Silva")
                .build();

        when(itensChecklistRepository.findById(1L)).thenReturn(Optional.of(item));
        when(employeeRepository.findById(any())).thenReturn(Optional.of(employee));

        ChecklistCommentsItens savedComment = ChecklistCommentsItens.builder()
                .id(10L)
                .checklistItens(item)
                .comment("Novo comentário")
                .createdByName("João Silva")
                .build();
        when(commentsItensRepository.save(any(ChecklistCommentsItens.class))).thenReturn(savedComment);

        CommentsItensResponseDTO response = checklistService.addCommentToChecklistItem(1L, "Novo comentário");

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getComment()).isEqualTo("Novo comentário");
        assertThat(response.getCreatedByName()).isEqualTo("João Silva");
        verify(commentsItensRepository).save(any(ChecklistCommentsItens.class));
    }

    @Test
    void shouldThrowExceptionWhenChecklistItemNotFoundOnAddComment() {
        when(itensChecklistRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> checklistService.addCommentToChecklistItem(99L, "Comentário"));
    }

    @Test
    void shouldGetCommentsByChecklistItemSuccessfully() {
        ChecklistItens item = ChecklistItens.builder().id(1L).build();
        ChecklistCommentsItens comment = ChecklistCommentsItens.builder()
                .id(10L)
                .checklistItens(item)
                .comment("Comentário existente")
                .createdByName("Maria Souza")
                .build();

        when(itensChecklistRepository.existsById(1L)).thenReturn(true);
        when(commentsItensRepository.findByChecklistItensIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of(comment));

        List<CommentsItensResponseDTO> result = checklistService.getCommentsByChecklistItem(1L);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getComment()).isEqualTo("Comentário existente");
        assertThat(result.getFirst().getCreatedByName()).isEqualTo("Maria Souza");
    }

    @Test
    void shouldThrowExceptionWhenChecklistItemNotFoundOnGetComments() {
        when(itensChecklistRepository.existsById(99L)).thenReturn(false);

        assertThrows(EntityNotFoundException.class,
                () -> checklistService.getCommentsByChecklistItem(99L));
    }

    @Test
    void shouldDeleteCommentSuccessfully() {
        ChecklistCommentsItens comment = ChecklistCommentsItens.builder().id(10L).build();
        when(commentsItensRepository.findById(10L)).thenReturn(Optional.of(comment));

        checklistService.deleteComment(10L);

        verify(commentsItensRepository).delete(comment);
    }

    @Test
    void shouldThrowExceptionWhenCommentNotFoundOnDelete() {
        when(commentsItensRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> checklistService.deleteComment(99L));
    }
}
