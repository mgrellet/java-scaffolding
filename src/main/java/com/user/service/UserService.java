package com.user.service;

import java.util.List;

import com.user.dto.CreateUserDto;
import com.user.dto.UpdateUserDto;
import com.user.dto.UserDto;

public interface UserService {

    List<UserDto> getAllUsers();
    UserDto getUserById(Long id);
    UserDto createUser(CreateUserDto userDto);
    UserDto updateUser(Long id, UpdateUserDto userDto);
    void deleteUser(Long id);
    
}
