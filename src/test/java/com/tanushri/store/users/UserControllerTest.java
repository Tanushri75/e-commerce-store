package com.tanushri.store.users;

import com.tanushri.store.common.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;

import java.nio.file.AccessDeniedException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldRegisterUserAndReturnCreatedWhenInputIsValid() throws Exception {
        when(userService.register(any(RegisterUserRequest.class))).thenReturn(42L);

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"name\":\"Alice\","
                                + "\"email\":\"alice@example.com\","
                                + "\"password\":\"secret1\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/users/42"))
                .andExpect(content().string("42"));

        verify(userService).register(argThat(request ->
                "Alice".equals(request.getName())
                        && "alice@example.com".equals(request.getEmail())
                        && "secret1".equals(request.getPassword())));
    }

    @Test
    void shouldRejectRegistrationWhenRequiredFieldsAreMissing() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void shouldRejectRegistrationWhenFieldsAreMalformed() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"name\":\"Alice\","
                                + "\"email\":\"not-an-email\","
                                + "\"password\":\"x\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void shouldRejectRegistrationWhenEmailIsAlreadyUsed() throws Exception {
        when(userService.register(any(RegisterUserRequest.class))).thenThrow(new DuplicateUserException());

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"name\":\"Alice\","
                                + "\"email\":\"alice@example.com\","
                                + "\"password\":\"secret1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Email is already registered"));
    }

    @Test
    void shouldReturnInvalidRequestBodyWhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request Body"));
    }

    @Test
    void shouldGetAllUsersWhenValidSortIsRequested() throws Exception {
        var dto = new UserDto();
        dto.setId(1L);
        dto.setName("Alice");
        dto.setEmail("alice@example.com");
        when(userService.getAllUsers("email")).thenReturn(List.of(dto));

        mockMvc.perform(get("/users").param("sort", "email"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email").value("alice@example.com"));

        verify(userService).getAllUsers("email");
    }

    @Test
    void shouldFallbackToNameSortWhenSortFieldIsInvalid() throws Exception {
        when(userService.getAllUsers("name")).thenReturn(List.of());

        mockMvc.perform(get("/users").param("sort", "password"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(userService).getAllUsers("name");
    }

    @Test
    void shouldGetUserWhenUserExists() throws Exception {
        var dto = new UserDto();
        dto.setId(7L);
        dto.setName("Alice");
        when(userService.getUser(7L)).thenReturn(dto);

        mockMvc.perform(get("/users/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.name").value("Alice"));
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        when(userService.getUser(7L)).thenThrow(new UserNotFoundException());

        mockMvc.perform(get("/users/7"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User not found"));
    }

    @Test
    void shouldUpdateUserWhenInputIsValid() throws Exception {
        var dto = new UserDto();
        dto.setId(3L);
        dto.setName("Updated");
        dto.setEmail("updated@example.com");
        when(userService.update(eq(3L), any(UpdateUserRequest.class))).thenReturn(dto);

        mockMvc.perform(put("/users/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"name\":\"Updated\","
                                + "\"email\":\"updated@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated"));

        verify(userService).update(eq(3L), argThat(request ->
                "Updated".equals(request.getName())
                        && "updated@example.com".equals(request.getEmail())));
    }

    @Test
    void shouldRejectUpdateWhenFieldsAreInvalid() throws Exception {
        mockMvc.perform(put("/users/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"name\":null,"
                                + "\"email\":\"bad-email\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void shouldDeleteUserAndReturnNoContentWhenUserExists() throws Exception {
        mockMvc.perform(delete("/users/9"))
                .andExpect(status().isNoContent());

        verify(userService).delete(9L);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingMissingUser() throws Exception {
        doThrow(new UserNotFoundException()).when(userService).delete(9L);

        mockMvc.perform(delete("/users/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("User not found"));
    }

    @Test
    void shouldAcceptPasswordChangeWhenInputIsValid() throws Exception {
        mockMvc.perform(post("/users/5/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"oldPassword\":\"old-secret\","
                                + "\"newPassword\":\"new-secret\"}"))
                .andExpect(status().isAccepted());

        verify(userService).updatePassword(eq(5L), argThat(request ->
                "old-secret".equals(request.getOldPassword())
                        && "new-secret".equals(request.getNewPassword())));
    }

    @Test
    void shouldRejectPasswordChangeWhenNewPasswordIsTooShort() throws Exception {
        mockMvc.perform(post("/users/5/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"oldPassword\":\"old-secret\","
                                + "\"newPassword\":\"x\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnForbiddenWhenOldPasswordIsIncorrect() throws Exception {
        doThrow(new AccessDeniedException("Old password is incorrect"))
                .when(userService).updatePassword(eq(5L), any(ChangePasswordRequest.class));

        mockMvc.perform(post("/users/5/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{" +
                                "\"oldPassword\":\"wrong\","
                                + "\"newPassword\":\"new-secret\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().string("Old password is incorrect"));
    }

    @Test
    void shouldDeclareAdminOnlyAccessForGetAllUsers() throws NoSuchMethodException {
        var annotation = UserController.class
                .getMethod("getAllUsers", String.class)
                .getAnnotation(PreAuthorize.class);

        assertNotNull(annotation);
        assertTrue(annotation.value().contains("hasRole('ADMIN')"));
    }

    @Test
    void shouldDeclareSelfOrAdminAccessForProtectedUserEndpoints() {
        for (var methodName : new String[]{"getUser", "updateUser", "deleteUser", "updatePassword"}) {
            var method = java.util.Arrays.stream(UserController.class.getDeclaredMethods())
                    .filter(candidate -> candidate.getName().equals(methodName))
                    .findFirst().orElseThrow();
            var annotation = method.getAnnotation(PreAuthorize.class);

            assertNotNull(annotation);
            assertTrue(annotation.value().contains("hasRole('ADMIN')")
                    && annotation.value().contains("#id == authentication.principal"));
        }
    }
}
