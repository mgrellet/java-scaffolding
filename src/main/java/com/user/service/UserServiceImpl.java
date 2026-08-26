package com.user.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.user.dto.CreateUserDto;
import com.user.dto.UpdateUserDto;
import com.user.dto.UserDto;
import com.user.entity.User;
import com.user.mapper.UserMapper;
import com.user.repository.UserRepository;
import com.user.exceptions.UserNotFoundException;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public List<UserDto> getAllUsers() {
        List<User> users = userRepository.findAll();
        List<UserDto> userDtos = users.stream().map(UserMapper::toDto).toList();
        return userDtos;
    }

    @Override
    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id).orElse(null);
        if(Objects.isNull(user)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }
        return UserMapper.toDto(user);
    }

    @Override
    public UserDto createUser(CreateUserDto userDto) {
        User user = UserMapper.toEntity(userDto);
        return UserMapper.toDto(userRepository.save(user));
    }

    @Override
    public UserDto updateUser(Long id, UpdateUserDto userDto) {
        User existingUser = userRepository.findById(id).orElse(null);
        if(Objects.isNull(existingUser)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }

        existingUser.setFirstName(userDto.firstName());
        existingUser.setLastName(userDto.lastName());
        existingUser.setEmail(userDto.email());

        User updatedUser = userRepository.save(existingUser);
        return UserMapper.toDto(updatedUser);
    }

    @Override
    public void deleteUser(Long id) {
        User existingUser = userRepository.findById(id).orElse(null);
        if(Objects.isNull(existingUser)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }
        userRepository.delete(existingUser);
    }
}
