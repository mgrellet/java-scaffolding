package com.user.mapper;

import com.user.dto.CreateUserDto;
import com.user.dto.UserDto;
import com.user.entity.User;

public class UserMapper {
    public static User toEntity(CreateUserDto createUserDto){
        return new User(
            createUserDto.firstName(),
            createUserDto.lastName(),
            createUserDto.email(),
            createUserDto.password()
        );
    }
    
    public static UserDto toDto(User user){
        return new UserDto(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail()
        );
    }
}
