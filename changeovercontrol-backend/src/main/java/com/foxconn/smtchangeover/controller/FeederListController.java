package com.foxconn.smtchangeover.controller;

import com.foxconn.smtchangeover.controller.interfaces.IFeederListController;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.dto.PartNumberDTO;
import com.foxconn.smtchangeover.dto.feederList.FeederListRequestDTO;
import com.foxconn.smtchangeover.dto.feederList.FeederListResponseDTO;
import com.foxconn.smtchangeover.enums.FeederListDocumentExtension;
import com.foxconn.smtchangeover.exceptions.UnsupportedMediaTypeException;
import com.foxconn.smtchangeover.exceptions.UploadFileException;
import com.foxconn.smtchangeover.history.FeederListHistoryService;
import com.foxconn.smtchangeover.service.FeederListService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/feeder-list")
@AllArgsConstructor
public class FeederListController implements IFeederListController {

    private final FeederListService feederListService;
    private final FeederListHistoryService feederListHistoryService;


    private void validateMultipartFile(MultipartFile multipartFile) {
        if (multipartFile.isEmpty()) {
            throw new UploadFileException("The file is not present in the request.");
        }

        String fileName = multipartFile.getOriginalFilename();
        if (fileName == null) {
            throw new UploadFileException("Invalid/empty file name.");
        }

        String ext = fileName.substring(fileName.lastIndexOf("."));
        if (!FeederListDocumentExtension.isValidExtension(ext)) {
            throw new UnsupportedMediaTypeException("Unsupported file type.");
        }
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_FEEDER_LIST', 'TECHNICIAN_FEEDER_LIST', 'COORDINATOR_FEEDER_LIST', 'MANAGER_FEEDER_LIST')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FeederListResponseDTO> createFeederList(
            @Valid @ModelAttribute("feeder_list") FeederListRequestDTO feederListRequestDTO
    ) {

        MultipartFile file = feederListRequestDTO.getFile();

        if (file != null) {
            validateMultipartFile(file);
        }

        FeederListResponseDTO feederListResponseDTO = feederListService.createFeederList(file, feederListRequestDTO);
        return new ResponseEntity<>(feederListResponseDTO, HttpStatus.CREATED);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_FEEDER_LIST', 'TECHNICIAN_FEEDER_LIST', 'COORDINATOR_FEEDER_LIST', 'MANAGER_FEEDER_LIST')")
    @GetMapping
    public ResponseEntity<Page<FeederListResponseDTO>> getByFilters(
            @RequestParam MultiValueMap<String, String> filters,
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,

            @PageableDefault(sort = "uploadedAt", direction = Sort.Direction.DESC, page = 0, size = 10)
            Pageable pageable
    ) {
        Page<FeederListResponseDTO> workOrderResponseDTOPage = feederListService.getAllFeederListForCurrentViewTab(filters, startDate, endDate, pageable);
        return new ResponseEntity<>(workOrderResponseDTOPage, HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_FEEDER_LIST', 'TECHNICIAN_FEEDER_LIST', 'COORDINATOR_FEEDER_LIST', 'MANAGER_FEEDER_LIST')")
    @GetMapping("history/{partNumber}")
    public ResponseEntity<Page<HistoryDTO>> getFeederListHistoryById(
            @PathVariable("partNumber") String partNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @PageableDefault(sort = "revisionDate", direction = Sort.Direction.DESC, page = 0, size = 3)
            Pageable pageable
    ) {
        Page<HistoryDTO> feederListHistory = feederListHistoryService.getFeederListHistory(partNumber, startDate, endDate, pageable);
        return new ResponseEntity<>(feederListHistory, HttpStatus.OK);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERATOR_FEEDER_LIST', 'TECHNICIAN_FEEDER_LIST', 'COORDINATOR_FEEDER_LIST', 'MANAGER_FEEDER_LIST')")
    @GetMapping("get-part-numbers")
    public ResponseEntity<List<PartNumberDTO>> getAllPartNumbers() {
        List<PartNumberDTO> partNumbers = feederListService.getAvailablePartNumbers();
        return new ResponseEntity<>(partNumbers, HttpStatus.OK);
    }
}
