package com.user.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.user.dto.CreateUserDto;
import com.user.dto.PokemonDto;
import com.user.dto.UpdateUserDto;
import com.user.dto.UserDto;
import com.user.entity.Pokemon;
import com.user.entity.User;
import com.user.mapper.PokemonMapper;
import com.user.mapper.UserMapper;
import com.user.repository.UserRepository;
import com.user.exceptions.UserNotFoundException;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PokemonClient pokemonClient;

    public UserServiceImpl(UserRepository userRepository, PokemonClient pokemonClient) {
        this.userRepository = userRepository;
        this.pokemonClient = pokemonClient;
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
        if (Objects.isNull(user)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }
        return UserMapper.toDto(user);
    }

    @Override
    public UserDto createUser(CreateUserDto userDto) {

        List<PokemonDto> pokemonDtos = userDto.pokemonIds().stream().map(pokemonClient::getPokemonById).toList();

        User user = UserMapper.toEntity(userDto, pokemonDtos);
        return UserMapper.toDto(userRepository.save(user));
    }

    @Override
    public UserDto updateUser(Long id, UpdateUserDto userDto) {
        User existingUser = userRepository.findById(id).orElse(null);
        if (Objects.isNull(existingUser)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }

        if (userDto.pokemonIds().isEmpty() || Objects.isNull(userDto.pokemonIds())) {
            existingUser.getPokemons().clear();
        } else {
            existingUser.getPokemons().clear();
            List<PokemonDto> pokemonDtos = userDto.pokemonIds().stream().map(pokemonClient::getPokemonById).toList();
            pokemonDtos.forEach(pokemonDto -> {
                Pokemon pokemon = PokemonMapper.toEntity(pokemonDto);
                existingUser.addPokemon(pokemon);
            });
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
        if (Objects.isNull(existingUser)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }
        userRepository.delete(existingUser);
    }
}
