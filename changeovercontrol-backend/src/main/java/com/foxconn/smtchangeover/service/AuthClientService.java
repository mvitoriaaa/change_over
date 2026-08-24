package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.ExternalLoginRequest;
import com.foxconn.smtchangeover.dto.ExternalLoginResponse;
import com.foxconn.smtchangeover.dto.ExternalRoleResponse;
import com.foxconn.smtchangeover.exceptions.ApiAuthenticationException;
import com.foxconn.smtchangeover.exceptions.ExternalServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class AuthClientService {

    private final RestTemplate restTemplate;
    private final String externalApiBaseUrl;
    private final String programName;

    public AuthClientService(RestTemplate restTemplate,
                             @Value("${external.api.base-url}") String externalApiBaseUrl,
                             @Value("${external.api.program-name}") String programName) {
        this.restTemplate = restTemplate;
        this.externalApiBaseUrl = externalApiBaseUrl;
        this.programName = programName;
    }

    public ExternalLoginResponse authenticate(String login, String password) {
        String url = externalApiBaseUrl + "/login";
        ExternalLoginRequest requestBody = new ExternalLoginRequest(login, password, this.programName);

        try {
            ResponseEntity<ExternalLoginResponse> response = restTemplate.postForEntity(url, requestBody, ExternalLoginResponse.class);
            System.out.println("Response body: " + response.getBody());
            return response.getBody();
        } catch (HttpClientErrorException e) {
            String errorMessage = e.getResponseBodyAsString();

            // Se a mensagem estiver vazia, usar mensagem padrão baseada no status
            if (errorMessage == null || errorMessage.trim().isEmpty() || errorMessage.equals("\"\"")) {
                errorMessage = switch (e.getStatusCode()) {
                    case HttpStatus.UNAUTHORIZED -> "Usuário e/ou senha inválido";
                    case HttpStatus.NOT_FOUND -> "Usuário não existe";
                    case HttpStatus.FORBIDDEN -> "Usuário está inativo";
                    case HttpStatus.BAD_REQUEST -> "Erro de solicitação";
                    default -> "Erro de autenticação";
                };
            } else {
                errorMessage = errorMessage.replace("\"", "");
            }

            throw new ApiAuthenticationException(errorMessage);
        } catch (Exception e) {
            throw new ExternalServiceException("Erro de sistema ao tentar autenticar.");
        }
    }

    public List<ExternalRoleResponse> getUserRoles(String userId) {
        String url = externalApiBaseUrl + "/getUserRoles/" + userId + "/" + this.programName;

        try {
            ResponseEntity<List<ExternalRoleResponse>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<List<ExternalRoleResponse>>() {
                    }
            );
            return response.getBody();
        } catch (HttpClientErrorException e) {
            // As mensagens de erro vêm diretamente da API externa
            throw new ApiAuthenticationException(e.getResponseBodyAsString().replace("\"", ""));
        } catch (Exception e) {
            throw new ExternalServiceException("Erro de sistema ao buscar as roles do usuário.");
        }
    }
}
