package com.tanushri.store.users;

import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.file.AccessDeniedException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@AllArgsConstructor
@Service
public class UserService {

    private final UserRepository repository;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public Long register(RegisterUserRequest request){
        if(repository.existsByEmail(request.getEmail()))
            throw new DuplicateUserException();
        User user = mapper.toEntity(request);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole(Role.USER);
        repository.save(user);
        return user.getId();
    }

    public List<UserDto> getAllUsers(String sortBy){
        List<User> users = repository.findAll(Sort.by(sortBy));
        return users.stream()
                .map(mapper::toDto)
                .toList();
    }

    public UserDto getUser(Long id){
        Optional<User> user = repository.findById(id);
        return user.map(mapper::toDto).orElseThrow(UserNotFoundException::new);
    }

    public UserDto update(Long id, UpdateUserRequest request){
        User user = repository.findById(id).orElse(null);
        if(Objects.nonNull(user)){
            mapper.update(request, user);
            repository.save(user);
            return mapper.toDto(user);
        }
        else
            throw new UserNotFoundException();
    }

    public void delete(Long id){
        User user = repository.findById(id).orElse(null);
        if(Objects.nonNull(user)){
            repository.delete(user);
        }
        else
            throw new UserNotFoundException();
    }

    public void updatePassword(Long id, ChangePasswordRequest request) throws AccessDeniedException {
        User user = repository.findById(id).orElse(null);
        if(Objects.nonNull(user)) {
            if(passwordEncoder.matches(request.getOldPassword(), user.getPassword())){
                user.setPassword(passwordEncoder.encode(request.getNewPassword()));
                repository.save(user);
            } else throw new AccessDeniedException("Old password is incorrect");
        }
        else throw new UserNotFoundException();
    }
}
