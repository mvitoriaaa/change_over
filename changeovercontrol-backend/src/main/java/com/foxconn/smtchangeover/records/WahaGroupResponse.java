package com.foxconn.smtchangeover.records;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record WahaGroupResponse(
        String id,
        String ownerPn,
        String subject
) {}