import React from 'react';
import { useCart } from '../context/CartContext';
import { X, Trash2, Plus, Minus, ShoppingBag, ArrowRight, Store, Split } from 'lucide-react';
import { getBangleLabel } from '../../catalog/utils/bangleTypes';

export default function CartDrawer({ isOpen, onClose, onProceedCheckout }) {
  const { cartItems, groupedBySaler, updateQuantity, removeFromCart, totalAmount } = useCart();

  if (!isOpen) return null;

  const formatPrice = (val) => {
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val);
  };

  const hasMultipleSalers = groupedBySaler.length > 1;

  return (
    <div className="fixed inset-0 z-50 overflow-hidden">
      <div
        onClick={onClose}
        className="absolute inset-0 bg-[#11231C]/50 backdrop-blur-xs transition-opacity"
      />

      <div className="fixed inset-y-0 right-0 max-w-full flex pl-0 sm:pl-10">
        <div className="w-screen max-w-md bg-[#FAF8F4] border-l border-[#E5DEC9] shadow-2xl flex flex-col">
          {/* Header */}
          <div className="p-5 border-b border-[#E5DEC9] flex items-center justify-between bg-white">
            <div className="flex items-center space-x-2.5">
              <ShoppingBag className="w-5 h-5 text-[#0F3D2E]" />
              <h3 className="font-serif-luxury text-lg font-medium text-[#1A1E1C]">
                Giỏ Hàng Của Quý Khách
              </h3>
            </div>
            <button
              onClick={onClose}
              className="p-1.5 rounded-full text-[#6B726D] hover:text-[#1A1E1C] hover:bg-[#F4F0E8]"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Multi-saler notice */}
          {hasMultipleSalers && (
            <div className="mx-5 mt-4 p-3 rounded-xl bg-[#FBF4E4] border border-[#E5D2AE] text-[11px] text-[#7A5416] flex items-start space-x-2">
              <Split className="w-4 h-4 text-[#9A702C] shrink-0 mt-0.5" />
              <span>
                Giỏ hàng gồm sản phẩm từ <strong>{groupedBySaler.length} cửa hàng</strong>. Hệ
                thống tự tách thành <strong>{groupedBySaler.length} mã VietQR riêng</strong> để tiền
                chuyển đúng tài khoản từng Saler.
              </span>
            </div>
          )}

          {/* Cart Items */}
          <div className="flex-1 overflow-y-auto p-5 space-y-4">
            {cartItems.length === 0 ? (
              <div className="h-full flex flex-col items-center justify-center text-center p-6 space-y-4">
                <div className="w-14 h-14 rounded-full bg-white border border-[#E5DEC9] flex items-center justify-center text-[#0F3D2E]">
                  <ShoppingBag className="w-6 h-6 stroke-[1.5]" />
                </div>
                <p className="text-sm text-[#5C645E]">Giỏ hàng hiện đang trống.</p>
                <button
                  onClick={onClose}
                  className="px-5 py-2.5 rounded-full bg-[#0F3D2E] text-white text-xs font-medium"
                >
                  Khám Phá Tuyệt Phẩm Ngọc
                </button>
              </div>
            ) : (
              groupedBySaler.map((group) => (
                <div
                  key={group.salerId || group.shopName}
                  className="rounded-2xl border border-[#EAE3D5] bg-white overflow-hidden"
                >
                  <div className="px-4 py-2.5 bg-[#F4F0E8] border-b border-[#EAE3D5] flex items-center justify-between text-xs">
                    <span className="font-semibold text-[#1A1E1C] flex items-center space-x-1.5">
                      <Store className="w-3.5 h-3.5 text-[#9A702C]" />
                      <span>{group.shopName}</span>
                    </span>
                    <span className="font-semibold text-[#0F3D2E]">
                      {formatPrice(group.subtotal)}
                    </span>
                  </div>

                  <div className="divide-y divide-[#F3EFE7]">
                    {group.items.map((item) => {
                      const maxStock = Number(item.product.stock || 1);
                      const atMax = item.quantity >= maxStock;
                      const bangleLabel = getBangleLabel(item.product.bangleType);

                      return (
                        <div key={item.product.id} className="p-3.5 flex space-x-3 items-center">
                          <img
                            src={
                              item.product.primaryImageUrl ||
                              item.product.imageUrls?.[0] ||
                              'https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=200&q=80'
                            }
                            alt={item.product.name}
                            className="w-16 h-16 rounded-xl object-cover shrink-0 border border-[#EAE3D5]"
                          />
                          <div className="flex-1 min-w-0">
                            <h4 className="font-serif-luxury text-sm font-medium text-[#1A1E1C] truncate">
                              {item.product.name}
                            </h4>
                            <div className="flex items-center space-x-1.5 mt-0.5 text-[10px] text-[#7B827D]">
                              {bangleLabel && (
                                <span className="text-[#9A702C] font-semibold">{bangleLabel}</span>
                              )}
                              {item.product.wristSize && (
                                <span>· Ni {item.product.wristSize.replace(/^Ni\s*/i, '')}</span>
                              )}
                            </div>
                            <p className="text-xs text-[#0F3D2E] font-semibold mt-1">
                              {formatPrice(item.product.price)}
                            </p>

                            <div className="flex items-center justify-between mt-2">
                              <div className="flex items-center space-x-2">
                                <div className="flex items-center border border-[#DED6C7] rounded-full overflow-hidden bg-[#FAF8F4]">
                                  <button
                                    onClick={() => updateQuantity(item.product.id, item.quantity - 1)}
                                    className="p-1 px-2 text-[#5C645E] hover:text-[#1A1E1C]"
                                  >
                                    <Minus className="w-3 h-3" />
                                  </button>
                                  <span className="px-2 text-xs font-semibold text-[#1A1E1C]">
                                    {item.quantity}
                                  </span>
                                  <button
                                    onClick={() => updateQuantity(item.product.id, item.quantity + 1)}
                                    disabled={atMax}
                                    className="p-1 px-2 text-[#5C645E] hover:text-[#1A1E1C] disabled:opacity-30"
                                  >
                                    <Plus className="w-3 h-3" />
                                  </button>
                                </div>
                                <span className="text-[10px] text-[#8A8F8B]">Kho: {maxStock}</span>
                              </div>
                              <button
                                onClick={() => removeFromCart(item.product.id)}
                                className="p-1 text-[#A0A5A1] hover:text-red-600"
                                title="Xóa"
                              >
                                <Trash2 className="w-3.5 h-3.5" />
                              </button>
                            </div>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>
              ))
            )}
          </div>

          {/* Footer */}
          {cartItems.length > 0 && (
            <div className="p-5 border-t border-[#E5DEC9] bg-white space-y-3">
              <div className="flex items-center justify-between">
                <span className="text-xs uppercase tracking-[0.12em] text-[#6B726D]">
                  Tổng thanh toán
                </span>
                <span className="font-semibold text-[#0F3D2E] text-lg">
                  {formatPrice(totalAmount)}
                </span>
              </div>
              <p className="text-[11px] text-[#7B827D]">
                Miễn phí vận chuyển bảo hiểm 100% · Giữ chỗ độc bản 15 phút
              </p>
              <button
                onClick={() => {
                  onClose();
                  onProceedCheckout(cartItems);
                }}
                className="w-full py-3.5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] font-semibold text-xs uppercase tracking-[0.12em] flex items-center justify-center space-x-2 transition-colors"
              >
                <span>
                  {hasMultipleSalers
                    ? `Đặt Mua (${groupedBySaler.length} Mã VietQR Theo Shop)`
                    : 'Tiến Hành Đặt Hàng'}
                </span>
                <ArrowRight className="w-4 h-4" />
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
