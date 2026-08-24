package com.foxconn.smtchangeover.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ExternalLoginRequest {
    private String login;
    private String password;
    private String programName;
}