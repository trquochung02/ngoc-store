package com.ngocstore.auth.dto;

import com.ngocstore.auth.entity.Role;
import lombok.*;

public class AuthDtos {
    @Data
    public static class AuthRequest {
        private String username;
        private String password;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthResponse {
        private String token;
        private UserDto user;
    }

    @Data
    public static class RegisterRequest {
        private String username;
        private String password;
        private String fullName;
        private String email;
        private String phone;
        private String address;
        private Role role;
        private String shopName;
        private String bankName;
        private String bankCode;
        private String bankAccountNo;
        private String bankAccountName;
    }
}
