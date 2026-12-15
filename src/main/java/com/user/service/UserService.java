package com.user.service;

import org.springframework.data.domain.Pageable;

import com.user.dto.CreateUserDto;
import com.user.dto.PageResponse;
import com.user.dto.UpdateUserDto;
import com.user.dto.UserDto;

public interface UserService {

    PageResponse<UserDto> getAllUsers(Pageable pageable);
    UserDto getUserById(Long id);
    UserDto createUser(CreateUserDto userDto);
    UserDto updateUser(Long id, UpdateUserDto userDto);
    void deleteUser(Long id);
    
}
