package com.foxconn.smtchangeover.history;

import com.foxconn.smtchangeover.ChangeDetail;
import com.foxconn.smtchangeover.audit.CustomRevisionEntity;
import com.foxconn.smtchangeover.dto.HistoryDTO;
import com.foxconn.smtchangeover.history.messageFormatter.DefaultHistoryMessageFormatter;
import com.foxconn.smtchangeover.history.messageFormatter.HistoryMessageFormatter;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Utilitários compartilhados para processamento de histórico Envers.
 *
 * <p><b>API pública</b> (usada pelos *HistoryService):
 * <ul>
 *   <li>{@link #processRevision} — converte um Object[] do Envers em HistoryDTOs</li>
 *   <li>{@link #createHistoryDTO} — constrói um HistoryDTO a partir dos dados brutos</li>
 *   <li>{@link #getPropertyObject} — lê um campo de um objeto via BeanWrapper</li>
 *   <li>{@link #createShallowRepresentation} — snapshot raso de um objeto (para before/after)</li>
 *   <li>{@link #createPageFromList} — pagina em memória uma lista já carregada</li>
 *   <li>{@link #createComparatorFromSort} — cria Comparator a partir de Sort do Pageable</li>
 * </ul>
 *
 * <p>Cada service de histórico cria sua própria query Envers específica;
 * não há métodos de query genéricos aqui.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HistoryUtils {

    private final List<HistoryMessageFormatter> formatters;
    private final DefaultHistoryMessageFormatter defaultFormatter;
    private final EntityManager entityManager;

    // ─────────────────────────────────────────────
    // PUBLIC API
    // ─────────────────────────────────────────────

    /**
     * Processa um Object[] retornado por {@code forRevisionsOfEntityWithChanges} e
     * gera uma lista de {@link HistoryDTO} (um por campo alterado em MOD, um por ADD/DEL).
     *
     * @param entityClass  classe da entidade auditada
     * @param revisionArray  linha retornada pelo Envers: [entity, revisionEntity, revisionType, changedProperties]
     * @param propertyName   nome da propriedade usada como chave de identificação (para ADD)
     * @param propertyValue  valor da propriedade de identificação (para ADD)
     */
    @SuppressWarnings("unchecked")
    public <T> List<HistoryDTO> processRevision(
            Class<T> entityClass,
            Object[] revisionArray,
            String propertyName,
            Object propertyValue
    ) {
        Object currentState = revisionArray[0];
        CustomRevisionEntity revisionInfo = (CustomRevisionEntity) revisionArray[1];
        RevisionType revisionType = (RevisionType) revisionArray[2];
        Set<String> changedProperties = (Set<String>) revisionArray[3];

        List<HistoryDTO> historyDTOS = new ArrayList<>();
        HistoryDTO.sourceOfChange sourceOfChange =
                HistoryDTO.sourceOfChange.fromEntityName(entityClass.getSimpleName());

        if (revisionType == RevisionType.MOD) {
            for (String changedPropertyName : changedProperties) {
                Map<String, Object> changedFields = processModifications(
                        currentState, entityClass, revisionInfo.getId(), changedPropertyName
                );
                historyDTOS.add(createHistoryDTO(sourceOfChange, changedFields, revisionInfo, revisionType));
            }
        } else if (revisionType == RevisionType.ADD) {
            Map<String, Object> changedFields = processCreation(
                    currentState, entityClass, revisionInfo.getId(), propertyName, propertyValue
            );
            historyDTOS.add(createHistoryDTO(sourceOfChange, changedFields, revisionInfo, revisionType));
        } else if (revisionType == RevisionType.DEL) {
            Map<String, Object> changedFields = processDeletions(
                    currentState, entityClass, propertyName, revisionInfo.getId()
            );
            historyDTOS.add(createHistoryDTO(sourceOfChange, changedFields, revisionInfo, revisionType));
        }

        return historyDTOS;
    }

    /** Constrói um {@link HistoryDTO} a partir dos campos processados. */
    public HistoryDTO createHistoryDTO(
            HistoryDTO.sourceOfChange entityClass,
            Map<String, Object> data,
            CustomRevisionEntity revisionInfo,
            RevisionType revisionType
    ) {
        ChangeDetail changeDetail = (ChangeDetail) data.get("details");
        String message = (String) data.get("message");

        return HistoryDTO.builder()
                .sourceOfChange(entityClass)
                .revisionNumber(revisionInfo.getId())
                .revisionType(revisionType)
                .revisionDate(revisionInfo.getTimestamp())
                .register(revisionInfo.getRegister())
                .username(revisionInfo.getUsername())
                .changedFields(changeDetail)
                .message(message)
                .build();
    }

    /**
     * Lê o valor de uma propriedade de um objeto via BeanWrapper.
     * Retorna {@code null} se o objeto for null ou a propriedade não existir.
     */
    public Object getPropertyObject(Object obj, String propertyName) {
        if (obj == null) return null;
        try {
            return new BeanWrapperImpl(obj).getPropertyValue(propertyName);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Gera um snapshot raso (mapa campo→valor) de um objeto JPA.
     * Entidades aninhadas são representadas como {@code campo_id → id}.
     * Coleções são ignoradas.
     */
    public Map<String, Object> createShallowRepresentation(Object obj) {
        if (obj == null) return null;

        Map<String, Object> shallowMap = new LinkedHashMap<>();
        BeanWrapper beanWrapper = new BeanWrapperImpl(obj);

        for (java.beans.PropertyDescriptor pd : beanWrapper.getPropertyDescriptors()) {
            String propertyName = pd.getName();
            if ("class".equals(propertyName) || Collection.class.isAssignableFrom(pd.getPropertyType())) {
                continue;
            }
            try {
                Object propertyValue = beanWrapper.getPropertyValue(propertyName);
                if (propertyValue != null) {
                    propertyValue = Hibernate.unproxy(propertyValue);
                }
                if (propertyValue != null && propertyValue.getClass().isAnnotationPresent(jakarta.persistence.Entity.class)) {
                    BeanWrapper nestedWrapper = new BeanWrapperImpl(propertyValue);
                    if (nestedWrapper.isReadableProperty("id")) {
                        shallowMap.put(propertyName + "_id", nestedWrapper.getPropertyValue("id"));
                    }
                } else if (isSimpleType(pd.getPropertyType())) {
                    shallowMap.put(propertyName, propertyValue);
                }
            } catch (Exception e) {
                log.warn("Não foi possível ler a propriedade '{}' do objeto {}", propertyName, obj.getClass().getSimpleName());
            }
        }
        return shallowMap;
    }

    /**
     * Pagina em memória uma lista já carregada.
     * Usado pelos services que precisam de ordenação customizada antes de paginar.
     */
    public <T> Page<T> createPageFromList(List<T> allItems, Pageable pageable) {
        int total = allItems.size();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), total);

        if (start > total) {
            return new PageImpl<>(Collections.emptyList(), pageable, total);
        }
        return new PageImpl<>(allItems.subList(start, end), pageable, total);
    }

    /**
     * Cria um {@link Comparator} a partir do {@link Sort} do Pageable.
     * Se o Sort estiver vazio, usa {@code defaultSortProperty} + {@code defaultDirection}.
     */
    public <D> Comparator<D> createComparatorFromSort(
            Sort sort,
            String defaultSortProperty,
            Sort.Direction defaultDirection
    ) {
        Comparator<D> defaultComparator =
                createSafePropertyComparator(new Sort.Order(defaultDirection, defaultSortProperty));

        if (sort == null || sort.isUnsorted()) {
            return defaultComparator;
        }

        return sort.stream()
                .map(this::<D>createSafePropertyComparator)
                .reduce(Comparator::thenComparing)
                .orElse(defaultComparator);
    }

    // ─────────────────────────────────────────────
    // PRIVATE HELPERS
    // ─────────────────────────────────────────────

    private <T> Map<String, Object> processDeletions(
            Object currentState,
            Class<T> entityClass,
            String changedPropertyName,
            long revisionNumber
    ) {
        Long entityId = getEntityIdFromObject(currentState);
        Object previousState = findPreviousStateByEntityId(entityClass, entityId, revisionNumber);
        Object beforeValue = createShallowRepresentation(previousState);
        String message = changeMessage(entityClass, null, previousState, null);
        return buildMap(changedPropertyName, message, beforeValue, null);
    }

    private <T> Map<String, Object> processModifications(
            Object currentState,
            Class<T> entityClass,
            long revisionNumber,
            String changedPropertyName
    ) {
        Long entityId = getEntityIdFromObject(currentState);
        Object previousState = findPreviousStateByEntityId(entityClass, entityId, revisionNumber);
        Object beforeValue = createShallowRepresentation(previousState);
        Object nowValue = createShallowRepresentation(currentState);
        String message = changeMessage(entityClass, changedPropertyName, previousState, currentState);
        return buildMap(changedPropertyName, message, beforeValue, nowValue);
    }

    private <T> Map<String, Object> processCreation(
            Object currentState,
            Class<T> entityClass,
            Long currentRevisionId,
            String propertyName,
            Object propertyValue
    ) {
        Object previousState = null;
        Object beforeValue = null;
        Object nowValue;

        try {
            List<Long> allRevisionNumbers = getRevisionNumbersByProperty(entityClass, propertyName, propertyValue);
            int currentIndex = allRevisionNumbers.indexOf(currentRevisionId);
            if (currentIndex > 0) {
                Long previousRevisionNumber = allRevisionNumbers.get(currentIndex - 1);
                previousState = findStateByPropertyAndRevision(entityClass, previousRevisionNumber, propertyName, propertyValue)
                        .orElse(null);
                beforeValue = createShallowRepresentation(previousState);
            }
        } catch (Exception e) {
            // nenhum estado anterior disponível — beforeValue permanece null
        } finally {
            nowValue = createShallowRepresentation(currentState);
        }

        String message = changeMessage(entityClass, null, previousState, currentState);
        return buildMap(propertyName, message, beforeValue, nowValue);
    }

    @SuppressWarnings("unchecked")
    private <T> List<Long> getRevisionNumbersByProperty(
            Class<T> entityClass,
            String propertyName,
            Object propertyValue
    ) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        return (List<Long>) auditReader
                .createQuery()
                .forRevisionsOfEntity(entityClass, true, false)
                .addProjection(AuditEntity.revisionNumber())
                .add(AuditEntity.property(propertyName).eq(propertyValue))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();
    }

    @SuppressWarnings("unchecked")
    private <T> Optional<T> findStateByPropertyAndRevision(
            Class<T> entityClass,
            Number revisionNumber,
            String propertyName,
            Object propertyValue
    ) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Object[]> results = (List<Object[]>) auditReader
                .createQuery()
                .forRevisionsOfEntity(entityClass, false, false)
                .add(AuditEntity.revisionNumber().eq(revisionNumber))
                .add(AuditEntity.property(propertyName).eq(propertyValue))
                .setMaxResults(1)
                .getResultList();

        if (results.isEmpty()) return Optional.empty();
        return Optional.of((T) results.getFirst()[0]);
    }

    private <T> T findPreviousStateByEntityId(
            Class<T> entityClass,
            Long entityId,
            Number currentRevisionNumber
    ) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> allRevisions = auditReader.getRevisions(entityClass, entityId);
        int currentIndex = allRevisions.indexOf(currentRevisionNumber);
        if (currentIndex > 0) {
            Number previousRevisionNumber = allRevisions.get(currentIndex - 1);
            return auditReader.find(entityClass, entityId, previousRevisionNumber);
        }
        return null;
    }

    private <T> String changeMessage(
            Class<T> entityClass,
            String changedPropertyName,
            Object previousState,
            Object currentState
    ) {
        return formatters.stream()
                .filter(f -> !(f instanceof DefaultHistoryMessageFormatter))
                .filter(f -> f.supports(entityClass))
                .findFirst()
                .orElse(defaultFormatter)
                .format(changedPropertyName, previousState, currentState);
    }

    private Map<String, Object> buildMap(String field, String message, Object beforeValue, Object nowValue) {
        Map<String, Object> map = new HashMap<>();
        map.put("field", field);
        map.put("message", message);
        map.put("details", new ChangeDetail(beforeValue, nowValue));
        return map;
    }

    private Long getEntityIdFromObject(Object entity) {
        if (entity == null) return 0L;
        try {
            Object id = new BeanWrapperImpl(entity).getPropertyValue("id");
            if (id instanceof Number n) return n.longValue();
        } catch (Exception e) {
            log.warn("Não foi possível extrair o ID da entidade: {}", entity.getClass().getSimpleName());
        }
        return 0L;
    }

    private boolean isSimpleType(Class<?> clazz) {
        return clazz.isPrimitive()
                || Number.class.isAssignableFrom(clazz)
                || CharSequence.class.isAssignableFrom(clazz)
                || Date.class.isAssignableFrom(clazz)
                || java.time.temporal.Temporal.class.isAssignableFrom(clazz)
                || Boolean.class.isAssignableFrom(clazz)
                || clazz.isEnum();
    }

    private <T> Comparator<T> createSafePropertyComparator(Sort.Order order) {
        String property = order.getProperty();
        boolean descending = order.isDescending();
        Comparator<T> comparator = Comparator.comparing(
                dto -> {
                    Object value = getPropertyObject(dto, property);
                    return (value instanceof Comparable) ? (Comparable<Object>) value : null;
                },
                Comparator.nullsLast(Comparator.naturalOrder())
        );
        return descending ? comparator.reversed() : comparator;
    }
}
