package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IBomController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.bom.BomCreationRequestDTO;
import com.foxconn.smtchangeover.dto.bom.BomPartNumberDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import com.foxconn.smtchangeover.exceptions.InvalidFileExtensionException;
import com.foxconn.smtchangeover.exceptions.ProcessFileException;
import com.foxconn.smtchangeover.exceptions.ResourceAlreadyExistsException;
import com.foxconn.smtchangeover.history.BomHistoryService;
import com.foxconn.smtchangeover.service.BomService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.PropertyNotFoundException;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/boms")
@RequiredArgsConstructor
@Slf4j
public class BomController implements IBomController {

    private final BomService bomService;
    private final BomHistoryService bomHistoryService;

    // POR FAVOR NÃO USE ESTE ENDPOINT ELE É EXCLUSIVO PARA O INTEGRAÇÃO!!!!!!!
    @PostMapping("/integration")
    public ResponseEntity<BomResponseDTO> receiveBomFromExternalSystemWithFileByIntegration(
            @Valid @ModelAttribute("bom") BomCreationRequestDTO bomExternalFormRequestDTO) {

        try {
            bomExternalFormRequestDTO.validate("groups", "file", "uploadedAt", "externalIdBom", "boardRevision", "bomRevision");
            log.info("Recebendo BOM de sistema externo - External ID: {}, Part Number: {}",
                    bomExternalFormRequestDTO.getExternalIdBom(),
                    bomExternalFormRequestDTO.getPartNumber());


            BomResponseDTO response = bomService.receiveFromExternalSystem(bomExternalFormRequestDTO);
            log.info("BOM externa criada com sucesso - ID: {}, Part Number: {}",
                    response.getId(), response.getPartNumber());

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (InvalidFileExtensionException | PropertyNotFoundException e) {
            throw e;
        } catch (DataIntegrityViolationException | ConstraintViolationException e) {
            throw new PropertyNotFoundException(e.getMessage());
        } catch (ResourceAlreadyExistsException e) {
            log.warn("Tentativa de criar BOM externa duplicada");
            throw e;
        } catch (Exception e) {
            log.error("Erro ao processar BOM externa - Erro: {}", e.getMessage());
            throw new ProcessFileException("Erro ao processar BOM externa: " + e.getMessage());
        }
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PRODUCTS', 'TECHNICIAN_PRODUCTS', 'COORDINATOR_PRODUCTS', 'MANAGER_PRODUCTS')")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BomResponseDTO> receiveBomFromExternalSystemWithFile(
            @Valid @ModelAttribute("bom") BomCreationRequestDTO bomExternalFormRequestDTO) {

        try {
            bomExternalFormRequestDTO.validate("groups", "file", "uploadedAt", "externalIdBom", "boardRevision", "bomRevision");
            log.info("Recebendo BOM de sistema externo - External ID: {}, Part Number: {}",
                    bomExternalFormRequestDTO.getExternalIdBom(),
                    bomExternalFormRequestDTO.getPartNumber());


            BomResponseDTO response = bomService.receiveFromExternalSystem(bomExternalFormRequestDTO);
            log.info("BOM externa criada com sucesso - ID: {}, Part Number: {}",
                    response.getId(), response.getPartNumber());

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (InvalidFileExtensionException | PropertyNotFoundException e) {
            throw e;
        } catch (DataIntegrityViolationException | ConstraintViolationException e) {
            throw new PropertyNotFoundException(e.getMessage());
        } catch (ResourceAlreadyExistsException e) {
            log.warn("Tentativa de criar BOM externa duplicada");
            throw e;
        } catch (Exception e) {
            log.error("Erro ao processar BOM externa - Erro: {}", e.getMessage());
            throw new ProcessFileException("Erro ao processar BOM externa: " + e.getMessage());
        }
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PRODUCTS', 'TECHNICIAN_PRODUCTS', 'COORDINATOR_PRODUCTS', 'MANAGER_PRODUCTS')")
    @GetMapping("/current")
    public ResponseEntity<Page<BomResponseDTO>> listCurrentBoms(
            @RequestParam(required = false) MultiValueMap<String, String> filters,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDateTime endDate,
            @ParameterObject Pageable pageable
    ) {
        log.info("Listando APENAS as BOMs mais atuais (Current View) com filtros.");
        Page<BomResponseDTO> bomPage = bomService.getCurrentBoms(filters, startDate, endDate, pageable);
        return ResponseEntity.ok(bomPage);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PRODUCTS', 'TECHNICIAN_PRODUCTS', 'COORDINATOR_PRODUCTS', 'MANAGER_PRODUCTS')")
    @GetMapping("/version-history/{bomId}")
    public ResponseEntity<Page<HistoryDTO>> getBomVersionHistoryByBomId(
            @PathVariable("bomId") Long bomId,
            Pageable pageable
    ) {
        log.info("Buscando Part Number pelo ID da BOM: {}", bomId);
        String partNumber = bomService.getPartNumberByBomId(bomId);

        log.info("Part Number encontrado: {}. Buscando histórico de versões...", partNumber);
        Page<HistoryDTO> history = bomHistoryService.getBomHistory(partNumber, pageable);

        return ResponseEntity.ok(history);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PRODUCTS', 'TECHNICIAN_PRODUCTS', 'COORDINATOR_PRODUCTS', 'MANAGER_PRODUCTS')")
    @GetMapping("/part-numbers")
    public ResponseEntity<List<BomPartNumberDTO>> getAllDistinctPartNumbers() {
        log.info("Buscando todos os part numbers distintos");
        List<String> partNumbers = bomService.getDistinctPartNumbers();
        return ResponseEntity.ok(partNumbers.stream().map(BomPartNumberDTO::new).collect(Collectors.toList()));
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_PRODUCTS', 'TECHNICIAN_PRODUCTS', 'COORDINATOR_PRODUCTS', 'MANAGER_PRODUCTS')")
    @GetMapping("/{bomId}/download")
    public ResponseEntity<byte[]> downloadBomFile(@PathVariable("bomId") Long bomId) {
        log.info("Recebendo requisição para download da BOM com ID: {}", bomId);
        byte[] fileData = bomService.downloadBomFile(bomId);
        String fileName = bomService.getBomFileName(bomId);

        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(fileData);
    }
}
