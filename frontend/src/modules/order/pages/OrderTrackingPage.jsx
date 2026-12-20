import React, { useState, useEffect } from 'react';
import {
  Search,
  Package,
  Clock,
  CheckCircle2,
  Truck,
  QrCode,
  MapPin,
  Store,
  AlertCircle,
  AlertTriangle,
  XCircle,
  UserCheck,
  ShieldCheck,
} from 'lucide-react';
import { orderApi } from '../api/orderApi';
import { useAuth } from '../../auth/context/AuthContext';
import { getBangleLabel } from '../../catalog/utils/bangleTypes';

const SHIPPING_LABELS = {
  PENDING: 'Chờ xác nhận',
  CONFIRMED: 'Đã xác nhận đơn',
  SHIPPING: 'Đang giao hàng',
  DELIVERED: 'Đã giao thành công',
  CANCELLED: 'Đã hủy',
};

export default function OrderTrackingPage({ onOpenQrModal, refreshTick = 0 }) {
  const { user } = useAuth();
  const [phone, setPhone] = useState('');
  const [orderCode, setOrderCode] = useState('');
  const [orders, setOrders] = useState([]);
  const [myOrders, setMyOrders] = useState([]);
  const [activeTab, setActiveTab] = useState(user ? 'my' : 'lookup');
  const [searched, setSearched] = useState(false);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (user) {
      setActiveTab((prev) => (prev === 'lookup' && searched ? 'lookup' : 'my'));
      setLoading(true);
      orderApi
        .getMyOrders()
        .then((res) => setMyOrders(res.data))
        .catch(console.error)
        .finally(() => setLoading(false));
    } else {
      setActiveTab('lookup');
      setMyOrders([]);
    }
  }, [user, refreshTick]);

  useEffect(() => {
    if (refreshTick > 0 && searched && (phone.trim() || orderCode.trim())) {
      const params = new URLSearchParams();
      if (phone.trim()) params.append('phone', phone.trim());
      if (orderCode.trim()) params.append('orderCode', orderCode.trim());
      orderApi
        .trackOrders(params.toString())
        .then((res) => setOrders(res.data))
        .catch(() => {});
    }
  }, [refreshTick]);

  const formatPrice = (val) =>
    new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val || 0);

  const handleSearch = async (e) => {
    e.preventDefault();
    if (!phone.trim() && !orderCode.trim()) return;
    setLoading(true);
    setSearched(true);
    try {
      const params = new URLSearchParams();
      if (phone.trim()) params.append('phone', phone.trim());
      if (orderCode.trim()) params.append('orderCode', orderCode.trim());
      const res = await orderApi.trackOrders(params.toString());
      setOrders(res.data);
    } catch {
      setOrders([]);
    } finally {
      setLoading(false);
    }
  };

  const renderPaymentBadge = (ord) => {
    if (ord.paymentStatus === 'PAID') {
      return (
        <span className="inline-flex items-center space-x-1 px-3 py-1 rounded-full text-xs font-semibold bg-[#EEF5F1] text-[#0F3D2E] border border-[#C6DDD0]">
          <CheckCircle2 className="w-3.5 h-3.5" />
          <span>Đã Thanh Toán Đủ</span>
        </span>
      );
    }
    if (ord.paymentStatus === 'PARTIAL') {
      return (
        <span className="inline-flex items-center space-x-1 px-3 py-1 rounded-full text-xs font-semibold bg-[#EFF3F8] text-[#284B6E] border border-[#CBD8E6]">
          <AlertTriangle className="w-3.5 h-3.5" />
          <span>Đã nhận {formatPrice(ord.paidAmount)} (thiếu {formatPrice(ord.remainingAmount)})</span>
        </span>
      );
    }
    if (ord.paymentStatus === 'EXPIRED' || ord.paymentStatus === 'CANCELLED') {
      return (
        <span className="inline-flex items-center space-x-1 px-3 py-1 rounded-full text-xs font-semibold bg-red-50 text-red-700 border border-red-200">
          <XCircle className="w-3.5 h-3.5" />
          <span>{ord.paymentStatus === 'EXPIRED' ? 'Hết Hạn Giữ Chỗ' : 'Đã Hủy'}</span>
        </span>
      );
    }
    return (
      <span className="inline-flex items-center space-x-1 px-3 py-1 rounded-full text-xs font-semibold bg-[#FBF4E4] text-[#8C621D] border border-[#E5D2AE]">
        <Clock className="w-3.5 h-3.5" />
        <span>Chờ Quét VietQR</span>
      </span>
    );
  };

  const renderOrderCard = (ord) => (
    <div key={ord.id} className="bg-white border border-[#EAE3D5] rounded-2xl p-5 sm:p-6 space-y-5 shadow-xs">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-[#F1ECE2]">
        <div>
          <div className="flex items-center space-x-2">
            <span className="text-xs text-[#8A8F8B]">Mã đơn:</span>
            <span className="font-mono font-bold text-[#0F3D2E] text-base">{ord.orderCode}</span>
          </div>
          <p className="text-xs text-[#8A8F8B] mt-0.5">
            Đặt lúc: {new Date(ord.createdAt).toLocaleString('vi-VN')}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {renderPaymentBadge(ord)}
          <span className="inline-flex items-center space-x-1 px-3 py-1 rounded-full text-xs font-medium bg-[#F4F0E8] text-[#3A423D] border border-[#E5DEC9]">
            <Truck className="w-3.5 h-3.5 text-[#0F3D2E]" />
            <span>{SHIPPING_LABELS[ord.shippingStatus] || ord.shippingStatus}</span>
          </span>
        </div>
      </div>

      {(ord.shippingCarrier || ord.trackingNumber) && (
        <div className="p-3 rounded-xl bg-[#EEF5F1] border border-[#CFE2D7] text-xs flex flex-wrap items-center justify-between gap-2">
          <span className="text-[#0F3D2E] font-medium flex items-center space-x-1.5">
            <Truck className="w-4 h-4" />
            <span>
              Đơn vị vận chuyển: <strong>{ord.shippingCarrier || 'Chuyển phát nhanh bảo hiểm'}</strong>
            </span>
          </span>
          {ord.trackingNumber && (
            <span className="font-mono font-bold text-[#0F3D2E]">
              Mã vận đơn: {ord.trackingNumber}
            </span>
          )}
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
        <div className="space-y-1">
          <p className="text-[10px] uppercase tracking-wider text-[#8A8F8B] font-semibold">
            Thông tin nhận hàng
          </p>
          <p className="font-semibold text-[#1A1E1C]">
            {ord.customerName} · {ord.customerPhone}
          </p>
          <p className="text-[#5C645E] flex items-start space-x-1.5">
            <MapPin className="w-3.5 h-3.5 text-[#0F3D2E] shrink-0 mt-0.5" />
            <span>{ord.customerAddress}</span>
          </p>
          {ord.addressMasked && (
            <p className="text-[10px] text-[#0F3D2E] flex items-center space-x-1 pt-0.5">
              <ShieldCheck className="w-3 h-3" />
              <span>Địa chỉ chi tiết được ẩn để bảo mật — nhập Mã đơn để xem đầy đủ.</span>
            </p>
          )}
        </div>

        <div className="space-y-1">
          <p className="text-[10px] uppercase tracking-wider text-[#8A8F8B] font-semibold">
            Cửa hàng cung cấp (Saler)
          </p>
          <p className="font-semibold text-[#0F3D2E] flex items-center space-x-1.5">
            <Store className="w-3.5 h-3.5 text-[#9A702C]" />
            <span>{ord.shopName || ord.salerName}</span>
          </p>
          <p className="text-[#5C645E]">
            {ord.bankName} · <span className="font-mono">{ord.bankAccountNo}</span>
          </p>
        </div>
      </div>

      <div className="space-y-2 pt-3 border-t border-[#F1ECE2]">
        <span className="text-[10px] uppercase tracking-wider font-semibold text-[#8A8F8B]">
          Tác phẩm trong đơn
        </span>
        {ord.items?.map((it) => {
          const bLabel = getBangleLabel(it.bangleType);
          return (
            <div key={it.id} className="flex items-center justify-between text-xs py-1.5">
              <div className="flex items-center space-x-3">
                {it.productImage && (
                  <img
                    src={it.productImage}
                    alt=""
                    className="w-11 h-11 rounded-xl object-cover border border-[#EAE3D5]"
                  />
                )}
                <div>
                  <p className="font-medium text-[#1A1E1C]">{it.productName}</p>
                  <p className="text-[11px] text-[#7B827D]">
                    {bLabel ? `${bLabel} · ` : ''}
                    {it.wristSize ? `Ni ${it.wristSize.replace(/^Ni\s*/i, '')} · ` : ''}SL: {it.quantity}
                  </p>
                </div>
              </div>
              <span className="font-semibold text-[#0F3D2E]">{formatPrice(it.totalPrice)}</span>
            </div>
          );
        })}
      </div>

      <div className="pt-3 border-t border-[#F1ECE2] flex flex-col sm:flex-row items-center justify-between gap-3">
        <div className="flex items-baseline space-x-2">
          <span className="text-xs text-[#6B726D]">Tổng đơn hàng:</span>
          <span className="text-lg font-semibold text-[#0F3D2E]">
            {formatPrice(ord.totalAmount)}
          </span>
        </div>

        {(ord.paymentStatus === 'PENDING' || ord.paymentStatus === 'PARTIAL') && (
          <button
            onClick={() => onOpenQrModal([ord])}
            className="px-5 py-2.5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-white text-xs font-semibold flex items-center space-x-1.5 transition-colors"
          >
            <QrCode className="w-4 h-4" />
            <span>
              {ord.paymentStatus === 'PARTIAL' ? 'Mở QR Chuyển Nốt Phần Thiếu' : 'Mở Mã VietQR Thanh Toán'}
            </span>
          </button>
        )}
      </div>
    </div>
  );

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-8 pb-20">
      <div className="text-center space-y-2 max-w-xl mx-auto">
        <p className="text-[11px] uppercase tracking-[0.2em] text-[#9A702C] font-semibold">
          Tra Cứu Trực Tuyến
        </p>
        <h1 className="font-serif-luxury text-3xl sm:text-4xl font-medium text-[#1A1E1C]">
          Theo Dõi Tiến Độ Đơn Hàng
        </h1>
        <p className="text-xs sm:text-sm text-[#6B726D]">
          Hội viên xem tự động đơn đã đặt; khách vãng lai tra cứu ngay qua SĐT hoặc Mã đơn hàng.
        </p>
      </div>

      {user && (
        <div className="flex items-center justify-center space-x-2">
          <button
            onClick={() => setActiveTab('my')}
            className={`px-4 py-2 rounded-full text-xs font-semibold flex items-center space-x-1.5 transition-colors ${
              activeTab === 'my'
                ? 'bg-[#0F3D2E] text-white'
                : 'bg-white border border-[#DED6C7] text-[#5C645E]'
            }`}
          >
            <UserCheck className="w-3.5 h-3.5" />
            <span>Đơn Hàng Của Tôi ({myOrders.length})</span>
          </button>
          <button
            onClick={() => setActiveTab('lookup')}
            className={`px-4 py-2 rounded-full text-xs font-semibold flex items-center space-x-1.5 transition-colors ${
              activeTab === 'lookup'
                ? 'bg-[#0F3D2E] text-white'
                : 'bg-white border border-[#DED6C7] text-[#5C645E]'
            }`}
          >
            <Search className="w-3.5 h-3.5" />
            <span>Tra Cứu SĐT / Mã Đơn</span>
          </button>
        </div>
      )}

      {user && activeTab === 'my' && (
        <div className="space-y-5">
          {loading ? (
            <p className="py-12 text-center text-sm text-[#6B726D]">Đang tải đơn hàng...</p>
          ) : myOrders.length === 0 ? (
            <div className="text-center py-12 bg-white border border-[#EAE3D5] rounded-2xl p-8 space-y-2">
              <Package className="w-8 h-8 mx-auto text-[#9A702C] opacity-70" />
              <p className="text-sm font-medium text-[#1A1E1C]">Chưa có đơn hàng nào</p>
              <p className="text-xs text-[#6B726D]">
                Nếu bạn từng đặt trước khi đăng nhập, hãy chuyển sang tab "Tra Cứu SĐT / Mã Đơn".
              </p>
            </div>
          ) : (
            myOrders.map(renderOrderCard)
          )}
        </div>
      )}

      {(!user || activeTab === 'lookup') && (
        <>
          <form
            onSubmit={handleSearch}
            className="bg-white border border-[#EAE3D5] p-6 rounded-3xl max-w-2xl mx-auto space-y-4 shadow-xs"
          >
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1.5">
                  Số Điện Thoại Nhận Hàng
                </label>
                <input
                  type="tel"
                  placeholder="0988776655"
                  value={phone}
                  onChange={(e) => setPhone(e.target.value)}
                  className="w-full px-4 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>
              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1.5">
                  Hoặc Mã Đơn Hàng (Xem Đầy Đủ)
                </label>
                <input
                  type="text"
                  placeholder="NGOC102938"
                  value={orderCode}
                  onChange={(e) => setOrderCode(e.target.value)}
                  className="w-full px-4 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C] font-mono"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full py-3 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-white font-semibold text-xs uppercase tracking-[0.12em] flex items-center justify-center space-x-2 transition-colors"
            >
              <Search className="w-4 h-4" />
              <span>{loading ? 'Đang tra cứu...' : 'Tra Cứu Đơn Hàng'}</span>
            </button>
          </form>

          {searched && (
            <div className="space-y-5">
              <h2 className="font-serif-luxury text-xl font-medium text-[#1A1E1C]">
                Kết Quả Tra Cứu{' '}
                <span className="text-sm font-sans text-[#6B726D]">({orders.length} đơn)</span>
              </h2>
              {orders.length === 0 ? (
                <div className="text-center py-12 bg-white border border-[#EAE3D5] rounded-2xl p-8 space-y-2">
                  <AlertCircle className="w-8 h-8 mx-auto text-[#9A702C]" />
                  <p className="text-sm font-medium text-[#1A1E1C]">Không tìm thấy đơn hàng khớp</p>
                  <p className="text-xs text-[#6B726D]">
                    Vui lòng kiểm tra lại số điện thoại hoặc mã đơn hàng.
                  </p>
                </div>
              ) : (
                <div className="space-y-5">{orders.map(renderOrderCard)}</div>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}
