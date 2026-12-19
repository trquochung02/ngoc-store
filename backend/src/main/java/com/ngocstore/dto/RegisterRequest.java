package com.ngocstore.dto;

import com.ngocstore.entity.Role;
import lombok.Data;

@Data
public class RegisterRequest {
    private String username;
    private String password;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private Role role; // BUYER or SALER

    // Saler specific optional registrations
    private String shopName;
    private String bankName;
    private String bankCode;
    private String bankAccountNo;
    private String bankAccountName;
}
