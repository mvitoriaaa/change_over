package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.dashboard.*;
import com.foxconn.smtchangeover.model.Department;
import com.foxconn.smtchangeover.records.*;
import com.foxconn.smtchangeover.repository.ChecklistDashboardQueryRepository;
import com.foxconn.smtchangeover.repository.ChecklistOperationRepository;
import com.foxconn.smtchangeover.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChecklistDashboardService {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");
    private static final DateTimeFormatter NONE_FMT = DateTimeFormatter.ofPattern("dd/MM");

    private final ChecklistDashboardQueryRepository dashboardQueryRepo;
    private final ChecklistOperationRepository operationRepository;
    private final DepartmentRepository departmentRepository;

    public ChecklistDashboardSummaryDTO getSummary(ChecklistDashboardFilterParams params) {
        List<DashboardOperationBasicRow> rows = dashboardQueryRepo.fetchOperationsBasic(params, true, true);
        if (rows.isEmpty()) {
            return ChecklistDashboardSummaryDTO.builder()
                    .totalOperations(0).avgExecutionMinutes(0)
                    .onTimeCount(0).lateCount(0)
                    .onTimePct(0.0).latePct(0.0)
                    .build();
        }

        long sdMinutes = Math.round(params.standardDurationHours() * 60);
        long total = rows.size();
        long sumMinutes = 0;
        long onTime = 0;
        long late = 0;

        for (DashboardOperationBasicRow row : rows) {
            long dur = Duration.between(row.startTime(), row.endTime()).toMinutes();
            sumMinutes += dur;
            if (dur > sdMinutes) {
                late++;
            } else {
                onTime++;
            }
        }

        long avgMinutes  = total > 0 ? sumMinutes / total : 0;
        double onTimePct = total > 0 ? onTime * 100.0 / total : 0.0;
        double latePct   = total > 0 ? late  * 100.0 / total : 0.0;

        return ChecklistDashboardSummaryDTO.builder()
                .totalOperations(total)
                .avgExecutionMinutes(avgMinutes)
                .onTimeCount(onTime)
                .lateCount(late)
                .onTimePct(Math.round(onTimePct * 10.0) / 10.0)
                .latePct(Math.round(latePct * 10.0) / 10.0)
                .build();
    }

    public List<ChecklistDashboardTimeSeriesDTO> getTimeSeries(ChecklistDashboardFilterParams params,
                                                               String groupBy) {
        List<DashboardOperationBasicRow> rows = dashboardQueryRepo.fetchOperationsBasic(params, true, true);
        long sdMinutes = Math.round(params.standardDurationHours() * 60);

        // Build day-level aggregation first: [operationCount, sumMinutes, lateCount]
        Map<String, long[]> dayAgg = new LinkedHashMap<>();
        for (DashboardOperationBasicRow r : rows) {
            String dayKey = String.format("%04d-%02d-%02d", r.year(), r.month(), r.day());
            dayAgg.computeIfAbsent(dayKey, k -> new long[3]);
            long dur = Duration.between(r.startTime(), r.endTime()).toMinutes();
            dayAgg.get(dayKey)[0]++;
            dayAgg.get(dayKey)[1] += dur;
            if (dur > sdMinutes) dayAgg.get(dayKey)[2]++;
        }

        if ("WEEK".equalsIgnoreCase(groupBy))  return aggregateByWeek(dayAgg);
        if ("MONTH".equalsIgnoreCase(groupBy)) return aggregateByMonth(dayAgg);
        if ("NONE".equalsIgnoreCase(groupBy))  return aggregateByNone(rows, sdMinutes);
        return mapToDto(dayAgg);
    }

    private List<ChecklistDashboardTimeSeriesDTO> aggregateByNone(
            List<DashboardOperationBasicRow> rows, long sdMinutes) {
        return rows.stream().map(r -> {
            long dur = Duration.between(r.startTime(), r.endTime()).toMinutes();
            String sapNumber = r.woSapNumber() != null ? r.woSapNumber() : "N/A";
            String label = r.startTime().format(NONE_FMT) + " - W.O " + sapNumber;
            return ChecklistDashboardTimeSeriesDTO.builder()
                    .periodLabel(label)
                    .operationCount(1L)
                    .avgMinutes(dur)
                    .lateCount(dur > sdMinutes ? 1L : 0L)
                    .build();
        }).collect(Collectors.toList());
    }

    private List<ChecklistDashboardTimeSeriesDTO> aggregateByDepartment(
            List<DashboardOperationBasicRow> rows, Map<Long, String> deptMap, long sdMinutes) {
        Map<String, long[]> agg = new LinkedHashMap<>();
        for (DashboardOperationBasicRow r : rows) {
            String dept = deptMap.getOrDefault(r.operationId(), "N/A");
            agg.computeIfAbsent(dept, k -> new long[3]);
            long dur = Duration.between(r.startTime(), r.endTime()).toMinutes();
            agg.get(dept)[0]++;
            agg.get(dept)[1] += dur;
            if (dur > sdMinutes) agg.get(dept)[2]++;
        }
        return mapToDto(agg);
    }

    private List<ChecklistDashboardTimeSeriesDTO> aggregateByWeek(Map<String, long[]> dayAgg) {
        Map<String, long[]> weekAgg = new LinkedHashMap<>();
        for (Map.Entry<String, long[]> e : dayAgg.entrySet()) {
            String[] parts = e.getKey().split("-");
            LocalDate date = LocalDate.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
            int weekOfYear = date.get(WeekFields.ISO.weekOfWeekBasedYear());
            int weekYear   = date.get(WeekFields.ISO.weekBasedYear());
            String key = String.format("%04d-S%02d", weekYear, weekOfYear);
            weekAgg.computeIfAbsent(key, k -> new long[3]);
            weekAgg.get(key)[0] += e.getValue()[0];
            weekAgg.get(key)[1] += e.getValue()[1];
            weekAgg.get(key)[2] += e.getValue()[2];
        }
        return mapToDto(weekAgg);
    }

    private List<ChecklistDashboardTimeSeriesDTO> aggregateByMonth(Map<String, long[]> dayAgg) {
        Map<String, long[]> monthAgg = new LinkedHashMap<>();
        for (Map.Entry<String, long[]> e : dayAgg.entrySet()) {
            String monthKey = e.getKey().substring(0, 7);
            monthAgg.computeIfAbsent(monthKey, k -> new long[3]);
            monthAgg.get(monthKey)[0] += e.getValue()[0];
            monthAgg.get(monthKey)[1] += e.getValue()[1];
            monthAgg.get(monthKey)[2] += e.getValue()[2];
        }
        return mapToDto(monthAgg);
    }

    private List<ChecklistDashboardTimeSeriesDTO> mapToDto(Map<String, long[]> agg) {
        return agg.entrySet().stream().map(e -> {
            long count = e.getValue()[0];
            long sumMins = e.getValue()[1];
            long lateCount = e.getValue()[2];
            return ChecklistDashboardTimeSeriesDTO.builder()
                    .periodLabel(e.getKey())
                    .operationCount(count)
                    .avgMinutes(count > 0 ? sumMins / count : 0L)
                    .lateCount(lateCount)
                    .build();
        }).collect(Collectors.toList());
    }

    public List<ChecklistDashboardRankingEntryDTO> getRanking(ChecklistDashboardFilterParams params,
                                                              String sortBy,
                                                              String rankBy) {
        if ("DEPARTMENT".equalsIgnoreCase(rankBy)) {
            return getRankingByDepartment(params, sortBy);
        }

        boolean byPartNumber = "PART_NUMBER".equalsIgnoreCase(rankBy);
        long sdMinutes = Math.round(params.standardDurationHours() * 60);

        List<DashboardOperationBasicRow> rows = byPartNumber
                ? dashboardQueryRepo.fetchOperationsBasic(params, true, false)
                : dashboardQueryRepo.fetchOperationsBasic(params, false, true);

        String groupType = byPartNumber ? "PART_NUMBER" : "SMT_LINE";
        Map<String, long[]> groupAgg = new LinkedHashMap<>();

        for (DashboardOperationBasicRow r : rows) {
            String key = byPartNumber ? r.partNumber() : r.smtLine();
            if (key == null) continue;
            groupAgg.computeIfAbsent(key, k -> new long[3]);
            long dur = Duration.between(r.startTime(), r.endTime()).toMinutes();
            long delay = Math.max(0L, dur - sdMinutes);
            groupAgg.get(key)[0]++;
            groupAgg.get(key)[1] += delay;
            if (dur <= sdMinutes) groupAgg.get(key)[2]++;
        }

        List<ChecklistDashboardRankingEntryDTO> list = groupAgg.entrySet().stream().map(e -> {
            long count = e.getValue()[0];
            long sumDelay = e.getValue()[1];
            long onTimeCount = e.getValue()[2];
            long avgDelay = count > 0 ? sumDelay / count : 0L;
            double compliance = count > 0 ? onTimeCount * 100.0 / count : 0.0;
            return ChecklistDashboardRankingEntryDTO.builder()
                    .groupKey(e.getKey())
                    .groupType(groupType)
                    .operationCount(count)
                    .avgExecutionMinutes(0)
                    .avgDelayMinutes(avgDelay)
                    .complianceRate(Math.round(compliance * 10.0) / 10.0)
                    .build();
        }).collect(Collectors.toList());

        return sortRanking(list, sortBy);
    }

    private List<ChecklistDashboardRankingEntryDTO> getRankingByDepartment(ChecklistDashboardFilterParams params,
                                                                             String sortBy) {
        long sdMinutes = Math.round(params.standardDurationHours() * 60);
        List<DashboardOperationBasicRow> rows = dashboardQueryRepo.fetchOperationsBasic(params, true, true);
        if (rows.isEmpty()) return List.of();

        List<Long> ids = rows.stream().map(DashboardOperationBasicRow::operationId).collect(Collectors.toList());

        // Primary: department from the first checklist item with a department assigned
        Map<Long, String> deptMap = new LinkedHashMap<>(dashboardQueryRepo.fetchPrimaryDepartmentNames(ids));

        // Fallback: for operations with no item-level department, use the operator's active job assignment
        List<Long> missing = ids.stream().filter(id -> !deptMap.containsKey(id)).collect(Collectors.toList());
        if (!missing.isEmpty()) {
            Map<Long, String> operatorIds = dashboardQueryRepo.fetchFirstOperatorIds(missing);
            if (!operatorIds.isEmpty()) {
                List<String> regNums = new ArrayList<>(new LinkedHashSet<>(operatorIds.values()));
                Map<String, String> deptByReg = dashboardQueryRepo.fetchDeptNamesByRegistration(
                        regNums, LocalDate.now(MANAUS_ZONE));
                for (Map.Entry<Long, String> e : operatorIds.entrySet()) {
                    String dept = deptByReg.get(e.getValue());
                    if (dept != null) deptMap.put(e.getKey(), dept);
                }
            }
        }

        Map<String, long[]> groupAgg = new LinkedHashMap<>();
        for (DashboardOperationBasicRow r : rows) {
            String dept = deptMap.getOrDefault(r.operationId(), "N/A");
            groupAgg.computeIfAbsent(dept, k -> new long[3]);
            long dur = Duration.between(r.startTime(), r.endTime()).toMinutes();
            long delay = Math.max(0L, dur - sdMinutes);
            groupAgg.get(dept)[0]++;
            groupAgg.get(dept)[1] += delay;
            if (dur <= sdMinutes) groupAgg.get(dept)[2]++;
        }

        List<ChecklistDashboardRankingEntryDTO> list = groupAgg.entrySet().stream().map(e -> {
            long count = e.getValue()[0];
            long sumDelay = e.getValue()[1];
            long onTimeCount = e.getValue()[2];
            long avgDelay = count > 0 ? sumDelay / count : 0L;
            double compliance = count > 0 ? onTimeCount * 100.0 / count : 0.0;
            return ChecklistDashboardRankingEntryDTO.builder()
                    .groupKey(e.getKey())
                    .groupType("DEPARTMENT")
                    .operationCount(count)
                    .avgExecutionMinutes(0)
                    .avgDelayMinutes(avgDelay)
                    .complianceRate(Math.round(compliance * 10.0) / 10.0)
                    .build();
        }).collect(Collectors.toList());

        return sortRanking(list, sortBy);
    }

    public List<ChecklistDashboardRankingSectionDTO> getRankingSections(ChecklistDashboardFilterParams params,
                                                                         String sortBy,
                                                                         List<String> rankBy) {
        List<String> effective = (rankBy == null || rankBy.isEmpty()) ? List.of("SMT_LINE") : rankBy;
        List<ChecklistDashboardRankingSectionDTO> sections = new ArrayList<>();
        for (String rb : effective) {
            List<ChecklistDashboardRankingEntryDTO> entries = getRanking(params, sortBy, rb);
            long maxDelay = entries.stream().mapToLong(ChecklistDashboardRankingEntryDTO::getAvgDelayMinutes)
                    .max().orElse(1L);
            sections.add(ChecklistDashboardRankingSectionDTO.builder()
                    .title(rb)
                    .groupType(rb)
                    .entries(entries)
                    .maxRankingDelay(maxDelay > 0 ? maxDelay : 1L)
                    .build());
        }
        return sections;
    }

    private List<ChecklistDashboardRankingEntryDTO> sortRanking(List<ChecklistDashboardRankingEntryDTO> list,
                                                                 String sortBy) {
        Comparator<ChecklistDashboardRankingEntryDTO> comparator = switch (sortBy == null ? "" : sortBy) {
            case "FASTEST"         -> Comparator.comparingLong(ChecklistDashboardRankingEntryDTO::getAvgDelayMinutes);
            case "MOST_OPERATIONS" -> Comparator.comparingLong(ChecklistDashboardRankingEntryDTO::getOperationCount).reversed();
            case "COMPLIANCE_RATE" -> Comparator.comparingDouble(ChecklistDashboardRankingEntryDTO::getComplianceRate).reversed();
            default                -> Comparator.comparingLong(ChecklistDashboardRankingEntryDTO::getAvgDelayMinutes).reversed();
        };
        return list.stream().sorted(comparator).collect(Collectors.toList());
    }

    public Page<ChecklistDashboardOperationRowDTO> getOperations(ChecklistDashboardFilterParams params,
                                                                  String sortBy,
                                                                  Pageable pageable) {
        long total = dashboardQueryRepo.countOperations(params);
        if (total == 0) return Page.empty(pageable);

        long sdMinutes = Math.round(params.standardDurationHours() * 60);
        int offset = (int) pageable.getOffset();
        int size   = pageable.getPageSize();
        List<DashboardOperationRow> rows = dashboardQueryRepo.fetchOperationsPage(params, sortBy, offset, size);

        List<Long> ids = rows.stream().map(DashboardOperationRow::id).collect(Collectors.toList());

        Map<Long, String> operatorMap     = dashboardQueryRepo.fetchFirstOperatorNames(ids);
        Map<Long, String> registrationMap = dashboardQueryRepo.fetchFirstOperatorIds(ids);
        Map<Long, String> deptMap         = dashboardQueryRepo.fetchPrimaryDepartmentNames(ids);

        List<ChecklistDashboardOperationRowDTO> content = rows.stream().map(r -> {
            long totalMinutes = (r.startTime() != null && r.endTime() != null)
                    ? Duration.between(r.startTime(), r.endTime()).toMinutes() : 0L;
            long delayMinutes = Math.max(0L, totalMinutes - sdMinutes);
            return ChecklistDashboardOperationRowDTO.builder()
                    .operationId(r.id())
                    .partNumber(r.partNumber() != null ? r.partNumber() : "N/A")
                    .smtLine(r.smtLine() != null ? r.smtLine() : "N/A")
                    .department(deptMap.getOrDefault(r.id(), "N/A"))
                    .operatorRegistration(registrationMap.getOrDefault(r.id(), "N/A"))
                    .operatorName(operatorMap.getOrDefault(r.id(), "N/A"))
                    .startTime(r.startTime())
                    .endTime(r.endTime())
                    .totalMinutes(totalMinutes)
                    .delayMinutes(delayMinutes)
                    .status(r.status())
                    .build();
        }).collect(Collectors.toList());

        return new PageImpl<>(content, pageable, total);
    }

    public ChecklistDashboardFilterOptionsDTO getFilterOptions() {
        List<Department> depts = departmentRepository.findAll();
        List<String> smtLines  = operationRepository.findAllDistinctSmtLines();
        List<String> parts     = operationRepository.findAllDistinctPartNumbers();

        List<ChecklistDashboardFilterOptionsDTO.DepartmentOption> deptOptions = depts.stream()
                .map(d -> ChecklistDashboardFilterOptionsDTO.DepartmentOption.builder()
                        .id(d.getId()).name(d.getDescription() != null ? d.getDescription() : d.getName()).build())
                .collect(Collectors.toList());

        return ChecklistDashboardFilterOptionsDTO.builder()
                .departments(deptOptions)
                .smtLines(smtLines)
                .partNumbers(parts)
                .build();
    }
}
