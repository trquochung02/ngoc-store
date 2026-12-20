import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, Truck, RefreshCw, Award, Phone, Mail, MapPin } from 'lucide-react';

export default function Footer() {
  const navigate = useNavigate();

  return (
    <footer className="bg-[#11231C] text-[#D7D0C2] mt-16">
      {/* Minimal Heritage Guarantees Strip */}
      <div className="border-b border-white/10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-8">
          {[
            {
              icon: Award,
              title: '100% Ngọc Tự Nhiên Chuẩn A',
              desc: 'Cam kết hoàn trả gấp 10 lần nếu phát hiện xử lý màu hoặc ép keo.',
            },
            {
              icon: ShieldCheck,
              title: 'Chứng Thư Kiểm Định Độc Lập',
              desc: 'Mỗi tuyệt phẩm đều kèm chứng thư giám định VGC, PNJ Lab hoặc SJC.',
            },
            {
              icon: Truck,
              title: 'Giao Hàng Bảo Hiểm 100%',
              desc: 'Đóng hộp gỗ sơn mài cao cấp, giao đồng kiểm toàn quốc.',
            },
            {
              icon: RefreshCw,
              title: 'VietQR Đối Soát Tự Động',
              desc: 'Tiền chuyển thẳng tài khoản người bán, xác thực giao dịch tức thì.',
            },
          ].map(({ icon: Icon, title, desc }) => (
            <div key={title} className="flex items-start space-x-3.5">
              <div className="w-10 h-10 rounded-full border border-[#C49A4B]/40 flex items-center justify-center text-[#D8B46A] shrink-0">
                <Icon className="w-4 h-4 stroke-[1.75]" />
              </div>
              <div>
                <h4 className="text-xs uppercase tracking-[0.1em] font-semibold text-[#FAF8F4]">
                  {title}
                </h4>
                <p className="text-xs text-[#A8B0A9] mt-1 leading-relaxed">{desc}</p>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Main Footer Columns */}
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 grid grid-cols-1 md:grid-cols-4 gap-10">
        <div className="space-y-3">
          <div>
            <span className="font-serif-luxury text-xl font-semibold tracking-[0.14em] text-[#FAF8F4] block">
              BẢO CÁC
            </span>
            <span className="text-[10px] uppercase tracking-[0.22em] text-[#C49A4B]">
              Maison de Jade
            </span>
          </div>
          <p className="text-xs leading-relaxed text-[#A8B0A9]">
            Không gian tuyển chọn Ngọc Phỉ Thúy Myanmar loại A, Ngọc Bích Hòa Điền và các dáng vòng
            kinh điển dành cho người yêu ngọc tinh tuyển.
          </p>
        </div>

        <div>
          <h4 className="text-[11px] uppercase tracking-[0.16em] font-semibold text-[#FAF8F4] mb-4">
            Dáng Vòng Kinh Điển
          </h4>
          <ul className="space-y-2.5 text-xs text-[#A8B0A9]">
            <li onClick={() => navigate('/collection')} className="hover:text-[#D8B46A] cursor-pointer transition-colors">
              Vòng Ngọc Bản Hẹ Thanh Mảnh
            </li>
            <li onClick={() => navigate('/collection')} className="hover:text-[#D8B46A] cursor-pointer transition-colors">
              Vòng Ngọc Bản Đũa Cổ Điển
            </li>
            <li onClick={() => navigate('/collection')} className="hover:text-[#D8B46A] cursor-pointer transition-colors">
              Vòng Ngọc Bản Quý Phi Ovan
            </li>
            <li onClick={() => navigate('/collection')} className="hover:text-[#D8B46A] cursor-pointer transition-colors">
              Chột Vòng & Lõi Ngọc Rút Tâm
            </li>
          </ul>
        </div>

        <div>
          <h4 className="text-[11px] uppercase tracking-[0.16em] font-semibold text-[#FAF8F4] mb-4">
            Dịch Vụ Khách Hàng
          </h4>
          <ul className="space-y-2.5 text-xs text-[#A8B0A9]">
            <li onClick={() => navigate('/tracking')} className="hover:text-[#D8B46A] cursor-pointer transition-colors">
              Tra Cứu Tiến Độ Đơn Hàng
            </li>
            <li onClick={() => navigate('/register')} className="hover:text-[#D8B46A] cursor-pointer transition-colors">
              Đăng Ký Trở Thành Saler Đối Tác
            </li>
            <li onClick={() => navigate('/login')} className="hover:text-[#D8B46A] cursor-pointer transition-colors">
              Đăng Nhập Cửa Hàng / Hội Viên
            </li>
          </ul>
        </div>

        <div>
          <h4 className="text-[11px] uppercase tracking-[0.16em] font-semibold text-[#FAF8F4] mb-4">
            Showroom & Liên Hệ
          </h4>
          <ul className="space-y-3 text-xs text-[#A8B0A9]">
            <li className="flex items-start space-x-2.5">
              <MapPin className="w-4 h-4 text-[#C49A4B] shrink-0 mt-0.5" />
              <span>79 Hàng Bạc, Hoàn Kiếm, Hà Nội</span>
            </li>
            <li className="flex items-center space-x-2.5">
              <Phone className="w-4 h-4 text-[#C49A4B] shrink-0" />
              <span>0988.776.655 / 0901.234.567</span>
            </li>
            <li className="flex items-center space-x-2.5">
              <Mail className="w-4 h-4 text-[#C49A4B] shrink-0" />
              <span>concierge@baocacngocquy.vn</span>
            </li>
          </ul>
        </div>
      </div>

      <div className="border-t border-white/10 py-6 text-center text-[11px] text-[#838C85]">
        © 2026 Bảo Các Ngọc Quý — Maison de Jade. Bảo lưu mọi quyền.
      </div>
    </footer>
  );
}
