package com.foxconn.smtchangeover.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MailLangContentDTO {
    private String subject;
    private String body;
    private String footerLinkUrl;
}