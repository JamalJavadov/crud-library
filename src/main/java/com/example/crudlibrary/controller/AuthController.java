package com.example.crudlibrary.controller;

import com.example.crudlibrary.model.dto.auth.AuthenticationRequestDto;
import com.example.crudlibrary.model.dto.auth.AuthenticationResponseDto;
import com.example.crudlibrary.model.dto.userDto.UserRequestDto;
import com.example.crudlibrary.service.UserService;
import com.example.crudlibrary.service.securityservice.LdapAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final LdapAuthService ldapAuthService;
    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<AuthenticationResponseDto> login(@Valid @RequestBody AuthenticationRequestDto request) {
        AuthenticationResponseDto response = ldapAuthService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/add-user")
    public String create(@RequestBody UserRequestDto userRequestDto){
        userService.userRegister(userRequestDto);
        return "Created";
    }
}
