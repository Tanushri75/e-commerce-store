package com.tanushri.store.users;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.file.AccessDeniedException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository repository;
    @Mock private UserMapper mapper;
    @Mock private PasswordEncoder passwordEncoder;

    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(repository, mapper, passwordEncoder);
    }

    @Test
    void shouldRegisterUserWhenEmailIsAvailable() {
        var request = new RegisterUserRequest();
        request.setName("Alice");
        request.setEmail("alice@example.com");
        request.setPassword("secret1");
        var user = new User();
        user.setPassword("secret1");

        when(repository.existsByEmail("alice@example.com")).thenReturn(false);
        when(mapper.toEntity(request)).thenReturn(user);
        when(passwordEncoder.encode("secret1")).thenReturn("encoded");
        when(repository.save(user)).thenAnswer(invocation -> {
            invocation.<User>getArgument(0).setId(42L);
            return invocation.getArgument(0);
        });

        Long id = service.register(request);

        assertEquals(42L, id);
        assertEquals("encoded", user.getPassword());
        assertEquals(Role.USER, user.getRole());
        verify(repository).existsByEmail("alice@example.com");
        verify(repository).save(user);
    }

    @Test
    void shouldRejectRegistrationWhenEmailAlreadyExists() {
        var request = new RegisterUserRequest();
        request.setEmail("alice@example.com");
        when(repository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThrows(DuplicateUserException.class, () -> service.register(request));

        verify(mapper, never()).toEntity(any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldReturnAllUsersSortedByRequestedField() {
        var user = new User();
        var dto = new UserDto();
        dto.setId(1L);
        when(repository.findAll(Sort.by("email"))).thenReturn(List.of(user));
        when(mapper.toDto(user)).thenReturn(dto);

        var result = service.getAllUsers("email");

        assertEquals(List.of(dto), result);
        verify(repository).findAll(Sort.by("email"));
    }

    @Test
    void shouldReturnEmptyListWhenNoUsersExist() {
        when(repository.findAll(Sort.by("name"))).thenReturn(List.of());

        assertTrue(service.getAllUsers("name").isEmpty());
    }

    @Test
    void shouldGetUserWhenUserExists() {
        var user = new User();
        var dto = new UserDto();
        when(repository.findById(7L)).thenReturn(Optional.of(user));
        when(mapper.toDto(user)).thenReturn(dto);

        assertSame(dto, service.getUser(7L));
    }

    @Test
    void shouldThrowUserNotFoundWhenGetUserDoesNotExist() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.getUser(7L));
    }

    @Test
    void shouldUpdateUserAndSaveSideEffectWhenUserExists() {
        var user = new User();
        var request = new UpdateUserRequest();
        request.setName("Updated");
        request.setEmail("updated@example.com");
        var dto = new UserDto();
        when(repository.findById(3L)).thenReturn(Optional.of(user));
        when(mapper.toDto(user)).thenReturn(dto);

        var result = service.update(3L, request);

        assertSame(dto, result);
        verify(mapper).update(request, user);
        verify(repository).save(user);
    }

    @Test
    void shouldThrowUserNotFoundWhenUpdatingMissingUser() {
        var request = new UpdateUserRequest();
        when(repository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.update(3L, request));

        verify(repository, never()).save(any());
    }

    @Test
    void shouldDeleteUserAndSaveNoReplacementWhenUserExists() {
        var user = new User();
        when(repository.findById(9L)).thenReturn(Optional.of(user));

        service.delete(9L);

        verify(repository).delete(user);
    }

    @Test
    void shouldThrowUserNotFoundWhenDeletingMissingUser() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.delete(9L));

        verify(repository, never()).delete(any());
    }

    @Test
    void shouldChangePasswordWhenOldPasswordMatches() throws AccessDeniedException {
        var user = User.builder().password("old-encoded").build();
        var request = new ChangePasswordRequest();
        request.setOldPassword("old-secret");
        request.setNewPassword("new-secret");
        when(repository.findById(5L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-secret", "old-encoded")).thenReturn(true);
        when(passwordEncoder.encode("new-secret")).thenReturn("new-encoded");

        service.updatePassword(5L, request);

        assertEquals("new-encoded", user.getPassword());
        verify(repository).save(user);
    }

    @Test
    void shouldRejectPasswordChangeWhenOldPasswordIsWrong() {
        var user = User.builder().password("old-encoded").build();
        var request = new ChangePasswordRequest();
        request.setOldPassword("wrong");
        request.setNewPassword("new-secret");
        when(repository.findById(5L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "old-encoded")).thenReturn(false);

        assertThrows(AccessDeniedException.class, () -> service.updatePassword(5L, request));

        verify(passwordEncoder, never()).encode(anyString());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldThrowUserNotFoundWhenChangingPasswordForMissingUser() {
        var request = new ChangePasswordRequest();
        request.setOldPassword("old");
        request.setNewPassword("new-secret");
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> service.updatePassword(5L, request));
    }

    @Test
    void shouldPropagateRepositoryFailureWhenRegistering() {
        var request = new RegisterUserRequest();
        request.setEmail("alice@example.com");
        when(repository.existsByEmail("alice@example.com")).thenThrow(new RuntimeException("database unavailable"));

        assertThrows(RuntimeException.class, () -> service.register(request));
    }
}
