import React, { useState, useEffect, useRef } from 'react';
import confetti from 'canvas-confetti';
import {
  X,
  Copy,
  Check,
  QrCode,
  Clock,
  ShieldCheck,
  CheckCircle2,
  Store,
  Zap,
  AlertTriangle,
  XCircle,
  Split,
} from 'lucide-react';
import { paymentApi } from '../api/paymentApi';
import { orderApi } from '../../order/api/orderApi';
import { getBangleLabel } from '../../catalog/utils/bangleTypes';

export default function VietQrPaymentModal({ isOpen, onClose, orders: initialOrders, onOrderUpdated }) {
  const [orderList, setOrderList] = useState([]);
  const [activeIndex, setActiveIndex] = useState(0);
  const [copiedField, setCopiedField] = useState(null);
  const [timeLeft, setTimeLeft] = useState(900);
  const [simulating, setSimulating] = useState(false);
  const [allowSimulate, setAllowSimulate] = useState(false);
  const celebratedRef = useRef(new Set());
  const pollTimerRef = useRef(null);

  useEffect(() => {
    paymentApi
      .getConfig()
      .then((res) => setAllowSimulate(Boolean(res.data?.allowSimulate)))
      .catch(() => setAllowSimulate(false));
  }, []);

  useEffect(() => {
    if (!isOpen) return;
    const normalized = Array.isArray(initialOrders)
      ? initialOrders.filter(Boolean)
      : initialOrders
        ? [initialOrders]
        : [];
    setOrderList(normalized);
    setActiveIndex(0);
    setCopiedField(null);
  }, [isOpen, initialOrders]);

  const activeOrder = orderList[activeIndex] || null;
  const status = activeOrder?.paymentStatus || 'PENDING';

  const computeRemainingSeconds = (ord) => {
    if (!ord) return 0;
    if (ord.expiresAt) {
      const diff = Math.floor((new Date(ord.expiresAt).getTime() - Date.now()) / 1000);
      return Math.max(0, diff);
    }
    return 900;
  };

  useEffect(() => {
    if (!isOpen || !activeOrder) return;
    setTimeLeft(computeRemainingSeconds(activeOrder));
    if (['PAID', 'EXPIRED', 'CANCELLED'].includes(activeOrder.paymentStatus)) return;
    const interval = setInterval(() => setTimeLeft(computeRemainingSeconds(activeOrder)), 1000);
    return () => clearInterval(interval);
  }, [isOpen, activeOrder?.orderCode, activeOrder?.expiresAt, activeOrder?.paymentStatus]);

  const playSuccessSound = () => {
    try {
      const AudioContext = window.AudioContext || window.webkitAudioContext;
      if (!AudioContext) return;
      const ctx = new AudioContext();
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(523.25, ctx.currentTime);
      osc.frequency.setValueAtTime(659.25, ctx.currentTime + 0.1);
      osc.frequency.setValueAtTime(783.99, ctx.currentTime + 0.2);
      osc.frequency.setValueAtTime(1046.5, ctx.currentTime + 0.3);
      gain.gain.setValueAtTime(0.12, ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.6);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start();
      osc.stop(ctx.currentTime + 0.6);
    } catch {
      // ignore autoplay block
    }
  };

  const triggerCelebration = (orderCode) => {
    if (celebratedRef.current.has(orderCode)) return;
    celebratedRef.current.add(orderCode);
    playSuccessSound();
    confetti({
      particleCount: 100,
      spread: 65,
      origin: { y: 0.6 },
      colors: ['#0F3D2E', '#C49A4B', '#FAF8F4', '#2E7D5B'],
    });
  };

  useEffect(() => {
    if (!isOpen || !activeOrder) return;
    if (['PAID', 'EXPIRED', 'CANCELLED'].includes(status)) return;

    const checkStatus = async () => {
      try {
        const res = await orderApi.getOrderStatus(activeOrder.orderCode);
        const fresh = res.data;
        if (!fresh) return;
        setOrderList((prev) => prev.map((o) => (o.orderCode === fresh.orderCode ? fresh : o)));
        if (fresh.paymentStatus === 'PAID') {
          triggerCelebration(fresh.orderCode);
          if (onOrderUpdated) onOrderUpdated(fresh);
        } else if (fresh.paymentStatus !== activeOrder.paymentStatus || fresh.paidAmount !== activeOrder.paidAmount) {
          if (onOrderUpdated) onOrderUpdated(fresh);
        }
      } catch (err) {
        console.error('Error polling order status', err);
      }
    };

    checkStatus();
    pollTimerRef.current = setInterval(checkStatus, 3000);
    return () => {
      if (pollTimerRef.current) clearInterval(pollTimerRef.current);
    };
  }, [isOpen, activeOrder?.orderCode, status]);

  if (!isOpen || !activeOrder) return null;

  const formatPrice = (val) =>
    new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val || 0);

  const formatTime = (secs) => {
    const m = Math.floor(secs / 60);
    const s = secs % 60;
    return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`;
  };

  const copyToClipboard = (text, fieldName) => {
    navigator.clipboard.writeText(text);
    setCopiedField(fieldName);
    setTimeout(() => setCopiedField(null), 2000);
  };

  const amountDue =
    activeOrder.remainingAmount != null && Number(activeOrder.remainingAmount) > 0
      ? Number(activeOrder.remainingAmount)
      : Number(activeOrder.totalAmount);

  const handleSimulatePayment = async (customAmount = null) => {
    setSimulating(true);
    try {
      const payAmount = customAmount != null ? customAmount : amountDue;
      await paymentApi.simulatePayment({
        orderCode: activeOrder.orderCode,
        amount: payAmount,
        senderBank: 'MBBank Dev Simulation',
      });
      const res = await orderApi.getOrderStatus(activeOrder.orderCode);
      const fresh = res.data;
      setOrderList((prev) => prev.map((o) => (o.orderCode === fresh.orderCode ? fresh : o)));
      if (fresh.paymentStatus === 'PAID') triggerCelebration(fresh.orderCode);
      if (onOrderUpdated) onOrderUpdated(fresh);
    } catch (err) {
      alert('Lỗi mô phỏng: ' + (err.response?.data?.message || err.message));
    } finally {
      setSimulating(false);
    }
  };

  const paidCount = orderList.filter((o) => o.paymentStatus === 'PAID').length;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#11231C]/65 backdrop-blur-xs">
      <div className="relative w-full max-w-2xl bg-[#FAF8F4] border border-[#E5DEC9] rounded-3xl shadow-2xl overflow-hidden flex flex-col max-h-[94vh]">
        {/* Header */}
        <div className="p-4 px-6 border-b border-[#E5DEC9] flex items-center justify-between bg-white">
          <div className="flex items-center space-x-3">
            <div className="w-9 h-9 rounded-full bg-[#EEF5F1] text-[#0F3D2E] flex items-center justify-center">
              <QrCode className="w-4 h-4" />
            </div>
            <div>
              <h3 className="font-serif-luxury text-lg font-medium text-[#1A1E1C]">
                {status === 'PAID'
                  ? 'Thanh Toán Thành Công'
                  : status === 'EXPIRED'
                    ? 'Hết Hạn Giữ Chỗ'
                    : status === 'PARTIAL'
                      ? 'Đã Nhận Một Phần Tiền'
                      : 'Thanh Toán VietQR Trực Tiếp'}
              </h3>
              <p className="text-xs text-[#6B726D]">
                Mã đơn: <strong className="font-mono text-[#0F3D2E]">{activeOrder.orderCode}</strong>
                {orderList.length > 1 && ` · Đã thanh toán ${paidCount}/${orderList.length} shop`}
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

        {/* Multi-Saler Tabs */}
        {orderList.length > 1 && (
          <div className="px-6 py-3 bg-[#F4F0E8] border-b border-[#E5DEC9] space-y-2">
            <div className="flex items-center space-x-1.5 text-[11px] text-[#7A5416]">
              <Split className="w-3.5 h-3.5 text-[#9A702C]" />
              <span>Đơn tách thành {orderList.length} mã VietQR theo từng cửa hàng Saler:</span>
            </div>
            <div className="flex items-center gap-2 overflow-x-auto no-scrollbar">
              {orderList.map((ord, idx) => (
                <button
                  key={ord.orderCode}
                  onClick={() => setActiveIndex(idx)}
                  className={`px-3 py-1.5 rounded-full text-xs font-medium whitespace-nowrap border flex items-center space-x-1.5 ${
                    idx === activeIndex
                      ? 'bg-[#0F3D2E] text-white border-[#0F3D2E]'
                      : 'bg-white text-[#5C645E] border-[#DED6C7]'
                  }`}
                >
                  {ord.paymentStatus === 'PAID' ? (
                    <CheckCircle2 className="w-3.5 h-3.5" />
                  ) : (
                    <Store className="w-3.5 h-3.5" />
                  )}
                  <span>{ord.shopName || ord.salerName}</span>
                </button>
              ))}
            </div>
          </div>
        )}

        <div className="p-6 overflow-y-auto space-y-5 flex-1">
          {status === 'PAID' ? (
            <div className="text-center py-4 space-y-5">
              <div className="w-16 h-16 mx-auto rounded-full bg-[#EEF5F1] border border-[#B8D7C5] flex items-center justify-center text-[#0F3D2E]">
                <CheckCircle2 className="w-9 h-9" />
              </div>

              <div className="space-y-1.5">
                <p className="text-[11px] uppercase tracking-[0.18em] text-[#0F3D2E] font-semibold">
                  Xác Thực Ngân Hàng Thành Công
                </p>
                <h4 className="font-serif-luxury text-2xl font-medium text-[#1A1E1C]">
                  Giao Dịch Đã Hoàn Tất
                </h4>
                <p className="text-xs text-[#5C645E] max-w-md mx-auto">
                  Đã nhận đủ tiền cho đơn <strong>{activeOrder.orderCode}</strong> vào tài khoản của{' '}
                  <strong>{activeOrder.shopName || activeOrder.salerName}</strong>.
                </p>
              </div>

              <div className="p-4 rounded-2xl bg-white border border-[#EAE3D5] max-w-md mx-auto text-left text-xs divide-y divide-[#F3EFE7]">
                <div className="py-2 flex justify-between">
                  <span className="text-[#8A8F8B]">Người nhận</span>
                  <span className="font-medium text-[#1A1E1C]">{activeOrder.customerName}</span>
                </div>
                <div className="py-2 flex justify-between">
                  <span className="text-[#8A8F8B]">Điện thoại</span>
                  <span className="font-medium text-[#1A1E1C]">{activeOrder.customerPhone}</span>
                </div>
                <div className="py-2 flex justify-between">
                  <span className="text-[#8A8F8B]">Cửa hàng</span>
                  <span className="font-medium text-[#0F3D2E]">{activeOrder.shopName}</span>
                </div>
                <div className="py-2 flex justify-between">
                  <span className="text-[#8A8F8B]">Số tiền đã thanh toán</span>
                  <span className="font-semibold text-[#0F3D2E] text-sm">
                    {formatPrice(activeOrder.paidAmount || activeOrder.totalAmount)}
                  </span>
                </div>
              </div>

              <div className="pt-1">
                {orderList.length > 1 && paidCount < orderList.length ? (
                  <button
                    onClick={() => {
                      const next = orderList.findIndex((o) => o.paymentStatus !== 'PAID');
                      if (next >= 0) setActiveIndex(next);
                    }}
                    className="px-6 py-3 rounded-full bg-[#9A702C] text-white text-xs font-semibold"
                  >
                    Thanh Toán Tiếp Shop Còn Lại ({orderList.length - paidCount})
                  </button>
                ) : (
                  <button
                    onClick={onClose}
                    className="px-7 py-3 rounded-full bg-[#0F3D2E] text-white text-xs uppercase tracking-wider font-semibold"
                  >
                    Hoàn Tất & Tiếp Tục Xem Ngọc
                  </button>
                )}
              </div>
            </div>
          ) : status === 'EXPIRED' || status === 'CANCELLED' ? (
            <div className="text-center py-8 space-y-4">
              <XCircle className="w-12 h-12 mx-auto text-red-600" />
              <h4 className="font-serif-luxury text-xl text-[#1A1E1C]">
                Đơn hàng {activeOrder.orderCode} đã hết hạn
              </h4>
              <p className="text-xs text-[#6B726D] max-w-md mx-auto">
                Quá 15 phút giữ chỗ nên tồn kho đã tự động hoàn lại. Vui lòng đặt đơn mới.
              </p>
              <button
                onClick={onClose}
                className="px-6 py-2.5 rounded-full bg-[#0F3D2E] text-white text-xs font-medium"
              >
                Đóng
              </button>
            </div>
          ) : (
            <div className="space-y-5">
              {status === 'PARTIAL' && (
                <div className="p-3.5 rounded-2xl bg-[#FBF4E4] border border-[#E2C994] flex items-start space-x-2.5 text-xs text-[#7A5416]">
                  <AlertTriangle className="w-4 h-4 text-[#9A702C] shrink-0 mt-0.5" />
                  <div>
                    <p className="font-semibold">
                      Đã nhận {formatPrice(activeOrder.paidAmount)} /{' '}
                      {formatPrice(activeOrder.totalAmount)}
                    </p>
                    <p className="mt-0.5">
                      Chuyển nốt <strong>{formatPrice(amountDue)}</strong> (mã QR bên dưới đã tự
                      cập nhật phần còn thiếu).
                    </p>
                  </div>
                </div>
              )}

              {/* Saler Banner */}
              <div className="p-4 rounded-2xl bg-white border border-[#EAE3D5] space-y-2.5">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                  <div className="flex items-center space-x-3">
                    <div className="w-10 h-10 rounded-full bg-[#F4F0E8] text-[#9A702C] flex items-center justify-center shrink-0">
                      <Store className="w-4 h-4" />
                    </div>
                    <div>
                      <span className="text-[10px] uppercase tracking-[0.14em] text-[#9A702C] font-semibold block">
                        Tài Khoản Thụ Hưởng Của Saler
                      </span>
                      <p className="text-sm font-semibold text-[#1A1E1C]">
                        {activeOrder.shopName || activeOrder.salerName}
                      </p>
                      <p className="text-[11px] text-[#6B726D]">
                        Chủ shop: {activeOrder.salerName}
                        {activeOrder.salerPhone ? ` · ${activeOrder.salerPhone}` : ''}
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center space-x-1.5 px-3 py-1 rounded-full bg-[#FBF4E4] text-[#8C621D] text-xs font-semibold self-start sm:self-center">
                    <Clock className="w-3.5 h-3.5" />
                    <span>Giữ chỗ: {formatTime(timeLeft)}</span>
                  </div>
                </div>

                {activeOrder.items?.length > 0 && (
                  <div className="pt-2.5 border-t border-[#F3EFE7] flex flex-wrap gap-1.5 text-[11px]">
                    {activeOrder.items.map((it) => (
                      <span
                        key={it.id}
                        className="px-2.5 py-1 rounded-full bg-[#FAF8F4] border border-[#EAE3D5] text-[#3A423D]"
                      >
                        {it.productName}
                        {it.bangleType ? ` · ${getBangleLabel(it.bangleType)}` : ''} ×{it.quantity}
                      </span>
                    ))}
                  </div>
                )}
              </div>

              {/* QR + Bank Transfer Details */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-5 items-center">
                <div className="flex flex-col items-center justify-center p-4 rounded-2xl bg-white border border-[#E5DEC9] shadow-xs">
                  <img
                    src={activeOrder.qrCodeUrl}
                    alt="VietQR"
                    className="w-48 h-48 sm:w-56 sm:h-56 object-contain"
                  />
                  <p className="mt-2 text-[11px] font-semibold text-[#0F3D2E] flex items-center space-x-1">
                    <ShieldCheck className="w-3.5 h-3.5" />
                    <span>VietQR Napas 247 · Đối soát 3 lớp</span>
                  </p>
                </div>

                <div className="space-y-2.5 text-xs">
                  <div className="p-3 rounded-xl bg-white border border-[#EAE3D5]">
                    <span className="text-[10px] uppercase tracking-wider text-[#8A8F8B] block">
                      Ngân hàng
                    </span>
                    <span className="font-semibold text-[#1A1E1C]">{activeOrder.bankName}</span>
                  </div>

                  <div className="p-3 rounded-xl bg-white border border-[#EAE3D5] flex items-center justify-between">
                    <div>
                      <span className="text-[10px] uppercase tracking-wider text-[#8A8F8B] block">
                        Số tài khoản
                      </span>
                      <span className="text-sm font-bold font-mono text-[#0F3D2E]">
                        {activeOrder.bankAccountNo}
                      </span>
                    </div>
                    <button
                      onClick={() => copyToClipboard(activeOrder.bankAccountNo || '', 'acc')}
                      className="px-2.5 py-1 rounded-full bg-[#F4F0E8] hover:bg-[#EAE3D5] text-[#1A1E1C] text-[11px] font-medium flex items-center space-x-1"
                    >
                      {copiedField === 'acc' ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                      <span>{copiedField === 'acc' ? 'Đã chép' : 'Chép'}</span>
                    </button>
                  </div>

                  <div className="p-3 rounded-xl bg-white border border-[#EAE3D5]">
                    <span className="text-[10px] uppercase tracking-wider text-[#8A8F8B] block">
                      Chủ tài khoản
                    </span>
                    <span className="font-semibold text-[#1A1E1C] uppercase">
                      {activeOrder.bankAccountName}
                    </span>
                  </div>

                  <div className="p-3 rounded-xl bg-white border border-[#EAE3D5] flex items-center justify-between">
                    <div>
                      <span className="text-[10px] uppercase tracking-wider text-[#8A8F8B] block">
                        {status === 'PARTIAL' ? 'Cần chuyển thêm' : 'Số tiền chính xác'}
                      </span>
                      <span className="text-sm font-bold text-[#9A702C]">
                        {formatPrice(amountDue)}
                      </span>
                    </div>
                    <button
                      onClick={() => copyToClipboard(String(amountDue), 'amt')}
                      className="px-2.5 py-1 rounded-full bg-[#F4F0E8] hover:bg-[#EAE3D5] text-[#1A1E1C] text-[11px] font-medium flex items-center space-x-1"
                    >
                      {copiedField === 'amt' ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                      <span>{copiedField === 'amt' ? 'Đã chép' : 'Chép'}</span>
                    </button>
                  </div>

                  <div className="p-3 rounded-xl bg-[#EEF5F1] border border-[#BFD8CA] flex items-center justify-between">
                    <div>
                      <span className="text-[10px] uppercase tracking-wider text-[#0F3D2E] font-semibold block">
                        Nội dung CK (Bắt buộc)
                      </span>
                      <span className="text-base font-bold font-mono text-[#0F3D2E]">
                        {activeOrder.transferContent || activeOrder.orderCode}
                      </span>
                    </div>
                    <button
                      onClick={() =>
                        copyToClipboard(activeOrder.transferContent || activeOrder.orderCode, 'content')
                      }
                      className="px-3 py-1.5 rounded-full bg-[#0F3D2E] text-white text-[11px] font-medium flex items-center space-x-1"
                    >
                      {copiedField === 'content' ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                      <span>{copiedField === 'content' ? 'Đã chép' : 'Chép'}</span>
                    </button>
                  </div>
                </div>
              </div>

              {/* Polling Footer & Dev Simulation */}
              <div className="pt-3 border-t border-[#E5DEC9] flex flex-col sm:flex-row items-center justify-between gap-3">
                <div className="flex items-center space-x-2 text-xs text-[#6B726D]">
                  <span className="w-2 h-2 rounded-full bg-[#0F3D2E] animate-ping" />
                  <span>Đang đối soát tự động từ ngân hàng mỗi 3 giây...</span>
                </div>

                {allowSimulate && (
                  <div className="flex items-center gap-2">
                    {status === 'PENDING' && amountDue >= 2000000 && (
                      <button
                        type="button"
                        onClick={() => handleSimulatePayment(Math.floor(amountDue / 2))}
                        disabled={simulating}
                        className="px-3 py-1.5 rounded-full border border-[#CFC5B4] bg-white hover:bg-[#F4F0E8] text-[#1A1E1C] text-[11px] font-medium"
                      >
                        Test 50%
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => handleSimulatePayment(amountDue)}
                      disabled={simulating}
                      className="px-3.5 py-1.5 rounded-full bg-[#C49A4B] hover:bg-[#B2883B] text-white text-xs font-semibold flex items-center space-x-1.5"
                    >
                      <Zap className="w-3.5 h-3.5" />
                      <span>
                        {simulating
                          ? 'Đang xác thực...'
                          : status === 'PARTIAL'
                            ? 'Giả Lập Chuyển Nốt'
                            : 'Giả Lập Tiền Về (Sandbox)'}
                      </span>
                    </button>
                  </div>
                )}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
