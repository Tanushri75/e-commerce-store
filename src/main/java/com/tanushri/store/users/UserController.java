package com.tanushri.store.users;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.file.AccessDeniedException;
import java.util.*;

@RequiredArgsConstructor
@RequestMapping("/users")
@RestController
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<Long> registerUser(@Valid @RequestBody RegisterUserRequest request,
                                          UriComponentsBuilder uriBuilder){
        Long id = userService.register(request);
        URI uri = uriBuilder.path("/users/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(uri).body(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<UserDto>> getAllUsers(
            @RequestParam(required = false, defaultValue = "", name = "sort") String sortBy) {
        Set<String> validSortFields = Set.of("id", "name", "email");
        if(!validSortFields.contains(sortBy))
            sortBy = "name";
        return ResponseEntity.ok(userService.getAllUsers(sortBy));
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @GetMapping("/{id}")
    public UserDto getUser(@PathVariable Long id){
        return userService.getUser(id);
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @PutMapping("/{id}")
    public UserDto updateUser(@PathVariable(name = "id") Long id, @Valid @RequestBody UpdateUserRequest userRequest){
        return userService.update(id, userRequest);
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable(name = "id") Long id){
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal")
    @PostMapping("/{id}/change-password")
    public ResponseEntity<?> updatePassword(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody ChangePasswordRequest request) {
        try {
            userService.updatePassword(id, request);
            return ResponseEntity.accepted().build();
        }
        catch (AccessDeniedException exception){
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
        }
    }
}
