package com.foxconn.smtchangeover.bom;

import com.foxconn.smtchangeover.dto.bom.BomCreationRequestDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import com.foxconn.smtchangeover.event.emit.bom.BomCreatedEvent;
import com.foxconn.smtchangeover.exceptions.BomNotFoundException;
import com.foxconn.smtchangeover.exceptions.InvalidFileExtensionException;
import com.foxconn.smtchangeover.model.Bom;
import com.foxconn.smtchangeover.model.File;
import com.foxconn.smtchangeover.repository.BomRepository;
import com.foxconn.smtchangeover.service.BomService;
import com.foxconn.smtchangeover.service.FileService;
import com.foxconn.smtchangeover.service.WorkOrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class BomServiceTest {

    @Mock
    private BomRepository bomRepository;

    @Mock
    private WorkOrderService workOrderService;

    @Mock
    private FileService fileService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private BomService bomService;

    private BomCreationRequestDTO requestDTO;
    private MultipartFile mockFile;
    private Bom bom;
    private File fileEntity;

    @BeforeEach
    void setUp() {
        mockFile = new MockMultipartFile(
                "file",
                "test_bom.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "conteudo de teste".getBytes()
        );

        requestDTO = BomCreationRequestDTO.builder()
                .externalIdBom(100L)
                .partNumber("PN-ABC")
                .boardRevision("REV-A")
                .bomRevision("BOM-001")
                .createUser("test.user")
                .uploadedAt(LocalDateTime.now())
                .file(Optional.of(mockFile))
                .build();

        fileEntity = File.builder()
                .id(1L)
                .name("test_bom.xlsx")
                .build();

        bom = Bom.builder()
                .id(1L)
                .externalIdBom(100L)
                .partNumber("PN-ABC")
                .bomRevision("BOM-001")
                .fileName("test_bom.xlsx")
                .fileExtension(".xlsx")
                .createUser("test.user")
                .version("Versão 01")
                .file(fileEntity)
                .build();
    }

    @Test
    @DisplayName("Deve criar uma BOM com sucesso quando todos os dados são válidos")
    void createBom_deveRetornarBomResponseDTO_quandoSucesso() {
        // ARRANGE
        when(bomRepository.findByPartNumberOrderByUploadedAtDesc(anyString())).thenReturn(Collections.emptyList());
        when(workOrderService.existWorkOrderInProgressByPartNumber(anyString())).thenReturn(false);
        when(fileService.storeFile(any(MultipartFile.class), any(), anyString()))
                .thenReturn(fileEntity);
        when(bomRepository.save(any(Bom.class))).thenReturn(bom);

        // ACT
        BomResponseDTO result = bomService.receiveFromExternalSystem(requestDTO);

        // ASSERT
        assertThat(result).isNotNull();
        assertThat(result.getPartNumber()).isEqualTo("PN-ABC");
        verify(bomRepository).save(any(Bom.class));
        verify(eventPublisher, times(1)).publishEvent(any(BomCreatedEvent.class));
    }

    @Test
    @DisplayName("Deve lançar InvalidFileExtensionException quando a extensão do arquivo for inválida")
    void createBom_deveLancarExcecao_quandoExtensaoInvalida() {
        // ARRANGE
        MultipartFile invalidFile = new MockMultipartFile(
                "file",
                "test_bom.txt",
                "text/plain",
                "conteudo".getBytes()
        );

        BomCreationRequestDTO invalidRequest = BomCreationRequestDTO.builder()
                .externalIdBom(100L)
                .partNumber("PN-ABC")
                .boardRevision("REV-A")
                .bomRevision("BOM-001")
                .createUser("test.user")
                .uploadedAt(LocalDateTime.now())
                .file(Optional.of(invalidFile))
                .build();

        when(bomRepository.findByPartNumberOrderByUploadedAtDesc(anyString())).thenReturn(Collections.emptyList());
        when(workOrderService.existWorkOrderInProgressByPartNumber(anyString())).thenReturn(false);

        // ACT & ASSERT
        assertThrows(InvalidFileExtensionException.class, () ->
                bomService.receiveFromExternalSystem(invalidRequest));

        verify(bomRepository, never()).save(any(Bom.class));
    }

    @Test
    @DisplayName("Deve retornar uma lista de BOMs ao procurar por Part Number")
    void getBomsByPartNumber_deveRetornarLista() {
        // ARRANGE
        when(bomRepository.findByPartNumber("PN-ABC")).thenReturn(Arrays.asList(bom));

        // ACT
        List<BomResponseDTO> result = bomService.getBomsByPartNumber("PN-ABC");

        // ASSERT
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPartNumber()).isEqualTo("PN-ABC");
    }

    @Test
    @DisplayName("Deve lançar UnsupportedOperationException ao tentar fazer download")
    void downloadBomFile_deveLancarExcecao_quandoDownloadNaoDisponivel() {
        // ARRANGE
        when(bomRepository.findById(1L)).thenReturn(Optional.of(bom));

        // ACT & ASSERT
        assertThrows(UnsupportedOperationException.class, () ->
                bomService.downloadBomFile(1L));
    }

    @Test
    @DisplayName("Deve retornar o nome do arquivo corretamente")
    void getBomFileName_deveRetornarNomeCorreto() {
        // ARRANGE
        when(bomRepository.findById(bom.getId())).thenReturn(Optional.of(bom));

        // ACT
        String fileName = bomService.getBomFileName(bom.getId());

        // ASSERT
        assertThat(fileName).isEqualTo(bom.getFileName());
    }

    @Test
    @DisplayName("Deve lançar EntityNotFoundException quando BOM não é encontrada para download")
    void downloadBomFile_deveLancarExcecao_quandoBomNaoEncontrada() {
        // ARRANGE
        when(bomRepository.findById(999L)).thenReturn(Optional.empty());

        // ACT & ASSERT
        assertThrows(com.foxconn.smtchangeover.exceptions.EntityNotFoundException.class, () ->
                bomService.downloadBomFile(999L));
    }

    @Test
    @DisplayName("Deve lançar BomNotFoundException quando arquivo não existe na BOM")
    void downloadBomFile_deveLancarExcecao_quandoArquivoNaoExiste() {
        // ARRANGE
        Bom bomSemArquivo = Bom.builder()
                .id(1L)
                .partNumber("PN-ABC")
                .file(null)
                .build();

        when(bomRepository.findById(1L)).thenReturn(Optional.of(bomSemArquivo));

        // ACT & ASSERT
        assertThrows(BomNotFoundException.class, () ->
                bomService.downloadBomFile(1L));
    }
}
