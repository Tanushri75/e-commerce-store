package com.tanushri.store.users;

import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserDto toDto(User user);
    User toEntity(RegisterUserRequest userRequest);
    void update(UpdateUserRequest userRequest, @MappingTarget User user);
}
