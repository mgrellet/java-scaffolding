package com.user.service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.user.dto.CreateUserDto;
import com.user.dto.PokemonDto;
import com.user.dto.UpdateUserDto;
import com.user.dto.UserDto;
import com.user.entity.User;
import com.user.mapper.PokemonMapper;
import com.user.mapper.UserMapper;
import com.user.repository.UserRepository;
import com.user.exceptions.EmailAlreadyExistsException;
import com.user.exceptions.UserNotFoundException;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PokemonClient pokemonClient;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, PokemonClient pokemonClient,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.pokemonClient = pokemonClient;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<UserDto> getAllUsers() {
        List<User> users = userRepository.findAll(Sort.by("id"));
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
        if (userRepository.existsByEmail(userDto.email())) {
            throw new EmailAlreadyExistsException(userDto.email());
        }

        List<PokemonDto> pokemonDtos = fetchPokemons(userDto.pokemonIds());

        User user = UserMapper.toEntity(userDto, pokemonDtos);
        user.setPassword(passwordEncoder.encode(userDto.password()));
        return UserMapper.toDto(userRepository.save(user));
    }

    @Override
    public UserDto updateUser(Long id, UpdateUserDto userDto) {
        User existingUser = userRepository.findById(id).orElse(null);
        if (Objects.isNull(existingUser)) {
            throw new UserNotFoundException("User not found with id: " + id);
        }

        if (userRepository.existsByEmailAndIdNot(userDto.email(), id)) {
            throw new EmailAlreadyExistsException(userDto.email());
        }

        List<PokemonDto> pokemonDtos = fetchPokemons(userDto.pokemonIds());
        existingUser.getPokemons().clear();
        pokemonDtos.forEach(pokemonDto -> existingUser.addPokemon(PokemonMapper.toEntity(pokemonDto)));

        existingUser.setFirstName(userDto.firstName());
        existingUser.setLastName(userDto.lastName());
        existingUser.setEmail(userDto.email());
        if (userDto.password() != null) {
            existingUser.setPassword(passwordEncoder.encode(userDto.password()));
        }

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

    /** Resolves pokemons from PokeAPI in parallel; null/empty ids yield an empty list. */
    private List<PokemonDto> fetchPokemons(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<CompletableFuture<PokemonDto>> futures = ids.stream()
                .distinct()
                .map(id -> CompletableFuture.supplyAsync(() -> pokemonClient.getPokemonById(id)))
                .toList();
        try {
            return futures.stream().map(CompletableFuture::join).toList();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw e;
        }
    }
}
