package com.ngocstore.catalog.init;

import com.ngocstore.catalog.entity.Category;
import com.ngocstore.catalog.entity.Product;
import com.ngocstore.catalog.entity.ProductImage;
import com.ngocstore.catalog.repository.CategoryRepository;
import com.ngocstore.catalog.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class CatalogDataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) return;
        log.info("[CATALOG-MS] Seeding categories and 6 signature jade pieces (Bản Hẹ, Bản Đũa, Bản Quý Phi, Bản Tròn, Chột Vòng)...");

        Category cat1 = categoryRepository.save(Category.builder()
                .name("Ngọc Phỉ Thúy (Jadeite)")
                .description("Ngọc Phỉ Thúy chuẩn chất tự nhiên Myanmar loại A, sắc ngọc lục bảo trong vắt.")
                .imageUrl("https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=600&q=80")
                .build());
        Category cat2 = categoryRepository.save(Category.builder()
                .name("Ngọc Bích (Nephrite)")
                .description("Ngọc Bích Hetian Hòa Điền Tân Cương & Canada cao cấp, mỡ cừu mịn bóng.")
                .imageUrl("https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=600&q=80")
                .build());
        Category cat3 = categoryRepository.save(Category.builder()
                .name("Vòng Tay Cẩm Thạch Theo Dáng Bản")
                .description("Đầy đủ dáng bản ngọc kinh điển: Bản Hẹ, Bản Đũa, Bản Quý Phi Ovan, Bản Tròn Cổ Điển.")
                .imageUrl("https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=600&q=80")
                .build());
        Category cat4 = categoryRepository.save(Category.builder()
                .name("Chột Vòng & Phôi Tiện Ngọc")
                .description("Lõi ngọc tiện từ tâm vòng cẩm thạch, tụ tinh hoa ngọc già.")
                .imageUrl("https://images.unsplash.com/photo-1599643477877-530eb83abc8e?auto=format&fit=crop&w=600&q=80")
                .build());
        categoryRepository.save(Category.builder()
                .name("Hồng Ngọc Ruby & Lam Ngọc Sapphire")
                .description("Đá quý tự nhiên facet lấp lánh cao cấp.")
                .imageUrl("https://images.unsplash.com/photo-1605100804763-247f67b3557e?auto=format&fit=crop&w=600&q=80")
                .build());

        // Saler 1 (ID=2 in auth-service): Ngọc Quý Bảo Các
        seed(2L, "Trần Quý Bảo", "0988776655", "79 Hàng Bạc, Hoàn Kiếm, Hà Nội", "Ngọc Quý Bảo Các", cat3,
                "Vòng Ngọc Phỉ Thúy Bản Hẹ Sơn Thủy Myanmar Chuẩn A",
                "Dáng Bản Hẹ kinh điển (lòng trong phẳng êm tay, mặt ngoài hơi vồng cung thanh thoát). Thớ ngọc mịn màng, hoa văn sơn thủy xanh lý hữu tình.",
                new BigDecimal("28500000"), 2, "Phỉ Thúy Tự Nhiên Loại A", "BAN_HE", "54mm", "Kachin, Myanmar",
                "Lục Sơn Thủy / Lam Lý", "Ni 54mm x Bản Rộng 14.5mm x Dày 7.8mm", "58.6 gram", "Chứng thư VGC số 2024-8899", true,
                List.of("https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80"));

        seed(2L, "Trần Quý Bảo", "0988776655", "79 Hàng Bạc, Hoàn Kiếm, Hà Nội", "Ngọc Quý Bảo Các", cat3,
                "Vòng Cẩm Thạch Xanh Lý Dáng Bản Đũa Thanh Mảnh",
                "Dáng Bản Đũa tròn đều hình trụ tròn (8.5mm), trẻ trung, thanh mảnh, nước ngọc xanh lý thấu quang 90%.",
                new BigDecimal("18200000"), 3, "Phỉ Thúy Tự Nhiên Loại A", "BAN_DUA", "52mm", "Myanmar",
                "Xanh Lý Thấu Quang", "Ni 52mm x Thân Tròn 8.5mm", "38.2 gram", "Giám định PNJ Lab #88123", true,
                List.of("https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80"));

        // Saler 2 (ID=3 in auth-service): Thế Giới Cẩm Thạch Hoàng Gia
        seed(3L, "Lê Hoàng Gia", "0912334455", "126 Lê Lợi, Quận 1, TP. Hồ Chí Minh", "Thế Giới Cẩm Thạch Hoàng Gia", cat3,
                "Vòng Ngọc Phỉ Thúy Dáng Bản Quý Phi Ovan Hoàng Gia",
                "Dáng Bản Quý Phi hình ovan phỏng theo ni tay mỹ nhân Dương Quý Phi thời Đường, ôm trọn cổ tay.",
                new BigDecimal("35000000"), 1, "Imperial Jadeite A", "BAN_QUY_PHI", "53x48mm", "Myanmar",
                "Lục Bảo Đế Vương Điểm Bạch Ngọc", "Ni Quý Phi 53mm x 48mm, Bản 13mm", "52.4 gram", "Chứng thư SJC Quốc Tế", true,
                List.of("https://images.unsplash.com/photo-1605100804763-247f67b3557e?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80"));

        seed(3L, "Lê Hoàng Gia", "0912334455", "126 Lê Lợi, Quận 1, TP. Hồ Chí Minh", "Thế Giới Cẩm Thạch Hoàng Gia", cat2,
                "Vòng Ngọc Bích Hòa Điền Dáng Bản Tròn Truyền Thống",
                "Vòng ngọc bích Hòa Điền Hetian Tân Cương dáng bản tròn lu đầy đặn, mỡ cừu mịn bóng.",
                new BigDecimal("21000000"), 4, "Ngọc Bích Hòa Điền Nephrite", "BAN_TRON", "56mm", "Tân Cương",
                "Xanh Rau Muống Thẫm Đều Màu", "Ni 56mm x Thân 11mm", "62 gram", "Chứng thư Giám định DOJI LAB", false,
                List.of("https://images.unsplash.com/photo-1599643477877-530eb83abc8e?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80"));

        seed(2L, "Trần Quý Bảo", "0988776655", "79 Hàng Bạc, Hoàn Kiếm, Hà Nội", "Ngọc Quý Bảo Các", cat4,
                "Chột Vòng Cẩm Thạch Phỉ Thúy Rút Lõi - Tụ Ngọc Sơn Thủy Khắc Phật",
                "Phần Chột Ngọc rút lõi từ tâm vòng phỉ thúy, chất ngọc đặc quánh già nước.",
                new BigDecimal("15500000"), 2, "Chột Phỉ Thúy Tự Nhiên Loại A", "CHOT_VONG", "Khối Tròn Đường Kính 54mm", "Myanmar",
                "Sơn Thủy Điểm Mộc Lan", "Đường kính 54mm x Dày 20mm", "118 gram", "Giấy giám định VGC", true,
                List.of("https://images.unsplash.com/photo-1515562141207-7a88fb7ce338?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1599643478518-a784e5dc4c8f?auto=format&fit=crop&w=800&q=80"));

        seed(3L, "Lê Hoàng Gia", "0912334455", "126 Lê Lợi, Quận 1, TP. Hồ Chí Minh", "Thế Giới Cẩm Thạch Hoàng Gia", cat4,
                "Chột Lõi Tiện Vòng Ngọc Bích Hòa Điền Điêu Khắc Tỳ Hưu Chiêu Tài",
                "Chột ngọc Hòa Điền Tân Cương chạm khắc nổi Tỳ Hưu phong thủy chiêu tài.",
                new BigDecimal("13800000"), 3, "Chột Ngọc Bích Hòa Điền", "CHOT_VONG", "Đường Kính 52mm", "Hòa Điền, Tân Cương",
                "Xanh Bích Tinh Thuần", "Đường kính 52mm x Dày 18mm", "95 gram", "Chứng thư PNJ Lab", true,
                List.of("https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?auto=format&fit=crop&w=800&q=80",
                        "https://images.unsplash.com/photo-1599643477877-530eb83abc8e?auto=format&fit=crop&w=800&q=80"));
    }

    private void seed(Long salerId, String salerName, String phone, String address, String shopName, Category cat,
                      String name, String desc, BigDecimal price, int stock, String gemType, String bangleType,
                      String wristSize, String origin, String color, String dims, String weight, String cert,
                      boolean featured, List<String> urls) {
        Product p = Product.builder()
                .salerId(salerId).salerName(salerName).salerPhone(phone).salerAddress(address).shopName(shopName)
                .category(cat).name(name).description(desc).price(price).stock(stock).gemType(gemType)
                .bangleType(bangleType).wristSize(wristSize).origin(origin).color(color).dimensions(dims)
                .weight(weight).certification(cert).featured(featured).status("ACTIVE").images(new ArrayList<>())
                .build();
        boolean first = true;
        for (String u : urls) {
            p.getImages().add(ProductImage.builder().product(p).imageUrl(u).isPrimary(first).build());
            first = false;
        }
        productRepository.save(p);
    }
}
