import React, { useState, useEffect } from 'react';
import { useParams, useLocation, useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  ShieldCheck,
  Store,
  Truck,
  ShoppingBag,
  Check,
  ChevronRight,
  Share2,
  Film,
  AlertCircle,
} from 'lucide-react';
import { useCart } from '../../order/context/CartContext';
import { catalogApi } from '../api/catalogApi';
import { getBangleTypeInfo } from '../utils/bangleTypes';

export default function ProductDetailPage({ onQuickBuy, refreshTick = 0 }) {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { addToCart } = useCart();

  const [product, setProduct] = useState(location.state?.product || null);
  const [loading, setLoading] = useState(!location.state?.product);
  const [errorMsg, setErrorMsg] = useState('');
  const [selectedMediaIndex, setSelectedMediaIndex] = useState(0);
  const [quantity, setQuantity] = useState(1);
  const [addedToast, setAddedToast] = useState(false);
  const [copiedLink, setCopiedLink] = useState(false);

  useEffect(() => {
    let active = true;
    if (!product) setLoading(true);
    catalogApi
      .getProductById(id)
      .then((res) => {
        if (active) {
          setProduct(res.data);
          setErrorMsg('');
        }
      })
      .catch((err) => {
        if (active) {
          setErrorMsg(err.response?.data?.message || 'Không tìm thấy tác phẩm ngọc này!');
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [id, refreshTick]);

  if (loading) {
    return (
      <div className="max-w-7xl mx-auto px-4 py-24 text-center space-y-3">
        <div className="w-10 h-10 mx-auto border-2 border-[#0F3D2E] border-t-transparent rounded-full animate-spin" />
        <p className="text-xs text-[#6B726D]">Đang tải thông tin tác phẩm...</p>
      </div>
    );
  }

  if (errorMsg || !product) {
    return (
      <div className="max-w-xl mx-auto px-4 py-24 text-center space-y-4">
        <AlertCircle className="w-10 h-10 mx-auto text-[#9A702C]" />
        <h2 className="font-serif-luxury text-2xl text-[#1A1E1C]">
          {errorMsg || 'Sản phẩm không tồn tại'}
        </h2>
        <button
          onClick={() => navigate('/')}
          className="px-6 py-2.5 rounded-full bg-[#0F3D2E] text-white text-xs font-medium"
        >
          Quay Lại Phòng Trưng Bày
        </button>
      </div>
    );
  }

  const images =
    product.imageUrls && product.imageUrls.length > 0
      ? product.imageUrls
      : product.primaryImageUrl
        ? [product.primaryImageUrl]
        : ['https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=800&q=80'];

  const hasVideo = Boolean(product.videoUrl);
  const videoSlotIndex = images.length;

  const formatPrice = (val) => {
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val);
  };

  const handleAddToCart = () => {
    addToCart(product, quantity);
    setAddedToast(true);
    setTimeout(() => setAddedToast(false), 2500);
  };

  const handleCopyShareLink = () => {
    navigator.clipboard.writeText(window.location.href);
    setCopiedLink(true);
    setTimeout(() => setCopiedLink(false), 2000);
  };

  const isOutOfStock = product.stock <= 0 || product.status === 'SOLD_OUT';
  const bangleInfo = getBangleTypeInfo(product.bangleType);

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-10 space-y-8 pb-20">
      {/* Clean Breadcrumb & Share */}
      <div className="flex flex-wrap items-center justify-between gap-3 text-xs text-[#6B726D]">
        <div className="flex items-center flex-wrap gap-1.5">
          <button
            onClick={() => navigate(-1)}
            className="inline-flex items-center space-x-1 text-[#0F3D2E] hover:underline font-medium"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Quay Lại</span>
          </button>
          <ChevronRight className="w-3.5 h-3.5 text-[#BDB6A8]" />
          <span>{product.categoryName || 'Ngọc Quý'}</span>
          <ChevronRight className="w-3.5 h-3.5 text-[#BDB6A8]" />
          <span className="text-[#1A1E1C] font-medium truncate max-w-[220px] sm:max-w-sm">
            {product.name}
          </span>
        </div>

        <button
          onClick={handleCopyShareLink}
          className="px-3.5 py-1.5 rounded-full bg-white hover:bg-[#F4F0E8] border border-[#E2DACB] text-[#1A1E1C] text-xs font-medium flex items-center space-x-1.5 transition-colors"
        >
          {copiedLink ? <Check className="w-3.5 h-3.5 text-[#0F3D2E]" /> : <Share2 className="w-3.5 h-3.5" />}
          <span>{copiedLink ? 'Đã chép link chia sẻ!' : 'Chia sẻ tác phẩm'}</span>
        </button>
      </div>

      {/* Main 2-Column Boutique Layout */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12">
        {/* Left: Studio Gallery */}
        <div className="lg:col-span-6 space-y-4">
          <div className="relative aspect-[4/5] rounded-2xl overflow-hidden bg-[#F2EDE3] border border-[#E8E1D3]">
            {hasVideo && selectedMediaIndex === videoSlotIndex ? (
              <video
                src={product.videoUrl}
                controls
                autoPlay
                className="absolute inset-0 w-full h-full object-contain bg-black"
              />
            ) : (
              <img
                src={images[selectedMediaIndex] || images[0]}
                alt={product.name}
                className="absolute inset-0 w-full h-full object-cover object-center"
              />
            )}
          </div>

          {(images.length > 1 || hasVideo) && (
            <div className="flex items-center space-x-3 overflow-x-auto pb-1 no-scrollbar">
              {images.map((img, idx) => (
                <button
                  key={idx}
                  onClick={() => setSelectedMediaIndex(idx)}
                  className={`w-20 h-20 rounded-xl overflow-hidden border-2 shrink-0 transition-all ${
                    selectedMediaIndex === idx
                      ? 'border-[#0F3D2E] opacity-100'
                      : 'border-[#E5DEC9] opacity-65 hover:opacity-100'
                  }`}
                >
                  <img src={img} alt="" className="w-full h-full object-cover" />
                </button>
              ))}
              {hasVideo && (
                <button
                  onClick={() => setSelectedMediaIndex(videoSlotIndex)}
                  className={`w-24 h-20 rounded-xl border-2 shrink-0 flex flex-col items-center justify-center space-y-1 bg-[#F9F3E5] text-[#8C621D] transition-all ${
                    selectedMediaIndex === videoSlotIndex
                      ? 'border-[#9A702C]'
                      : 'border-[#E5D2AE] opacity-80 hover:opacity-100'
                  }`}
                >
                  <Film className="w-4 h-4" />
                  <span className="text-[10px] font-semibold">Video Soi Ngọc</span>
                </button>
              )}
            </div>
          )}
        </div>

        {/* Right: Editorial Details & Purchase */}
        <div className="lg:col-span-6 space-y-6">
          <div className="space-y-3 border-b border-[#EAE3D5] pb-6">
            <div className="flex flex-wrap items-center gap-2">
              {bangleInfo && (
                <span className={`px-3 py-1 rounded-full text-[11px] font-semibold border ${bangleInfo.badgeClass}`}>
                  {bangleInfo.label}
                </span>
              )}
              {product.certification && (
                <span className="inline-flex items-center space-x-1 px-3 py-1 rounded-full text-[11px] font-medium bg-[#EEF5F1] text-[#0F3D2E] border border-[#CFE2D7]">
                  <ShieldCheck className="w-3.5 h-3.5" />
                  <span>Kèm Chứng Thư Giám Định</span>
                </span>
              )}
            </div>

            <h1 className="font-serif-luxury text-2xl sm:text-3xl lg:text-[34px] font-medium text-[#1A1E1C] leading-snug">
              {product.name}
            </h1>

            <div className="flex flex-wrap items-baseline gap-3 pt-1">
              <span className="text-2xl sm:text-3xl font-semibold text-[#0F3D2E]">
                {formatPrice(product.price)}
              </span>
              <span
                className={`text-xs px-2.5 py-0.5 rounded-full border font-medium ${
                  isOutOfStock
                    ? 'bg-red-50 text-red-700 border-red-200'
                    : 'bg-[#F4F0E8] text-[#5C645E] border-[#E5DEC9]'
                }`}
              >
                {isOutOfStock ? 'Tạm hết hàng / Đang giữ chỗ' : `Sẵn có: ${product.stock} tác phẩm`}
              </span>
            </div>
          </div>

          {/* Saler Atelier Provenance Card */}
          <div className="p-4 rounded-2xl bg-white border border-[#EAE3D5] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-center space-x-3">
              <div className="w-10 h-10 rounded-full bg-[#F4F0E8] border border-[#E2DACB] flex items-center justify-center text-[#9A702C] shrink-0">
                <Store className="w-4 h-4" />
              </div>
              <div>
                <span className="text-[10px] uppercase tracking-[0.14em] text-[#8A8F8B] block">
                  Cửa Hàng Cung Cấp (Saler)
                </span>
                <p className="text-sm font-semibold text-[#1A1E1C]">
                  {product.shopName || product.salerName}
                </p>
                <p className="text-xs text-[#6B726D]">
                  Chủ shop: {product.salerName}
                  {product.salerPhone ? ` · Hotline: ${product.salerPhone}` : ''}
                </p>
              </div>
            </div>
            <span className="text-[11px] font-medium text-[#0F3D2E] bg-[#EEF5F1] px-3 py-1 rounded-full self-start sm:self-center">
              Đối Tác Xác Thực
            </span>
          </div>

          {/* Purchase Controls */}
          <div className="space-y-4">
            <div className="flex items-center space-x-4">
              <span className="text-xs uppercase tracking-[0.12em] font-semibold text-[#6B726D]">
                Số lượng
              </span>
              <div className="flex items-center bg-white border border-[#DCD4C4] rounded-full overflow-hidden">
                <button
                  onClick={() => setQuantity(Math.max(1, quantity - 1))}
                  className="px-3.5 py-1.5 text-[#1A1E1C] hover:bg-[#F4F0E8]"
                >
                  −
                </button>
                <span className="px-4 text-xs font-semibold text-[#1A1E1C]">{quantity}</span>
                <button
                  onClick={() => setQuantity(Math.min(Math.max(1, product.stock), quantity + 1))}
                  className="px-3.5 py-1.5 text-[#1A1E1C] hover:bg-[#F4F0E8]"
                >
                  +
                </button>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <button
                onClick={() => onQuickBuy(product, quantity)}
                disabled={isOutOfStock}
                className="py-3.5 px-5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] text-xs uppercase tracking-[0.12em] font-semibold transition-colors shadow-sm disabled:opacity-40"
              >
                Mua Ngay (Không Cần Đăng Nhập)
              </button>

              <button
                onClick={handleAddToCart}
                disabled={isOutOfStock}
                className="py-3.5 px-5 rounded-full bg-white hover:bg-[#F4F0E8] border border-[#0F3D2E] text-[#0F3D2E] text-xs uppercase tracking-[0.12em] font-semibold flex items-center justify-center space-x-2 transition-colors disabled:opacity-40"
              >
                {addedToast ? (
                  <>
                    <Check className="w-4 h-4" />
                    <span>Đã Thêm Vào Giỏ</span>
                  </>
                ) : (
                  <>
                    <ShoppingBag className="w-4 h-4" />
                    <span>Thêm Vào Giỏ Hàng</span>
                  </>
                )}
              </button>
            </div>

            <div className="p-3.5 rounded-xl bg-[#F4F0E8] text-xs text-[#5C645E] flex items-start space-x-2.5">
              <Truck className="w-4 h-4 text-[#0F3D2E] shrink-0 mt-0.5" />
              <span>
                Bảo hiểm 100% giá trị khi vận chuyển. Tự động giữ chỗ độc bản 15 phút ngay khi tạo
                mã VietQR.
              </span>
            </div>
          </div>

          {/* Hairline Gemological Specifications Table */}
          <div className="bg-white border border-[#EAE3D5] rounded-2xl p-5 space-y-3">
            <h3 className="text-[11px] uppercase tracking-[0.16em] font-semibold text-[#0F3D2E]">
              Thông Số Ngọc Học & Giám Định
            </h3>

            <dl className="divide-y divide-[#F1ECE2] text-xs">
              {[
                {
                  label: 'Dáng bản vòng',
                  value: bangleInfo
                    ? `${bangleInfo.label}${bangleInfo.description ? ` — ${bangleInfo.description}` : ''}`
                    : 'Đang cập nhật',
                  highlight: true,
                },
                { label: 'Ni tay / Đường kính', value: product.wristSize || product.dimensions || 'Ni tiêu chuẩn' },
                { label: 'Chủng loại ngọc', value: product.gemType || 'Ngọc thiên nhiên' },
                { label: 'Xuất xứ', value: product.origin || 'Myanmar' },
                { label: 'Màu sắc & Nước ngọc', value: product.color || 'Xanh lý tự nhiên' },
                { label: 'Trọng lượng', value: product.weight || 'Đang cập nhật' },
                { label: 'Kích thước chi tiết', value: product.dimensions || 'Tiêu chuẩn' },
                ...(product.certification
                  ? [{ label: 'Chứng thư kiểm định', value: product.certification, highlight: true }]
                  : []),
              ].map((row) => (
                <div key={row.label} className="py-2.5 grid grid-cols-1 sm:grid-cols-3 gap-1">
                  <dt className="text-[#8A8F8B]">{row.label}</dt>
                  <dd
                    className={`sm:col-span-2 font-medium ${
                      row.highlight ? 'text-[#0F3D2E] font-semibold' : 'text-[#1A1E1C]'
                    }`}
                  >
                    {row.value}
                  </dd>
                </div>
              ))}
            </dl>
          </div>

          {/* Editorial Description */}
          <div className="space-y-2 pt-2">
            <h4 className="text-[11px] uppercase tracking-[0.16em] font-semibold text-[#8A8F8B]">
              Câu Chuyện & Ý Nghĩa Tuyệt Phẩm
            </h4>
            <p className="text-sm text-[#49524C] leading-relaxed whitespace-pre-line">
              {product.description}
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
