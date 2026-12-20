package com.ngocstore.auth.service;

import com.ngocstore.auth.dto.AuthDtos;
import com.ngocstore.auth.dto.UserDto;
import com.ngocstore.auth.entity.Role;
import com.ngocstore.auth.entity.User;
import com.ngocstore.auth.repository.UserRepository;
import com.ngocstore.auth.security.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AuthUserService {

    private static final String PREFIX = "ngoc:";
    private static final String WEBHOOK_DEDUP_PREFIX = PREFIX + "webhook:ref:";
    private static final String USER_REVOKED_PREFIX = PREFIX + "user:revoked:";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final StringRedisTemplate redisTemplate;

    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    public AuthUserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            @Autowired(required = false) StringRedisTemplate redisTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập tên đăng nhập!");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự!");
        }
        if (userRepository.existsByUsername(request.getUsername().trim())) {
            throw new IllegalArgumentException("Tên đăng nhập đã tồn tại trên hệ thống!");
        }
        Role requestedRole = request.getRole() != null ? request.getRole() : Role.BUYER;
        if (requestedRole == Role.ADMIN) {
            throw new SecurityException("Không được phép tự đăng ký tài khoản Quản Trị Viên (ADMIN)!");
        }
        User user = User.builder()
                .username(request.getUsername().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName() != null ? request.getFullName().trim() : request.getUsername().trim())
                .email(request.getEmail())
                .phone(request.getPhone())
                .address(request.getAddress())
                .role(requestedRole)
                .shopName(request.getShopName())
                .bankName(request.getBankName())
                .bankCode(request.getBankCode())
                .bankAccountNo(request.getBankAccountNo())
                .bankAccountName(request.getBankAccountName())
                .active(true)
                .build();
        user = userRepository.save(user);
        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return AuthDtos.AuthResponse.builder().token(token).user(UserDto.fromEntity(user)).build();
    }

    public AuthDtos.AuthResponse login(AuthDtos.AuthRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Tài khoản hoặc mật khẩu không chính xác!"));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new SecurityException("Tài khoản của bạn đã bị tạm khóa!");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Tài khoản hoặc mật khẩu không chính xác!");
        }
        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return AuthDtos.AuthResponse.builder().token(token).user(UserDto.fromEntity(user)).build();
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

    @Transactional
    public UserDto updateBankDetails(Long userId, String bankName, String bankCode, String bankAccountNo, String bankAccountName, String shopName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Người dùng không tồn tại!"));
        if (bankName != null) user.setBankName(bankName);
        if (bankCode != null) user.setBankCode(bankCode);
        if (bankAccountNo != null) user.setBankAccountNo(bankAccountNo.trim());
        if (bankAccountName != null) user.setBankAccountName(bankAccountName.trim().toUpperCase());
        if (shopName != null && !shopName.isBlank()) user.setShopName(shopName.trim());
        return UserDto.fromEntity(userRepository.save(user));
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream().map(UserDto::fromEntity).collect(Collectors.toList());
    }

    public List<UserDto> getSalers() {
        return userRepository.findByRole(Role.SALER).stream().map(UserDto::fromEntity).collect(Collectors.toList());
    }

    public UserDto getUserById(Long id) {
        return userRepository.findById(id).map(UserDto::fromEntity)
                .orElseThrow(() -> new IllegalArgumentException("Người dùng không tồn tại: #" + id));
    }

    @Transactional
    public UserDto toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Người dùng không tồn tại!"));
        boolean nextActive = !Boolean.TRUE.equals(user.getActive());
        user.setActive(nextActive);
        user = userRepository.save(user);
        setUserRevoked(user.getId(), !nextActive);
        return UserDto.fromEntity(user);
    }

    public void setUserRevoked(Long userId, boolean revoked) {
        if (!redisEnabled || redisTemplate == null || userId == null) return;
        String key = USER_REVOKED_PREFIX + userId;
        try {
            if (revoked) redisTemplate.opsForValue().set(key, "1", Duration.ofHours(24));
            else redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis setUserRevoked failed: {}", e.getMessage());
        }
    }

    public long clearAllAppCaches() {
        if (!redisEnabled || redisTemplate == null) return 0;
        try {
            Set<String> keys = redisTemplate.keys(PREFIX + "*");
            if (keys == null || keys.isEmpty()) return 0;
            List<String> safe = keys.stream()
                    .filter(k -> !k.startsWith(WEBHOOK_DEDUP_PREFIX) && !k.startsWith(USER_REVOKED_PREFIX))
                    .toList();
            if (!safe.isEmpty()) redisTemplate.delete(safe);
            return safe.size();
        } catch (Exception e) {
            return 0;
        }
    }

    public Map<String, Object> getRedisHealth() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("enabled", redisEnabled);
        if (!redisEnabled || redisTemplate == null) {
            info.put("status", "DISABLED");
            return info;
        }
        try (var conn = redisTemplate.getConnectionFactory().getConnection()) {
            long start = System.currentTimeMillis();
            String pong = conn.ping();
            long latency = System.currentTimeMillis() - start;
            Set<String> keys = redisTemplate.keys(PREFIX + "*");
            info.put("status", "PONG".equalsIgnoreCase(pong) ? "UP" : pong);
            info.put("latencyMs", latency);
            info.put("cachedKeys", keys != null ? keys.size() : 0);
        } catch (Exception e) {
            info.put("status", "DOWN");
            info.put("error", e.getMessage());
        }
        return info;
    }

    public Map<String, Object> getUserStats() {
        return Map.of(
                "totalUsers", userRepository.count(),
                "salersCount", userRepository.countByRole(Role.SALER),
                "buyersCount", userRepository.countByRole(Role.BUYER)
        );
    }
}
