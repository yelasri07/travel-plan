package com.travelplan.userservice.services;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.travelplan.userservice.dto.UserDTO.UserOutput;
import com.travelplan.userservice.exception.NotFoundException;
import com.travelplan.userservice.mapper.UserMapper;
import com.travelplan.userservice.models.User;
import com.travelplan.userservice.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(username));

        return user;
    }

    public UserOutput getUser(final String userId) {
        User user = getUserById(userId);
        Set<String> authorities = user.getAuthorities().stream().map(p -> p.toString()).collect(Collectors.toSet());
        return UserMapper.toUserOutput(user, null, user.getRole().getName().toString(), authorities);
    }

    public User getUserById(final String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Whoops! user not found."));

        return user;
    }
}
