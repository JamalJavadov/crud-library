package com.example.crudlibrary.controller;

import com.example.crudlibrary.model.dto.refreshtoken.TokenRefreshRequestDto;
import com.example.crudlibrary.model.dto.refreshtoken.TokenRefreshResponseDto;
import com.example.crudlibrary.service.securityservice.UserRefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/refresh-token")
public class RefreshTokenController {
    private final UserRefreshTokenService userRefreshTokenService;

    @PostMapping("/refresh")
    public ResponseEntity<TokenRefreshResponseDto> refresh (@RequestBody
    TokenRefreshRequestDto tokenRefreshRequestDto){
    return ResponseEntity.ok(userRefreshTokenService.refreshToken(tokenRefreshRequestDto));
    }


    @DeleteMapping("/delete")
    public ResponseEntity<String> logOut(@RequestBody TokenRefreshRequestDto trq){
        return ResponseEntity.ok(userRefreshTokenService.logout(trq));
    }

}
