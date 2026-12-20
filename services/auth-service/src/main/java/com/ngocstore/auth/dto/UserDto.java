package com.ngocstore.auth.dto;

import com.ngocstore.auth.entity.Role;
import com.ngocstore.auth.entity.User;
import lombok.*;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private Long id;
    private String username;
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
    private Boolean active;
    private LocalDateTime createdAt;

    public static UserDto fromEntity(User u) {
        if (u == null) return null;
        return UserDto.builder()
                .id(u.getId()).username(u.getUsername()).fullName(u.getFullName())
                .email(u.getEmail()).phone(u.getPhone()).address(u.getAddress())
                .role(u.getRole()).shopName(u.getShopName()).bankName(u.getBankName())
                .bankCode(u.getBankCode()).bankAccountNo(u.getBankAccountNo())
                .bankAccountName(u.getBankAccountName()).active(u.getActive())
                .createdAt(u.getCreatedAt()).build();
    }
}
