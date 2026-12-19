package com.ngocstore.dto;

import com.ngocstore.entity.Role;
import com.ngocstore.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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

    public static UserDto fromEntity(User user) {
        if (user == null) return null;
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .address(user.getAddress())
                .role(user.getRole())
                .shopName(user.getShopName())
                .bankName(user.getBankName())
                .bankCode(user.getBankCode())
                .bankAccountNo(user.getBankAccountNo())
                .bankAccountName(user.getBankAccountName())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
