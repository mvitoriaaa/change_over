package com.foxconn.smtchangeover.dto;

import lombok.Data;

@Data
public class ExternalLoginResponse {
    private String name;
    private String token;
    private String email;
}
