package com.ngocstore.auth.init;

import com.ngocstore.auth.entity.Role;
import com.ngocstore.auth.entity.User;
import com.ngocstore.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return;
        log.info("[AUTH-MS] Seeding default demo accounts (admin, saler1, saler2, buyer1)...");

        userRepository.save(User.builder()
                .username("admin").password(passwordEncoder.encode("123456"))
                .fullName("Quản Trị Viên Hệ Thống").email("admin@ngocstore.vn")
                .phone("0901234567").address("Hà Nội, Việt Nam").role(Role.ADMIN).active(true).build());

        userRepository.save(User.builder()
                .username("saler1").password(passwordEncoder.encode("123456"))
                .fullName("Trần Quý Bảo").email("saler1@ngocstore.vn").phone("0988776655")
                .address("79 Hàng Bạc, Hoàn Kiếm, Hà Nội").role(Role.SALER)
                .shopName("Ngọc Quý Bảo Các").bankName("MBBank (Ngân Hàng Quân Đội)").bankCode("MB")
                .bankAccountNo("0988776655").bankAccountName("TRAN QUY BAO").active(true).build());

        userRepository.save(User.builder()
                .username("saler2").password(passwordEncoder.encode("123456"))
                .fullName("Lê Hoàng Gia").email("saler2@ngocstore.vn").phone("0912334455")
                .address("126 Lê Lợi, Quận 1, TP. Hồ Chí Minh").role(Role.SALER)
                .shopName("Thế Giới Cẩm Thạch Hoàng Gia").bankName("Vietcombank (Ngoại Thương)").bankCode("VCB")
                .bankAccountNo("001100456789").bankAccountName("LE HOANG GIA").active(true).build());

        userRepository.save(User.builder()
                .username("buyer1").password(passwordEncoder.encode("123456"))
                .fullName("Nguyễn Minh Thư").email("buyer1@gmail.com").phone("0934567890")
                .address("45 Thảo Điền, TP. Thủ Đức, TP. HCM").role(Role.BUYER).active(true).build());
    }
}
