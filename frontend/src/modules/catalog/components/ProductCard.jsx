import React, { useState } from 'react';
import { ShoppingBag, Film, Check, ShieldCheck } from 'lucide-react';
import { useCart } from '../../order/context/CartContext';
import { getBangleLabel } from '../utils/bangleTypes';

export default function ProductCard({ product, onSelect, onQuickBuy }) {
  const { addToCart } = useCart();
  const [justAdded, setJustAdded] = useState(false);

  const formatPrice = (val) => {
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val);
  };

  const primaryImg =
    product.primaryImageUrl ||
    (product.imageUrls && product.imageUrls.length > 0
      ? product.imageUrls[0]
      : 'https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80');

  const secondaryImg =
    product.imageUrls && product.imageUrls.length > 1 ? product.imageUrls[1] : null;

  const isOutOfStock = product.stock <= 0 || product.status === 'SOLD_OUT';
  const bangleLabel = getBangleLabel(product.bangleType);
  const wristText = product.wristSize ? `Ni ${product.wristSize.replace(/^Ni\s*/i, '')}` : null;

  const handleAdd = (e) => {
    e.stopPropagation();
    const res = addToCart(product, 1);
    if (res?.added) {
      setJustAdded(true);
      setTimeout(() => setJustAdded(false), 1500);
    }
  };

  const handleQuick = (e) => {
    e.stopPropagation();
    onQuickBuy(product);
  };

  return (
    <article className="group flex flex-col bg-white border border-[#EAE3D5] rounded-2xl overflow-hidden transition-all duration-300 hover:shadow-[0_14px_40px_rgba(15,61,46,0.08)] hover:border-[#D6CBB8]">
      {/* Clean Studio Portrait Image Frame (4:5) — NO cluttered stickers */}
      <div
        onClick={() => onSelect(product)}
        className="relative aspect-[4/5] w-full overflow-hidden bg-[#F3EFE7] cursor-pointer"
      >
        <img
          src={primaryImg}
          alt={product.name}
          loading="lazy"
          className={`absolute inset-0 w-full h-full object-cover object-center transition-all duration-700 ${
            secondaryImg ? 'group-hover:opacity-0 group-hover:scale-105' : 'group-hover:scale-105'
          }`}
        />

        {/* Secondary angle / translucency reveal on hover (Cartier & CTF pattern) */}
        {secondaryImg && (
          <img
            src={secondaryImg}
            alt={`${product.name} - góc cận cảnh`}
            loading="lazy"
            className="absolute inset-0 w-full h-full object-cover object-center opacity-0 scale-105 group-hover:opacity-100 group-hover:scale-100 transition-all duration-700"
          />
        )}

        {/* Single discreet top-left porcelain bangle shape tag */}
        {bangleLabel && (
          <span className="absolute top-3.5 left-3.5 px-2.5 py-1 rounded-full text-[10px] uppercase tracking-[0.12em] font-semibold bg-white/92 text-[#0F3D2E] backdrop-blur-sm border border-[#E5DEC9]/80 shadow-sm">
            {bangleLabel}
          </span>
        )}

        {/* Discreet top-right video indicator (if video uploaded) */}
        {product.videoUrl && (
          <span
            title="Có video soi đèn thực tế"
            className="absolute top-3.5 right-3.5 w-8 h-8 rounded-full bg-white/90 text-[#0F3D2E] backdrop-blur-sm border border-[#E5DEC9] flex items-center justify-center shadow-sm"
          >
            <Film className="w-3.5 h-3.5" />
          </span>
        )}

        {isOutOfStock && (
          <div className="absolute inset-0 bg-[#11231C]/55 backdrop-blur-[2px] flex items-center justify-center">
            <span className="px-4 py-1.5 rounded-full bg-white/95 text-[#1A1E1C] text-[11px] uppercase tracking-[0.15em] font-semibold">
              Tạm Hết / Đang Giữ Chỗ
            </span>
          </div>
        )}

        {/* Desktop Subtle Hover Action Bar */}
        {!isOutOfStock && (
          <div className="hidden md:flex absolute inset-x-3 bottom-3 gap-2 opacity-0 translate-y-2 group-hover:opacity-100 group-hover:translate-y-0 transition-all duration-300">
            <button
              type="button"
              onClick={handleAdd}
              className="flex-1 py-2.5 px-3 rounded-full bg-white/95 hover:bg-white text-[#0F3D2E] border border-[#DDD4C4] text-[11px] uppercase tracking-[0.1em] font-semibold flex items-center justify-center space-x-1.5 shadow-sm transition-colors"
            >
              {justAdded ? <Check className="w-3.5 h-3.5" /> : <ShoppingBag className="w-3.5 h-3.5" />}
              <span>{justAdded ? 'Đã Thêm' : 'Thêm Giỏ'}</span>
            </button>
            <button
              type="button"
              onClick={handleQuick}
              className="flex-1 py-2.5 px-3 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] text-[11px] uppercase tracking-[0.1em] font-semibold shadow-sm transition-colors"
            >
              Mua Ngay
            </button>
          </div>
        )}
      </div>

      {/* Minimal Editorial Typography Below Photo */}
      <div className="p-5 flex-1 flex flex-col justify-between text-center">
        <div className="space-y-1.5">
          {/* Shop Provenance & Wrist Size micro-line */}
          <p className="text-[10px] uppercase tracking-[0.16em] text-[#9A702C] font-semibold truncate">
            {product.shopName || product.salerName}
            {wristText ? ` · ${wristText}` : ''}
          </p>

          {/* Refined Serif Product Name */}
          <h3
            onClick={() => onSelect(product)}
            className="font-serif-luxury text-[17px] font-medium text-[#1A1E1C] group-hover:text-[#0F3D2E] transition-colors line-clamp-2 cursor-pointer leading-snug min-h-[2.75rem]"
          >
            {product.name}
          </h3>

          {/* Quiet Gem & Certification Subline */}
          <p className="text-xs text-[#6B726D] truncate flex items-center justify-center space-x-1.5">
            <span>{product.gemType || 'Ngọc thiên nhiên'}</span>
            <span>·</span>
            <span>{product.origin || 'Myanmar'}</span>
            {product.certification && (
              <ShieldCheck className="w-3.5 h-3.5 text-[#0F3D2E] shrink-0" title={product.certification} />
            )}
          </p>
        </div>

        {/* Restrained Price + Clean Mobile Buttons */}
        <div className="pt-4 mt-4 border-t border-[#F1ECE2] space-y-3">
          <div className="flex items-baseline justify-center space-x-2">
            <span className="text-base font-semibold text-[#0F3D2E] tracking-tight">
              {formatPrice(product.price)}
            </span>
            {product.stock > 0 && product.stock <= 2 && (
              <span className="text-[10px] text-[#9A702C] font-medium">
                (Độc bản · còn {product.stock})
              </span>
            )}
          </div>

          {/* Mobile Action Buttons (always accessible on touch devices) */}
          <div className="grid grid-cols-2 gap-2 md:hidden">
            <button
              type="button"
              onClick={handleAdd}
              disabled={isOutOfStock}
              className="py-2 rounded-full border border-[#D9D0C1] text-[#0F3D2E] text-[11px] font-semibold flex items-center justify-center space-x-1 disabled:opacity-40"
            >
              {justAdded ? <Check className="w-3.5 h-3.5" /> : <ShoppingBag className="w-3.5 h-3.5" />}
              <span>{justAdded ? 'Đã Thêm' : 'Thêm Giỏ'}</span>
            </button>
            <button
              type="button"
              onClick={handleQuick}
              disabled={isOutOfStock}
              className="py-2 rounded-full bg-[#0F3D2E] text-[#FAF8F4] text-[11px] font-semibold disabled:opacity-40"
            >
              Mua Ngay
            </button>
          </div>
        </div>
      </div>
    </article>
  );
}
