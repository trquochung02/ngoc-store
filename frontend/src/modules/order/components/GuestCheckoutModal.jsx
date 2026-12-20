import React, { useState, useEffect, useMemo } from 'react';
import { useAuth } from '../../auth/context/AuthContext';
import {
  X,
  UserCheck,
  UserPlus,
  LogIn,
  ShoppingBag,
  Phone,
  MapPin,
  User,
  FileText,
  ArrowRight,
  ShieldAlert,
  Split,
} from 'lucide-react';
import { orderApi } from '../api/orderApi';
import { getBangleLabel } from '../../catalog/utils/bangleTypes';

export default function GuestCheckoutModal({
  isOpen,
  onClose,
  items,
  onOrderCreated,
  onNavigateAuth,
}) {
  const { user } = useAuth();
  const [step, setStep] = useState('prompt');

  const [customerName, setCustomerName] = useState('');
  const [customerPhone, setCustomerPhone] = useState('');
  const [customerAddress, setCustomerAddress] = useState('');
  const [customerNote, setCustomerNote] = useState('');
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  useEffect(() => {
    if (!isOpen) return;
    setErrorMsg('');
    if (user) {
      setCustomerName(user.fullName || user.username || '');
      setCustomerPhone(user.phone || '');
      setCustomerAddress(user.address || '');
      setStep('form');
    } else {
      setStep('prompt');
    }
  }, [user, isOpen]);

  const distinctShops = useMemo(() => {
    if (!items) return [];
    const map = new Map();
    items.forEach((it) => {
      const key = it.product.salerId || it.product.shopName || 'default';
      if (!map.has(key)) {
        map.set(key, it.product.shopName || it.product.salerName || 'Cửa hàng');
      }
    });
    return Array.from(map.values());
  }, [items]);

  if (!isOpen || !items || items.length === 0) return null;

  const totalAmount = items.reduce(
    (sum, it) => sum + Number(it.product.price) * it.quantity,
    0
  );

  const formatPrice = (val) => {
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val);
  };

  const handleSubmitOrder = async (e) => {
    e.preventDefault();
    setErrorMsg('');

    if (!customerName.trim() || !customerPhone.trim() || !customerAddress.trim()) {
      setErrorMsg('Vui lòng điền đầy đủ Họ tên, Số điện thoại và Địa chỉ nhận hàng.');
      return;
    }

    const cleanedPhone = customerPhone.replace(/[\s.\-()]/g, '');
    if (!/^(\+84|84|0)[0-9]{8,10}$/.test(cleanedPhone)) {
      setErrorMsg('Số điện thoại không hợp lệ (ví dụ: 0988776655 hoặc +84988776655).');
      return;
    }

    setLoading(true);
    try {
      const payload = {
        items: items.map((it) => ({
          productId: it.product.id,
          quantity: it.quantity,
        })),
        customerName: customerName.trim(),
        customerPhone: customerPhone.trim(),
        customerAddress: customerAddress.trim(),
        customerNote: customerNote.trim(),
        buyerId: user ? user.id : null,
      };

      const res = await orderApi.checkout(payload);
      const createdOrders = res.data?.orders || [res.data];
      onOrderCreated(createdOrders);
      onClose();
    } catch (err) {
      setErrorMsg(
        err.response?.data?.message || 'Có lỗi xảy ra khi tạo đơn hàng. Vui lòng thử lại!'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#11231C]/60 backdrop-blur-xs">
      <div className="relative w-full max-w-xl bg-[#FAF8F4] border border-[#E5DEC9] rounded-3xl shadow-2xl overflow-hidden flex flex-col max-h-[92vh]">
        {/* Header */}
        <div className="p-5 px-6 border-b border-[#E5DEC9] flex items-center justify-between bg-white">
          <div className="flex items-center space-x-3">
            <div className="w-9 h-9 rounded-full bg-[#EEF5F1] text-[#0F3D2E] flex items-center justify-center">
              <ShoppingBag className="w-4 h-4" />
            </div>
            <div>
              <h3 className="font-serif-luxury text-lg font-medium text-[#1A1E1C]">
                {step === 'prompt' ? 'Xác Nhận Đặt Thỉnh Ngọc' : 'Thông Tin Giao Nhận'}
              </h3>
              <p className="text-xs text-[#6B726D]">
                Tổng giá trị:{' '}
                <span className="font-semibold text-[#0F3D2E]">{formatPrice(totalAmount)}</span>
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-1.5 rounded-full text-[#6B726D] hover:text-[#1A1E1C] hover:bg-[#F4F0E8]"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-6 overflow-y-auto space-y-5 flex-1">
          {step === 'prompt' && (
            <div className="space-y-5">
              <div className="text-center space-y-2">
                <p className="text-[11px] uppercase tracking-[0.18em] text-[#9A702C] font-semibold">
                  Trải Nghiệm Nhanh Chóng
                </p>
                <h4 className="font-serif-luxury text-2xl font-medium text-[#1A1E1C]">
                  Quý khách chưa đăng nhập
                </h4>
                <p className="text-xs sm:text-sm text-[#5C645E] max-w-md mx-auto leading-relaxed">
                  Bạn có thể đặt mua tức thì không cần tạo tài khoản chỉ với Tên, Số điện thoại và
                  Địa chỉ giao hàng.
                </p>
              </div>

              <div className="space-y-3 pt-1">
                <button
                  onClick={() => setStep('form')}
                  className="w-full p-4 rounded-2xl bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] text-left transition-colors flex items-center justify-between shadow-sm"
                >
                  <div className="flex items-center space-x-3.5">
                    <div className="w-10 h-10 rounded-full bg-white/15 flex items-center justify-center shrink-0">
                      <UserCheck className="w-5 h-5" />
                    </div>
                    <div>
                      <h5 className="font-semibold text-sm flex items-center space-x-2">
                        <span>Mua Nhanh Không Cần Tài Khoản</span>
                        <span className="px-2 py-0.5 rounded-full text-[10px] bg-[#C49A4B] text-[#11231C] font-semibold">
                          Khuyên dùng
                        </span>
                      </h5>
                      <p className="text-xs text-[#D3DCD7] mt-0.5">
                        Nhập Tên, SĐT & Địa chỉ — nhận mã VietQR ngay lập tức.
                      </p>
                    </div>
                  </div>
                  <ArrowRight className="w-4 h-4 shrink-0" />
                </button>

                <button
                  onClick={() => {
                    onClose();
                    onNavigateAuth('/register');
                  }}
                  className="w-full p-4 rounded-2xl bg-white border border-[#E5DEC9] hover:border-[#0F3D2E] text-left transition-colors flex items-center justify-between"
                >
                  <div className="flex items-center space-x-3.5">
                    <div className="w-10 h-10 rounded-full bg-[#F4F0E8] text-[#0F3D2E] flex items-center justify-center shrink-0">
                      <UserPlus className="w-5 h-5" />
                    </div>
                    <div>
                      <h5 className="font-semibold text-[#1A1E1C] text-sm">Đăng Ký Tài Khoản Mới</h5>
                      <p className="text-xs text-[#6B726D] mt-0.5">
                        Lưu tự động lịch sử đơn hàng & ưu đãi hội viên.
                      </p>
                    </div>
                  </div>
                  <ArrowRight className="w-4 h-4 text-[#8A8F8B]" />
                </button>

                <button
                  onClick={() => {
                    onClose();
                    onNavigateAuth('/login');
                  }}
                  className="w-full py-2.5 text-center text-xs font-medium text-[#0F3D2E] hover:underline flex items-center justify-center space-x-1.5"
                >
                  <LogIn className="w-3.5 h-3.5" />
                  <span>Đã có tài khoản? Đăng nhập ngay</span>
                </button>
              </div>
            </div>
          )}

          {step === 'form' && (
            <form onSubmit={handleSubmitOrder} className="space-y-4">
              {!user && (
                <div className="p-3 rounded-xl bg-[#F4F0E8] border border-[#E5DEC9] flex items-center justify-between text-xs text-[#5C645E]">
                  <span>
                    Đặt hàng dưới danh nghĩa <strong className="text-[#0F3D2E]">Khách vãng lai</strong>
                  </span>
                  <button
                    type="button"
                    onClick={() => setStep('prompt')}
                    className="text-[#9A702C] hover:underline font-medium"
                  >
                    Đổi lựa chọn
                  </button>
                </div>
              )}

              {distinctShops.length > 1 && (
                <div className="p-3 rounded-xl bg-[#FBF4E4] border border-[#E5D2AE] text-xs text-[#7A5416] flex items-start space-x-2">
                  <Split className="w-4 h-4 text-[#9A702C] shrink-0 mt-0.5" />
                  <span>
                    Đơn có sản phẩm từ <strong>{distinctShops.length} cửa hàng</strong> (
                    {distinctShops.join(', ')}). Hệ thống sẽ tạo {distinctShops.length} mã VietQR
                    riêng cho từng Saler.
                  </span>
                </div>
              )}

              {errorMsg && (
                <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs flex items-center space-x-2">
                  <ShieldAlert className="w-4 h-4 shrink-0" />
                  <span>{errorMsg}</span>
                </div>
              )}

              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                  <User className="w-3.5 h-3.5 text-[#0F3D2E]" />
                  <span>Họ và Tên Người Nhận *</span>
                </label>
                <input
                  type="text"
                  required
                  placeholder="Nguyễn Minh Thư"
                  value={customerName}
                  onChange={(e) => setCustomerName(e.target.value)}
                  className="w-full px-4 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                  <Phone className="w-3.5 h-3.5 text-[#0F3D2E]" />
                  <span>Số Điện Thoại Nhận Hàng *</span>
                </label>
                <input
                  type="tel"
                  required
                  placeholder="0988776655"
                  value={customerPhone}
                  onChange={(e) => setCustomerPhone(e.target.value)}
                  className="w-full px-4 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                  <MapPin className="w-3.5 h-3.5 text-[#0F3D2E]" />
                  <span>Địa Chỉ Giao Hàng Chi Tiết *</span>
                </label>
                <textarea
                  required
                  rows={2}
                  placeholder="Số nhà, tên đường, phường/xã, quận/huyện, tỉnh/thành phố..."
                  value={customerAddress}
                  onChange={(e) => setCustomerAddress(e.target.value)}
                  className="w-full px-4 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C] resize-none"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                  <FileText className="w-3.5 h-3.5 text-[#0F3D2E]" />
                  <span>Ghi Chú (Tùy chọn)</span>
                </label>
                <input
                  type="text"
                  placeholder="Đo lại ni tay 54mm, giao giờ hành chính..."
                  value={customerNote}
                  onChange={(e) => setCustomerNote(e.target.value)}
                  className="w-full px-4 py-2 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <div className="p-4 rounded-2xl bg-white border border-[#EAE3D5] space-y-2.5">
                <span className="text-[10px] uppercase tracking-[0.15em] font-semibold text-[#8A8F8B] block">
                  Tác Phẩm Đang Đặt ({items.length})
                </span>
                <div className="max-h-36 overflow-y-auto space-y-2">
                  {items.map((it) => {
                    const bLabel = getBangleLabel(it.product.bangleType);
                    return (
                      <div
                        key={it.product.id}
                        className="flex items-center justify-between text-xs pb-2 border-b border-[#F3EFE7] last:border-0 last:pb-0"
                      >
                        <div className="min-w-0 mr-2">
                          <p className="font-medium text-[#1A1E1C] truncate">{it.product.name}</p>
                          <p className="text-[11px] text-[#7B827D]">
                            {bLabel ? `${bLabel} · ` : ''}
                            {it.product.wristSize ? `Ni ${it.product.wristSize.replace(/^Ni\s*/i, '')} · ` : ''}
                            <span className="text-[#9A702C]">{it.product.shopName || it.product.salerName}</span>
                          </p>
                        </div>
                        <div className="text-right shrink-0">
                          <span className="font-semibold text-[#0F3D2E] block">
                            {formatPrice(it.product.price * it.quantity)}
                          </span>
                          <span className="text-[10px] text-[#8A8F8B]">x{it.quantity}</span>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full py-3.5 px-5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] font-semibold text-xs uppercase tracking-[0.12em] flex items-center justify-center space-x-2 transition-colors disabled:opacity-50"
              >
                {loading ? (
                  <span>Đang giữ chỗ tồn kho & tạo mã VietQR...</span>
                ) : (
                  <>
                    <span>
                      {distinctShops.length > 1
                        ? `Tạo ${distinctShops.length} Đơn & Nhận Mã VietQR`
                        : 'Tạo Đơn & Nhận Mã Thanh Toán VietQR'}
                    </span>
                    <ArrowRight className="w-4 h-4" />
                  </>
                )}
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
