package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.Absence.AbsenceSignRequestWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.Absence.AbsenceSignResponseWithRegistrationsDTO;
import com.foxconn.smtchangeover.dto.AbsenceSignDTO;
import com.foxconn.smtchangeover.exceptions.ResourceNotFoundException;
import com.foxconn.smtchangeover.mapper.AbsenceSignMapper;
import com.foxconn.smtchangeover.model.*;
import com.foxconn.smtchangeover.repository.AbsenceSignRepository;
import com.foxconn.smtchangeover.repository.TemporaryResistrationRepository;
import com.foxconn.smtchangeover.repository.UserRepository;
import com.foxconn.smtchangeover.repository.UserResgistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AbsenceSignService {
    private final AbsenceSignRepository absenceSignRepository;
    private final TemporaryResistrationRepository temporaryResistrationRepository;
    private final UserResgistrationRepository userResgistrationRepository;
    private final AbsenceSignMapper absenceSignMapper;
    private final UserRepository userRepository;

    // Get all absence signs with pagination and filters
    public Page<AbsenceSignResponseWithRegistrationsDTO> getAllAbsenceSignByUserRegistration(
            Long userRegistrationId,
            String keyword,
            MultiValueMap<String, String> filters,
            Pageable pageable
    ) {
        if (pageable.getSort().isUnsorted()) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by("startDate").descending());
        }

        Page<AbsenceSign> absenceSigns = absenceSignRepository.findAll(
                AbsenceSignSpecification.withFilters(userRegistrationId, keyword, filters),
                pageable
        );
        return absenceSigns.map(absenceSignMapper::toResponseWithRegistrationsDTO);
    }

    // Get absence sign by ID
    public AbsenceSignResponseWithRegistrationsDTO getAbsenceSignById(Long id) {
        AbsenceSign absenceSign = absenceSignRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Absence Sign not found for ID: " + id));
        return absenceSignMapper.toResponseWithRegistrationsDTO(absenceSign);
    }

    // Validate absence dates and check for collisions
    private void absenceValidations(Boolean isCreate, LocalDate startDate, LocalDate endDate, Long registrationId, Long abcenseId) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start Date and End Date are required");
        }

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start Date must be before End Date");
        }

        if (!startDate.isAfter(LocalDate.now()) || !endDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Start Date and End Date must be after today");
        }

        // Check for time collision with existing absence signs
        boolean hasCollision = isCreate ? absenceSignRepository
                .existsByUserRegistrationIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        registrationId,
                        endDate,
                        startDate
                ) : absenceSignRepository
                .existsByIdNotAndUserRegistrationIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        abcenseId,
                        registrationId,
                        endDate,
                        startDate
                );

        if (hasCollision) {
            throw new IllegalArgumentException("There is already an absence sign registered for this period");
        }
    }

    // Validate maximum number of temporary registrations
    private void validateTemporaryRegistrationsLimit(List<?> temporaryRegistrations) {
        if (temporaryRegistrations != null && temporaryRegistrations.size() > 5) {
            throw new IllegalArgumentException("Maximum number of temporary registrations is 5");
        }
    }

    // Load and validate users existence
    private Map<String, User> loadAndValidateUsers(Set<String> allUserIds) {
        if (allUserIds.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, User> userDict = userRepository.findAllById(allUserIds).stream()
                .collect(Collectors.toMap(User::getUsername, Function.identity()));

        Set<String> missingUserIds = allUserIds.stream()
                .filter(id -> !userDict.containsKey(id))
                .collect(Collectors.toSet());

        if (!missingUserIds.isEmpty()) {
            throw new ResourceNotFoundException("Users not found for IDs: " + missingUserIds);
        }

        return userDict;
    }

    // Process temporary registrations for create operation
    private List<TemporaryRegistration> processTemporaryRegistrationsForCreate(
            List<String> temporaryRegistrations,
            AbsenceSign absenceSign) {

        if (temporaryRegistrations == null) {
            return Collections.emptyList();
        }

        Set<String> allUserIds = new HashSet<>(temporaryRegistrations);
        Map<String, User> userDict = loadAndValidateUsers(allUserIds);

        List<TemporaryRegistration> toSave = new ArrayList<>();
        for (String temporaryRegistration : temporaryRegistrations) {
            TemporaryRegistration entity = TemporaryRegistration.builder()
                    .absenceSign(absenceSign)
                    .user(userDict.get(temporaryRegistration))
                    .build();
            toSave.add(entity);
        }

        return temporaryResistrationRepository.saveAll(toSave);
    }

    // Sync temporary registrations: remove entries not in the new list, add entries that are new
    private void syncTemporaryRegistrations(AbsenceSign absenceSign, List<String> requestedNumbers) {
        if (requestedNumbers == null) {
            return;
        }

        Map<String, TemporaryRegistration> existingByRegNum = absenceSign.getTemporaryRegistrations().stream()
                .filter(tr -> tr.getUser() != null)
                .collect(Collectors.toMap(tr -> tr.getUser().getUsername(), Function.identity()));

        Set<String> requestedSet = new HashSet<>(requestedNumbers);

        List<TemporaryRegistration> toRemove = existingByRegNum.entrySet().stream()
                .filter(e -> !requestedSet.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .toList();

        Set<String> toAddIds = requestedSet.stream()
                .filter(num -> !existingByRegNum.containsKey(num))
                .collect(Collectors.toSet());

        if (!toRemove.isEmpty()) {
            temporaryResistrationRepository.deleteAll(toRemove);
            absenceSign.getTemporaryRegistrations().removeAll(toRemove);
        }

        if (!toAddIds.isEmpty()) {
            Map<String, User> userDict = loadAndValidateUsers(toAddIds);
            List<TemporaryRegistration> toAdd = toAddIds.stream()
                    .map(registrationNumber -> TemporaryRegistration.builder()
                            .absenceSign(absenceSign)
                            .user(userDict.get(registrationNumber))
                            .build())
                    .toList();
            List<TemporaryRegistration> saved = temporaryResistrationRepository.saveAll(toAdd);
            absenceSign.getTemporaryRegistrations().addAll(saved);
        }
    }

    @Transactional
    public AbsenceSignResponseWithRegistrationsDTO createAbsenceSign(
            AbsenceSignRequestWithRegistrationsDTO request
    ) {
        UserRegistration userRegistration = userResgistrationRepository.findById(request.getRegistrationId())
                .orElseThrow(() -> new ResourceNotFoundException("User Registration not found for ID: " + request.getRegistrationId()));

        this.absenceValidations(
                true,
                request.getStartDate(),
                request.getEndDate(),
                request.getRegistrationId(),
                null
        );

        validateTemporaryRegistrationsLimit(request.getTemporaryRegistrationsNumbers());

        AbsenceSign absenceSign = absenceSignMapper.toEntity(request);
        absenceSign.setUserRegistration(userRegistration);
        absenceSign = absenceSignRepository.save(absenceSign);

        List<TemporaryRegistration> temporaryRegistrations = processTemporaryRegistrationsForCreate(
                request.getTemporaryRegistrationsNumbers(),
                absenceSign
        );

        absenceSign.setTemporaryRegistrations(temporaryRegistrations);
        return absenceSignMapper.toResponseWithRegistrationsDTO(absenceSign);
    }

    @Transactional
    public AbsenceSignResponseWithRegistrationsDTO updateAbsenceSign(
            AbsenceSignDTO.UpdateWithRegistrations updateRequest,
            Long id
    ) {
        AbsenceSign absenceSign = absenceSignRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Absence Sign not found for ID: " + id));

        this.absenceValidations(
                false,
                updateRequest.getStartDate(),
                updateRequest.getEndDate(),
                absenceSign.getUserRegistration().getId(),
                absenceSign.getId()
        );

        validateTemporaryRegistrationsLimit(updateRequest.getTemporaryRegistrationsNumbers());

        absenceSignMapper.updateEntityFromDto(updateRequest, absenceSign);

        syncTemporaryRegistrations(absenceSign, updateRequest.getTemporaryRegistrationsNumbers());

        absenceSign = absenceSignRepository.save(absenceSign);
        return absenceSignMapper.toResponseWithRegistrationsDTO(absenceSign);
    }

    public void deleteAbsenceSign(Long id) {
        AbsenceSign absenceSign = absenceSignRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Absence Sign not found for ID: " + id));

        absenceSignRepository.delete(absenceSign);
    }

    /**
     * Retorna o registro de substituto ativo (ausência em vigência na data informada) para o
     * {@code UserRegistration}, se houver. Usado por qualquer fluxo (aprovação, escalada automática)
     * que precise saber se o titular do flow está ausente hoje e quem é seu substituto.
     */
    public Optional<TemporaryRegistration> getActiveSubstituteRegistration(UserRegistration userRegistration, LocalDate date) {
        List<AbsenceSign> absenceSigns = userRegistration.getAbsenceSigns();
        if (absenceSigns == null || absenceSigns.isEmpty()) {
            return Optional.empty();
        }

        Optional<AbsenceSign> activeAbsence = absenceSigns.stream()
                .filter(absenceSign -> isAbsenceSignActiveOnDate(absenceSign, date))
                .filter(absenceSign -> absenceSign.getTemporaryRegistrations() != null
                        && !absenceSign.getTemporaryRegistrations().isEmpty())
                .max(Comparator.comparing(AbsenceSign::getStartDate));

        return activeAbsence.flatMap(absenceSign -> absenceSign.getTemporaryRegistrations().stream()
                .filter(tempReg -> tempReg.getUser() != null)
                .findFirst());
    }

    private boolean isAbsenceSignActiveOnDate(AbsenceSign absenceSign, LocalDate checkDate) {
        LocalDate startDate = absenceSign.getStartDate();
        LocalDate endDate = absenceSign.getEndDate();

        boolean isAfterOrEqualStart = !startDate.isAfter(checkDate);
        boolean isBeforeOrEqualEnd = endDate == null || !endDate.isBefore(checkDate);

        return isAfterOrEqualStart && isBeforeOrEqualEnd;
    }
}