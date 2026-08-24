package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.annotations.AuditManualUser;
import com.foxconn.smtchangeover.dto.bom.BomCreationRequestDTO;
import com.foxconn.smtchangeover.dto.bom.BomResponseDTO;
import com.foxconn.smtchangeover.enums.BomDocumentExtension;
import com.foxconn.smtchangeover.enums.DocumentType;
import com.foxconn.smtchangeover.event.emit.bom.BomCreatedEvent;
import com.foxconn.smtchangeover.exceptions.BomNotFoundException;
import com.foxconn.smtchangeover.exceptions.EntityNotFoundException;
import com.foxconn.smtchangeover.exceptions.InvalidFileExtensionException;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.BomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BomService {

    private final BomRepository bomRepository;
    private final WorkOrderService workOrderService;
    private final FileService fileService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    @AuditManualUser
    public BomResponseDTO receiveFromExternalSystem(BomCreationRequestDTO requestDTO) {
        log.info("Processando BOM externa - External ID: {}, Part Number: {}",
                requestDTO.getExternalIdBom(), requestDTO.getPartNumber());

        String partNumber = requestDTO.getPartNumber();
        String bomRevision = requestDTO.getBomRevision();
        String version = getVersion(partNumber, bomRevision);

        List<WorkOrder> workOrders;
        boolean existsWorkOrders = workOrderService.existWorkOrderInProgressByPartNumber(partNumber);

        List<Bom> existingBomsByPartNumber = bomRepository.findByPartNumberOrderByUploadedAtDesc(partNumber);

        boolean isUpdate = !existingBomsByPartNumber.isEmpty();

        Bom bom = requestDTO.toEntity();

        if (requestDTO.hasFile()) {
            Optional<MultipartFile> file = requestDTO.getFile();
            String fileName = file.get().getOriginalFilename();
            String fileExtension = getFileExtension(fileName);
            validateFileExtension(fileExtension);

            File savedFile = fileService.storeFile(file.get(), DocumentType.BOM, requestDTO.getCreateUser());
            bom.setFile(savedFile);
            bom.setFileExtension(fileExtension);
            bom.setFileName(fileName);
        }

        bom.setVersion(version);
        bom.setCreateUser(requestDTO.getCreateUser());
        bom.setLastModifiedBy(requestDTO.getCreateUser());
        bom.setUploadedAt(requestDTO.getUploadedAt());
        bom = bomRepository.save(bom);

        if (existsWorkOrders) {
            workOrders = workOrderService.getWorkOrderInProgressByPartNumber(partNumber);
            workOrders.forEach(this::setBomToWorkOrder);
        }

        eventPublisher.publishEvent(new BomCreatedEvent(bom, isUpdate));

        return BomResponseDTO.fromEntity(bom);
    }

    // --- Métodos de Busca ---

    /**
     * Busca uma BOM por seu External ID.
     */
    public BomResponseDTO getBomByExternalId(Long externalId) {
        log.debug("Buscando BOM por External ID: {}", externalId);
        Bom bom = bomRepository.findByExternalIdBom(externalId)
                .orElseThrow(() -> new ResourceNotFoundException("BOM with external ID " + externalId + " not found"));
        return BomResponseDTO.fromEntity(bom);
    }

    /**
     * Busca todas as BOMs por Part Number.
     */
    public List<BomResponseDTO> getBomsByPartNumber(String partNumber) {
        log.debug("Buscando BOMs por Part Number: {}", partNumber);
        List<Bom> boms = bomRepository.findByPartNumber(partNumber);
        return boms.stream()
                .map(BomResponseDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * NOVO MÉTODO: Busca o Part Number da BOM dado seu ID. Usado pelo Controller.
     */
    public String getPartNumberByBomId(Long bomId) {
        log.debug("Buscando Part Number para a BOM com ID: {}", bomId);

        // Busca a BOM pelo ID e extrai o Part Number. Se não encontrar, lança exceção 404.
        return bomRepository.findById(bomId)
                .map(Bom::getPartNumber)
                .orElseThrow(() -> new ResourceNotFoundException("BOM com ID " + bomId + " não encontrada."));
    }

    // MÉTODO: Listagem Principal (Apenas a última BOM por Part Number)
    public Page<BomResponseDTO> getCurrentBoms(
            MultiValueMap<String, String> filters,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable) {

        Specification<Bom> spec = BomFilterSpecification.currentBomFilters(filters, startDate, endDate);
        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by("uploadedAt").descending());
        }
        Page<Bom> bomPage = bomRepository.findAll(spec, pageable);
        return bomPage.map(BomResponseDTO::fromEntity);
    }

    // --- Métodos Privados e Auxiliares ---
    private String prefixNameMinIO(String partNumber, String bomRevision) {
        return String.format("%s - %s",
                partNumber, bomRevision);
    }

    private String getVersion(String partNumber, String bomRevision) {
        List<Bom> existingBoms = bomRepository.findByPartNumberOrderByUploadedAtDesc(partNumber);

        if (existingBoms.isEmpty()) {
            return "Versão 01";
        }
        int maxVersion = existingBoms.stream()
                .filter(bom -> bom.getVersion() != null && bom.getVersion().matches("Versão \\d+"))
                .mapToInt(bom -> {
                    String versionNum = bom.getVersion().substring(7);
                    return Integer.parseInt(versionNum);
                })
                .max()
                .orElse(0);
        return String.format("Versão %02d", maxVersion + 1);
    }

    private String getFileExtension(String filename) {
        return filename.substring(filename.lastIndexOf(".")).toLowerCase();
    }

    private void validateFileExtension(String extension) {
        if (!BomDocumentExtension.isValidExtension(extension)) {
            throw new InvalidFileExtensionException(
                    String.format("Invalid file extension: %s. Only XLS and XLSX files are allowed.", extension)
            );
        }
    }

    public byte[] downloadBomFile(Long bomId) {
        Bom bom = bomRepository.findById(bomId)
                .orElseThrow(() -> new EntityNotFoundException("BOM with ID " + bomId + " not found."));

        if (bom.getFile() == null) {
            throw new BomNotFoundException("File of BOM with ID " + bomId + " not found.");
        }

        throw new UnsupportedOperationException("File download is not available.");
    }

    public List<String> getDistinctPartNumbers() {
        return bomRepository.findDistinctPartNumbers();
    }

    @Transactional
    public void setBomToWorkOrder(WorkOrder workOrder) {
        String partNumber = workOrder.getPartNumber();

        Optional<Bom> bomOptional = findCurrentBomByPartNumber(partNumber);

        if (bomOptional.isEmpty()) {
            log.info("It is not found a B.O.M. registered for the Part Number {}.", partNumber);
            return;
        }

        Bom bom = bomOptional.get();

        workOrder.setBom(bom);
        log.info("Work order {} is assigned to B.O.M. {}", workOrder.getId(), bom.getId());
    }

    public void setBomToFeederList(FeederList feederList) {
        String partNumber = feederList.getPartNumber();

        Bom bom = findCurrentBomByPartNumber(partNumber)
                .orElseThrow(() -> new BomNotFoundException(
                                String.format(
                                        "It is not possible to create a Feeder List without a B.O.M. registered for the Part Number %s.",
                                        partNumber
                                )
                        )
                );

        feederList.setBom(bom);
        log.info("B.O.M. {} is assigned to Feeder List {}", bom.getId(), feederList.getId());
    }

    public Optional<Bom> findCurrentBomByPartNumber(String partNumber) {
        List<Bom> boms = bomRepository.findByPartNumberOrderByUploadedAtDesc(partNumber);
        return boms.isEmpty() ? Optional.empty() : Optional.of(boms.get(0));
    }

    public String getBomFileName(Long bomId) {
        Bom bom = bomRepository.findById(bomId)
                .orElseThrow(() -> new BomNotFoundException("BOM com ID " + bomId + " não encontrada."));
        return bom.getFileName();
    }

    @Transactional
    public BomResponseDTO createBomNoFile(@NotNull BomCreationRequestDTO requestDTO) {

        Bom bom = requestDTO.toEntity();

        String partNumber = requestDTO.getPartNumber();
        String bomRevision = requestDTO.getBomRevision();
        String version = getVersion(partNumber, bomRevision);

        List<Bom> existingBomsByPartNumber = bomRepository.findByPartNumberOrderByUploadedAtDesc(partNumber);
        List<WorkOrder> workOrders;

        boolean existsWorkOrders = workOrderService.existWorkOrderInProgressByPartNumber(partNumber);
        boolean isUpdate = !existingBomsByPartNumber.isEmpty();

        bom.setVersion(version);
        bom.setCreateUser(requestDTO.getCreateUser());
        bom.setLastModifiedBy(requestDTO.getCreateUser());
        bom = bomRepository.save(bom);

        if (isUpdate) {
            log.info("BOM atualizada detectada para Part Number: {} - Nova versão: {}", partNumber, version);
        } else {
            log.info("Nova BOM criada para Part Number: {} - Versão: {}", partNumber, version);
        }

        if (existsWorkOrders) {
            workOrders = workOrderService.getWorkOrderInProgressByPartNumber(partNumber);
            workOrders.forEach(this::setBomToWorkOrder);
        }

        eventPublisher.publishEvent(new BomCreatedEvent(bom, isUpdate));

        return BomResponseDTO.fromEntity(bom);
    }
}