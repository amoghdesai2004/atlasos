
package com.atlasos.user.controller;

import com.atlasos.auth.filter.JwtAuthenticationFilter;
import com.atlasos.user.dto.CreateUserRequest;
import com.atlasos.user.dto.UpdateUserRequest;
import com.atlasos.user.dto.UserResponse;
import com.atlasos.user.entity.UserRole;
import com.atlasos.user.service.UserService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    // Mock the JWT filter for this controller test slice.
    @MockitoBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void shouldReturnAllUsers() throws Exception {

        UserResponse user = new UserResponse(
                UUID.randomUUID(),
                "Amogh",
                "amogh@gmail.com",
                UserRole.ENGINEER,
                Instant.now(),
                Instant.now()
        );

        Page<UserResponse> userPage = new PageImpl<>(
                List.of(user),
                PageRequest.of(0, 10),
                1
        );

        when(userService.getAllUsers(any(Pageable.class)))
                .thenReturn(userPage);

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Amogh"))
                .andExpect(jsonPath("$.content[0].email")
                        .value("amogh@gmail.com"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void shouldReturnUserById() throws Exception {

        UUID userId = UUID.randomUUID();

        UserResponse user = new UserResponse(
                userId,
                "Amogh",
                "amogh@gmail.com",
                UserRole.ENGINEER,
                Instant.now(),
                Instant.now()
        );

        when(userService.getUserById(userId))
                .thenReturn(user);

        mockMvc.perform(get("/api/v1/users/{id}", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.name").value("Amogh"));
    }

    @Test
    void shouldCreateUser() throws Exception {

        UserResponse response = new UserResponse(
                UUID.randomUUID(),
                "Amogh",
                "amogh@gmail.com",
                UserRole.ENGINEER,
                Instant.now(),
                Instant.now()
        );

        when(userService.createUser(any(CreateUserRequest.class)))
                .thenReturn(response);

        String requestBody = """
                {
                    "name": "Amogh",
                    "email": "amogh@gmail.com",
                    "role": "ENGINEER"
                }
                """;

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Amogh"))
                .andExpect(jsonPath("$.email").value("amogh@gmail.com"));
    }

    @Test
    void shouldUpdateUser() throws Exception {

        UUID userId = UUID.randomUUID();

        UserResponse response = new UserResponse(
                userId,
                "Updated Amogh",
                "updated@gmail.com",
                UserRole.MANAGER,
                Instant.now(),
                Instant.now()
        );

        when(userService.updateUser(
                eq(userId),
                any(UpdateUserRequest.class)
        )).thenReturn(response);

        String requestBody = """
                {
                    "name": "Updated Amogh",
                    "email": "updated@gmail.com",
                    "role": "MANAGER"
                }
                """;

        mockMvc.perform(put("/api/v1/users/{id}", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Amogh"))
                .andExpect(jsonPath("$.role").value("MANAGER"));
    }

    @Test
    void shouldDeleteUser() throws Exception {

        UUID userId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/users/{id}", userId))
                .andExpect(status().isNoContent());

        verify(userService).deleteUser(userId);
    }

    @Test
    void shouldRejectInvalidUserRequest() throws Exception {

        String invalidRequest = """
                {
                    "name": "",
                    "email": "invalid-email",
                    "role": "ENGINEER"
                }
                """;

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(userService, never())
                .createUser(any(CreateUserRequest.class));
    }
}
