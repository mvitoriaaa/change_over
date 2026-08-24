package com.foxconn.smtchangeover.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.security.Principal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserPrincipal implements Principal {
    private String userId;
    private String name;
    private List<String> roles;

    @Override
    public String getName() {
        return this.name;
    }
}