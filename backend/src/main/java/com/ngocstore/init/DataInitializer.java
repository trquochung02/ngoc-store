package com.ngocstore.init;

import com.ngocstore.entity.*;
import com.ngocstore.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) {
            log.info("Database already initialized with default data.");
            return;
        }

        log.info("Initializing gemstone store with demo users, categories, and jade bangle types (Bản Hẹ, Bản Đũa, Bản Quý Phi, Chột Vòng)...");

        // 1. Create Users
        User admin = User.builder()
                .username("admin")
                .password(passwordEncoder.encode("123456"))
                .fullName("Quản Trị Viên Hệ Thống")
                .email("admin@ngocstore.vn")
                .phone("0901234567")
                .address("Hà Nội, Việt Nam")
                .role(Role.ADMIN)
                .active(true)
                .build();
        userRepository.save(admin);

        User saler1 = User.builder()
                .username("saler1")
                .password(passwordEncoder.encode("123456"))
                .fullName("Trần Quý Bảo")
                .email("saler1@ngocstore.vn")
                .phone("0988776655")
                .address("79 Hàng Bạc, Hoàn Kiếm, Hà Nội")
                .role(Role.SALER)
                .shopName("Ngọc Quý Bảo Các")
                .bankName("MBBank (Ngân Hàng Quân Đội)")
                .bankCode("MB")
                .bankAccountNo("0988776655")
                .bankAccountName("TRAN QUY BAO")
                .active(true)
                .build();
        userRepository.save(saler1);

        User saler2 = User.builder()
                .username("saler2")
                .password(passwordEncoder.encode("123456"))
                .fullName("Lê Hoàng Gia")
                .email("saler2@ngocstore.vn")
                .phone("0912334455")
                .address("126 Lê Lợi, Quận 1, TP. Hồ Chí Minh")
                .role(Role.SALER)
                .shopName("Thế Giới Cẩm Thạch Hoàng Gia")
                .bankName("Vietcombank (Ngoại Thương)")
                .bankCode("VCB")
                .bankAccountNo("001100456789")
                .bankAccountName("LE HOANG GIA")
                .active(true)
                .build();
        userRepository.save(saler2);

        User buyer = User.builder()
                .username("buyer1")
                .password(passwordEncoder.encode("123456"))
                .fullName("Nguyễn Minh Thư")
                .email("buyer1@gmail.com")
                .phone("0934567890")
                .address("45 Thảo Điền, TP. Thủ Đức, TP. HCM")
                .role(Role.BUYER)
                .active(true)
                .build();
        userRepository.save(buyer);

        // 2. Categories
        Category cat1 = categoryRepository.save(Category.builder()
                .name("Ngọc Phỉ Thúy (Jadeite)")
                .description("Ngọc Phỉ Thúy chuẩn chất tự nhiên Myanmar (Miến Điện) loại A, sắc ngọc lục bảo trong vắt, nước ngọc già thượng phẩm.")
                .imageUrl("https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=600&q=80")
                .build());

        Category cat2 = categoryRepository.save(Category.builder()
                .name("Ngọc Bích (Nephrite)")
                .description("Ngọc Bích Hetian Hòa Điền Tân Cương & Ngọc Bích Canada cao cấp, sắc ngọc đầm ấm, mỡ cừu mịn bóng.")
                .imageUrl("https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=600&q=80")
                .build());

        Category cat3 = categoryRepository.save(Category.builder()
                .name("Vòng Tay Cẩm Thạch Theo Dáng Bản")
                .description("Đầy đủ các dáng bản ngọc kinh điển: Bản Hẹ, Bản Đũa, Bản Quý Phi Ovan, Bản Tròn Cổ Điển.")
                .imageUrl("https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=600&q=80")
                .build());

        Category cat4 = categoryRepository.save(Category.builder()
                .name("Chột Vòng & Phôi Tiện Ngọc")
                .description("Lõi ngọc tiện từ tâm vòng cẩm thạch, tụ tinh hoa ngọc già, phù hợp đúc tượng Phật hoặc chặn giấy phong thủy.")
                .imageUrl("https://images.unsplash.com/photo-1599643477877-530eb83abc8e?auto=format&fit=crop&w=600&q=80")
                .build());

        Category cat5 = categoryRepository.save(Category.builder()
                .name("Hồng Ngọc Ruby & Lam Ngọc Sapphire")
                .description("Đá quý tự nhiên facet lấp lánh cao cấp.")
                .imageUrl("https://images.unsplash.com/photo-1605100804763-247f67b3557e?auto=format&fit=crop&w=600&q=80")
                .build());

        // 3. Products with explicit BANGLE TYPES and SALER ATTRIBUTIONS:

        // 3.1 BẢN HẸ (Flat / D-Shape Bangle) - Saler 1 (Ngọc Quý Bảo Các)
        createSampleProduct(
                saler1, cat3,
                "Vòng Ngọc Phỉ Thúy Bản Hẹ Sơn Thủy Myanmar Chuẩn A",
                "Dáng Bản Hẹ kinh điển (lòng trong phẳng êm tay, mặt ngoài hơi vồng cung thanh thoát). Thớ ngọc mịn màng, hoa văn sơn thủy xanh lý hữu tình. Ôm sát cổ tay êm ái, mang lại vượng khí bình an và trường thọ.",
                new BigDecimal("28500000"),
                2, "Phỉ Thúy Tự Nhiên Loại A", "BAN_HE", "54mm",
                "Kachin, Myanmar", "Lục Sơn Thủy / Lam Lý",
                "Ni 54mm x Bản Rộng 14.5mm x Dày 7.8mm", "58.6 gram", "Chứng thư giám định VGC số 2024-8899", true,
                List.of(
                        "https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80"
                )
        );

        // 3.2 BẢN ĐŨA (Round / Pencil Bangle) - Saler 1 (Ngọc Quý Bảo Các)
        createSampleProduct(
                saler1, cat3,
                "Vòng Cẩm Thạch Xanh Lý Dáng Bản Đũa Thanh Mảnh",
                "Dáng Bản Đũa tròn đều từ trong ra ngoài hình trụ tròn (đường kính thân đũa 8.5mm). Dáng vòng trẻ trung, thanh mảnh, kiêu sa, dễ dàng phối cùng lắc tay vàng hoặc đồng hồ. Nước ngọc xanh lý thấu quang 90%.",
                new BigDecimal("18200000"),
                3, "Phỉ Thúy Tự Nhiên Loại A", "BAN_DUA", "52mm",
                "Myanmar", "Xanh Lý Thấu Quang",
                "Ni 52mm x Thân Tròn 8.5mm", "38.2 gram", "Giám định PNJ Lab #88123", true,
                List.of(
                        "https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80"
                )
        );

        // 3.3 BẢN QUÝ PHI (Oval / Guifei Bangle) - Saler 2 (Thế Giới Cẩm Thạch Hoàng Gia)
        createSampleProduct(
                saler2, cat3,
                "Vòng Ngọc Phỉ Thúy Dáng Bản Quý Phi Ovan Hoàng Gia",
                "Dáng Bản Quý Phi hình ovan (bầu dục) phỏng theo ni tay mỹ nhân Dương Quý Phi thời Đường. Thiết kế dẹt ovan ôm trọn đường cong cổ tay, không bị xoay lắc khi vận động. Chất ngọc già đanh, ánh thủy tinh lung linh.",
                new BigDecimal("35000000"),
                1, "Imperial Jadeite A", "BAN_QUY_PHI", "53x48mm",
                "Myanmar", "Lục Bảo Đế Vương Điểm Bạch Ngọc",
                "Ni Quý Phi 53mm x 48mm, Bản 13mm", "52.4 gram", "Chứng thư SJC Quốc Tế", true,
                List.of(
                        "https://images.unsplash.com/photo-1605100804763-247f67b3557e?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80"
                )
        );

        // 3.4 BẢN TRÒN CỔ ĐIỂN (Classic Round Bangle) - Saler 2 (Thế Giới Cẩm Thạch Hoàng Gia)
        createSampleProduct(
                saler2, cat2,
                "Vòng Ngọc Bích Hòa Điền Dáng Bản Tròn Truyền Thống",
                "Vòng ngọc bích Hòa Điền Hetian Tân Cương dáng bản tròn lu đầy đặn. Mỡ cừu mịn như sáp nến, chạm vào mát rượi thanh khiết. Mang lại cát tường và phong thái an nhiên vĩnh cửu.",
                new BigDecimal("21000000"),
                4, "Ngọc Bích Hòa Điền Nephrite", "BAN_TRON", "56mm",
                "Tân Cương", "Xanh Rau Muống Thẫm Đều Màu",
                "Ni 56mm x Thân 11mm", "62 gram", "Chứng thư Giám định DOJI LAB", false,
                List.of(
                        "https://images.unsplash.com/photo-1599643477877-530eb83abc8e?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80"
                )
        );

        // 3.5 CHỘT VÒNG / LÕI NGỌC TIỆN VÒNG (Jade Core / Bangle Center Core) - Saler 1 (Ngọc Quý Bảo Các)
        createSampleProduct(
                saler1, cat4,
                "Chột Vòng Cẩm Thạch Phỉ Thúy Rút Lõi - Tụ Ngọc Sơn Thủy Khắc Phật",
                "Phần Chột Ngọc (Lõi khối tròn đặc được rút ra từ tâm sau khi tiện chiếc vòng ngọc). Khối ngọc nguyên vẹn, chất ngọc đặc quánh già nước, hoa văn sơn thủy tụ ngọc cực đẹp. Gia chủ có thể thỉnh để bàn làm việc làm chặn giấy phong thủy, hoặc nghệ nhân Bảo Các hỗ trợ tạc mặt Phật Di Lặc / Quan Âm tùy duyên.",
                new BigDecimal("15500000"),
                2, "Chột Phỉ Thúy Tự Nhiên Loại A", "CHOT_VONG", "Khối Tròn Đường Kính 54mm",
                "Myanmar", "Sơn Thủy Điểm Mộc Lan",
                "Đường kính 54mm x Dày 20mm", "118 gram", "Giấy giám định VGC", true,
                List.of(
                        "https://images.unsplash.com/photo-1515562141207-7a88fb7ce338?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80"
                )
        );

        // 3.6 CHỘT VÒNG NGỌC BÍCH HÒA ĐIỀN (Nephrite Core) - Saler 2 (Thế Giới Cẩm Thạch Hoàng Gia)
        createSampleProduct(
                saler2, cat4,
                "Chột Lõi Tiện Vòng Ngọc Bích Hòa Điền Điêu Khắc Tỳ Hưu Chiêu Tài",
                "Chột ngọc Hòa Điền Tân Cương đã được chạm khắc nổi hình tượng Tỳ Hưu phong thủy ngậm ngọc tiền tài. Lõi thịt ngọc dẻo mịn không tì vết, độ hoàn thiện tinh xảo bậc nhất.",
                new BigDecimal("13800000"),
                3, "Chột Ngọc Bích Hòa Điền", "CHOT_VONG", "Đường Kính 52mm",
                "Hòa Điền, Tân Cương", "Xanh Bích Tinh Thuần",
                "Đường kính 52mm x Dày 18mm", "95 gram", "Chứng thư PNJ Lab", true,
                List.of(
                        "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1599643477877-530eb83abc8e?auto=format&fit=crop&w=800&q=80"
                )
        );

        log.info("Initialized default data successfully with full Bangle Types and Chột Ngọc!");
    }

    private void createSampleProduct(User saler, Category category, String name, String desc,
                                     BigDecimal price, int stock, String gemType, String bangleType,
                                     String wristSize, String origin, String color, String dimensions,
                                     String weight, String cert, boolean featured, List<String> imageUrls) {
        Product p = Product.builder()
                .saler(saler)
                .category(category)
                .name(name)
                .description(desc)
                .price(price)
                .stock(stock)
                .gemType(gemType)
                .bangleType(bangleType)
                .wristSize(wristSize)
                .origin(origin)
                .color(color)
                .dimensions(dimensions)
                .weight(weight)
                .certification(cert)
                .featured(featured)
                .status("ACTIVE")
                .images(new ArrayList<>())
                .build();

        boolean first = true;
        for (String url : imageUrls) {
            ProductImage pi = ProductImage.builder()
                    .product(p)
                    .imageUrl(url)
                    .isPrimary(first)
                    .build();
            p.getImages().add(pi);
            first = false;
        }

        productRepository.save(p);
    }
}
