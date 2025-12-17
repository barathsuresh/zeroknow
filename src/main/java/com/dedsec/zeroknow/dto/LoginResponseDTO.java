package com.dedsec.zeroknow.dto;

import java.util.List;

import lombok.Data;
@Data
public class LoginResponseDTO {
    private String jwtToken;

    private String username;
    private List<String> roles;

    public LoginResponseDTO(String username, List<String> roles, String jwtToken) {
        this.username = username;
        this.roles = roles;
        this.jwtToken = jwtToken;
    }
}
