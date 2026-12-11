package org.example.cloudstorage.api.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.cloudstorage.api.dto.request.RefreshTokenDto;
import org.example.cloudstorage.api.dto.request.UserCredentialsDto;
import org.example.cloudstorage.api.dto.response.AccessAndRefreshTokenDto;
import org.example.cloudstorage.core.security.RefreshTokenService;
import org.example.cloudstorage.core.security.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    @PostMapping("sign-in")
    public ResponseEntity<AccessAndRefreshTokenDto> signIn(@Valid @RequestBody UserCredentialsDto userCredentialsDto){
        AccessAndRefreshTokenDto accessAndRefreshTokenDto = authService.signIn(userCredentialsDto);
        return ResponseEntity.ok(accessAndRefreshTokenDto);
    }

    @PostMapping("refresh")
    public ResponseEntity<AccessAndRefreshTokenDto> refresh(@RequestBody RefreshTokenDto refreshTokenDto){
        AccessAndRefreshTokenDto accessAndRefreshTokenDto = authService.refresh(refreshTokenDto);
        return ResponseEntity.ok(accessAndRefreshTokenDto);
    }


    @PostMapping("logout")
    public ResponseEntity<Void> logout(Authentication authentication) {

        refreshTokenService.delete(authentication.getName());

        return ResponseEntity.ok().build();
    }
}
