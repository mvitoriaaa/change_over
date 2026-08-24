package com.foxconn.smtchangeover.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MockUserService {
    private Map<String, MockUser> usersMap;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void loadUsers() {
        try {
            ClassPathResource resource = new ClassPathResource("mock-users.json");
            List<MockUser> users = objectMapper.readValue(
                    resource.getInputStream(),
                    new TypeReference<List<MockUser>>() {
                    }
            );
            usersMap = users.stream()
                    .collect(Collectors.toMap(MockUser::register, user -> user));

            log.info("Carregados {} usuários mockados", users.size());

        } catch (IOException e) {
            log.error("Erro ao carregar usuários mockados", e);
            throw new RuntimeException("Falha ao inicializar usuários mockados", e);
        }
    }

    public boolean authenticateUser(String register, String password) {
        return findByRegister(register)
                .map(user -> user.password().equals(password))
                .orElse(false);
    }

    public Optional<MockUser> findByRegister(String register) {
        return Optional.ofNullable(usersMap.get(register));
    }



    public record MockUser(
            String register,
            String name,
            String email,
            String password,
            List<String> roles
    ) {
    }

}
