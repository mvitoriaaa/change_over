package com.foxconn.smtchangeover.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record WahaSessionStatusResponse(String status) {}
