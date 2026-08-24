package com.foxconn.smtchangeover.records;

public record DashboardTimeSeriesRow(int year, int month, int day, long operationCount, long lateCount) {}
