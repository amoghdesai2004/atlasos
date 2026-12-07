
package com.atlasos.user.service;

import com.atlasos.common.exception.DuplicateResourceException;
import com.atlasos.common.exception.ResourceNotFoundException;
import com.atlasos.user.dto.CreateUserRequest;
import com.atlasos.user.dto.UpdateUserRequest;
import com.atlasos.user.dto.UserResponse;
import com.atlasos.user.entity.User;
import com.atlasos.user.entity.UserRole;
import com.atlasos.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    // TEST 1: Get all users with pagination
    @Test
    void shouldReturnAllUsers() {

        Pageable pageable = PageRequest.of(0, 10);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Amogh");
        user.setEmail("amogh@gmail.com");
        user.setRole(UserRole.ENGINEER);

        Page<User> userPage = new PageImpl<>(
                List.of(user),
                pageable,
                1
        );

        when(userRepository.findAll(pageable))
                .thenReturn(userPage);

        Page<UserResponse> result = userService.getAllUsers(pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals("Amogh", result.getContent().get(0).name());

        verify(userRepository).findAll(pageable);
    }

    // TEST 2: Get user by ID
    @Test
    void shouldReturnUserById() {

        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setName("Amogh");
        user.setEmail("amogh@gmail.com");
        user.setRole(UserRole.ENGINEER);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        UserResponse result = userService.getUserById(userId);

        assertEquals(userId, result.id());
        assertEquals("Amogh", result.name());
    }

    // TEST 3: User not found
    @Test
    void shouldThrowExceptionWhenUserDoesNotExist() {

        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserById(userId)
        );
    }

    // TEST 4: Create user successfully
    @Test
    void shouldCreateUserSuccessfully() {

        CreateUserRequest request = new CreateUserRequest(
                "Amogh",
                "amogh@gmail.com",
                UserRole.ENGINEER
        );

        UUID userId = UUID.randomUUID();

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(userId);
                    return user;
                });

        UserResponse result = userService.createUser(request);

        assertEquals(userId, result.id());
        assertEquals("Amogh", result.name());
        assertEquals("amogh@gmail.com", result.email());

        verify(userRepository).save(any(User.class));
    }

    // TEST 5: Duplicate email
    @Test
    void shouldRejectDuplicateEmail() {

        CreateUserRequest request = new CreateUserRequest(
                "Amogh",
                "amogh@gmail.com",
                UserRole.ENGINEER
        );

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.createUser(request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    // TEST 6: Update user
    @Test
    void shouldUpdateUserSuccessfully() {

        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setName("Old Name");
        user.setEmail("old@gmail.com");
        user.setRole(UserRole.ENGINEER);

        UpdateUserRequest request = new UpdateUserRequest(
                "New Name",
                "new@gmail.com",
                UserRole.MANAGER
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse result = userService.updateUser(userId, request);

        assertEquals("New Name", result.name());
        assertEquals("new@gmail.com", result.email());
        assertEquals(UserRole.MANAGER, result.role());
    }

    // TEST 7: Delete user
    @Test
    void shouldDeleteUserSuccessfully() {

        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        userService.deleteUser(userId);

        verify(userRepository).delete(user);
    }

    // TEST 8: Reject update when email belongs to another user
    @Test
    void shouldRejectUpdateWhenEmailAlreadyExists() {

        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setName("Old Name");
        user.setEmail("old@gmail.com");
        user.setRole(UserRole.ENGINEER);

        UpdateUserRequest request = new UpdateUserRequest(
                "New Name",
                "existing@gmail.com",
                UserRole.MANAGER
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.updateUser(userId, request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    // TEST 9: Reject update when user does not exist
    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingUser() {

        UUID userId = UUID.randomUUID();

        UpdateUserRequest request = new UpdateUserRequest(
                "New Name",
                "new@gmail.com",
                UserRole.MANAGER
        );

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.updateUser(userId, request)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    // TEST 10: Reject deletion when user does not exist
    @Test
    void shouldThrowExceptionWhenDeletingNonExistingUser() {

        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.deleteUser(userId)
        );

        verify(userRepository, never()).delete(any(User.class));
    }
}
