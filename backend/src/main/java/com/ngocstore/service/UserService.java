package com.ngocstore.service;

import com.ngocstore.config.JwtTokenProvider;
import com.ngocstore.dto.AuthRequest;
import com.ngocstore.dto.AuthResponse;
import com.ngocstore.dto.RegisterRequest;
import com.ngocstore.dto.UserDto;
import com.ngocstore.entity.Role;
import com.ngocstore.entity.User;
import com.ngocstore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisCacheService redisCacheService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên đăng nhập!");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự!");
        }
        if (userRepository.existsByUsername(request.getUsername().trim())) {
            throw new IllegalArgumentException("Tên đăng nhập đã tồn tại trên hệ thống!");
        }

        // Security: Prevent public self-registration as ADMIN
        Role requestedRole = request.getRole() != null ? request.getRole() : Role.BUYER;
        if (requestedRole == Role.ADMIN) {
            throw new SecurityException("Không được phép tự đăng ký tài khoản Quản Trị Viên (ADMIN)!");
        }
        Role role = requestedRole;

        User user = User.builder()
                .username(request.getUsername().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .address(request.getAddress())
                .role(role)
                .shopName(request.getShopName())
                .bankName(request.getBankName())
                .bankCode(request.getBankCode())
                .bankAccountNo(request.getBankAccountNo())
                .bankAccountName(request.getBankAccountName())
                .active(true)
                .build();

        user = userRepository.save(user);

        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return new AuthResponse(token, UserDto.fromEntity(user));
    }

    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("Tài khoản hoặc mật khẩu không chính xác!"));

        if (Boolean.FALSE.equals(user.getActive())) {
            throw new RuntimeException("Tài khoản đã bị tạm khóa, vui lòng liên hệ ban quản trị!");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Tài khoản hoặc mật khẩu không chính xác!");
        }

        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return new AuthResponse(token, UserDto.fromEntity(user));
    }

    @Transactional
    public UserDto updateBankDetails(Long salerId, String bankName, String bankCode, String accountNo, String accountName, String shopName) {
        User user = userRepository.findById(salerId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy người bán!"));

        if (bankName != null) user.setBankName(bankName);
        if (bankCode != null) user.setBankCode(bankCode);
        if (accountNo != null) user.setBankAccountNo(accountNo);
        if (accountName != null) user.setBankAccountName(accountName);
        if (shopName != null) user.setShopName(shopName);

        user = userRepository.save(user);
        return UserDto.fromEntity(user);
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream().map(UserDto::fromEntity).collect(Collectors.toList());
    }

    public List<UserDto> getSalers() {
        return userRepository.findByRole(Role.SALER).stream().map(UserDto::fromEntity).collect(Collectors.toList());
    }

    @Transactional
    public UserDto toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Người dùng không tồn tại!"));
        boolean nextActive = !Boolean.TRUE.equals(user.getActive());
        user.setActive(nextActive);
        user = userRepository.save(user);
        redisCacheService.setUserRevoked(user.getId(), !nextActive);
        return UserDto.fromEntity(user);
    }

    @Transactional
    public UserDto updateProfile(Long userId, String fullName, String email, String phone, String address) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản!"));
        if (fullName != null && !fullName.isBlank()) user.setFullName(fullName.trim());
        if (email != null) user.setEmail(email.isBlank() ? null : email.trim());
        if (phone != null) user.setPhone(phone.isBlank() ? null : phone.trim());
        if (address != null) user.setAddress(address.isBlank() ? null : address.trim());
        return UserDto.fromEntity(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản!"));
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác!");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự!");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
