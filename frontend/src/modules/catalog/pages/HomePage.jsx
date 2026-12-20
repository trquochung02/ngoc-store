import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Search,
  ArrowRight,
  SlidersHorizontal,
  RotateCcw,
  ShieldCheck,
  Sparkles,
  ChevronDown,
  ChevronUp,
} from 'lucide-react';
import ProductCard from '../components/ProductCard';
import { catalogApi } from '../api/catalogApi';
import { authApi } from '../../auth/api/authApi';
import { BANGLE_TYPES } from '../utils/bangleTypes';

const PRICE_RANGES = [
  { id: 'all', label: 'Tất cả mức giá', min: '', max: '' },
  { id: 'under15', label: 'Dưới 15 triệu', min: '', max: '15000000' },
  { id: '15to25', label: '15 – 25 triệu', min: '15000000', max: '25000000' },
  { id: '25to40', label: '25 – 40 triệu', min: '25000000', max: '40000000' },
  { id: 'over40', label: 'Trên 40 triệu', min: '40000000', max: '' },
];

const WRIST_SIZES = ['50mm', '52mm', '53mm', '54mm', '56mm', '58mm', '60mm'];

export default function HomePage({ onQuickBuy, isCollectionView = false, refreshTick = 0 }) {
  const navigate = useNavigate();
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [salers, setSalers] = useState([]);

  const [selectedCategory, setSelectedCategory] = useState(null);
  const [selectedBangleType, setSelectedBangleType] = useState(null);
  const [selectedSaler, setSelectedSaler] = useState('');
  const [selectedPriceRange, setSelectedPriceRange] = useState('all');
  const [selectedWristSize, setSelectedWristSize] = useState('');
  const [sortBy, setSortBy] = useState('featured');
  const [searchKeyword, setSearchKeyword] = useState('');
  const [filtersOpen, setFiltersOpen] = useState(isCollectionView);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    catalogApi.getCategories().then((res) => setCategories(res.data)).catch(console.error);
    authApi.getPublicSalers().then((res) => setSalers(res.data)).catch(console.error);
  }, []);

  const fetchProducts = useCallback(async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (selectedCategory) params.append('categoryId', selectedCategory);
      if (selectedBangleType) params.append('bangleType', selectedBangleType);
      if (selectedSaler) params.append('salerId', selectedSaler);
      if (selectedWristSize) params.append('wristSize', selectedWristSize);
      if (searchKeyword.trim()) params.append('keyword', searchKeyword.trim());
      if (sortBy) params.append('sort', sortBy);

      const range = PRICE_RANGES.find((r) => r.id === selectedPriceRange);
      if (range?.min) params.append('minPrice', range.min);
      if (range?.max) params.append('maxPrice', range.max);

      const res = await catalogApi.getProducts(params.toString());
      setProducts(res.data);
    } catch (err) {
      console.error('Error fetching products', err);
    } finally {
      setLoading(false);
    }
  }, [
    selectedCategory,
    selectedBangleType,
    selectedSaler,
    selectedPriceRange,
    selectedWristSize,
    sortBy,
    searchKeyword,
  ]);

  useEffect(() => {
    fetchProducts();
  }, [
    selectedCategory,
    selectedBangleType,
    selectedSaler,
    selectedPriceRange,
    selectedWristSize,
    sortBy,
    refreshTick,
  ]);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    fetchProducts();
    const el = document.getElementById('jade-catalog');
    if (el) el.scrollIntoView({ behavior: 'smooth' });
  };

  const resetAllFilters = () => {
    setSelectedCategory(null);
    setSelectedBangleType(null);
    setSelectedSaler('');
    setSelectedPriceRange('all');
    setSelectedWristSize('');
    setSortBy('featured');
    setSearchKeyword('');
  };

  const hasActiveFilters =
    selectedCategory !== null ||
    selectedBangleType !== null ||
    selectedSaler !== '' ||
    selectedPriceRange !== 'all' ||
    selectedWristSize !== '' ||
    searchKeyword.trim() !== '';

  const handleSelectProduct = (product) => {
    navigate(`/products/${product.id}`, { state: { product } });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <div className="space-y-12 sm:space-y-16 pb-10">
      {/* EDITORIAL LUXURY SPLIT HERO (Cartier / CTF Inspired) */}
      {!isCollectionView ? (
        <section className="border-b border-[#EAE3D5] bg-gradient-to-b from-[#F4F0E8] to-[#FAF8F4]">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 sm:py-16 lg:py-20">
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12 items-center">
              {/* Left Editorial Copy */}
              <div className="lg:col-span-6 space-y-6 text-center lg:text-left">
                <p className="text-[11px] uppercase tracking-[0.22em] text-[#9A702C] font-semibold">
                  Tuyệt Tác Ngọc Phỉ Thúy Thiên Nhiên
                </p>

                <h1 className="font-serif-luxury text-4xl sm:text-5xl lg:text-[54px] font-medium text-[#1A1E1C] leading-[1.18]">
                  Bảo Vật Trời Đất, <br />
                  <span className="italic text-[#0F3D2E]">Vượng Khí Trường Tồn</span>
                </h1>

                <p className="text-sm sm:text-[15px] text-[#5C645E] leading-relaxed max-w-xl mx-auto lg:mx-0">
                  Mỗi tác phẩm ngọc tại Bảo Các là một độc bản thiên tạo, tuyển chọn minh bạch theo
                  từng dáng vòng — Bản Hẹ, Bản Đũa, Bản Quý Phi và Chột Vòng — kèm chứng thư kiểm
                  định và thanh toán VietQR trực tiếp đến cửa hàng Saler.
                </p>

                {/* Primary & Secondary CTAs */}
                <div className="flex flex-col sm:flex-row items-center justify-center lg:justify-start gap-3 pt-1">
                  <button
                    onClick={() => {
                      const el = document.getElementById('jade-catalog');
                      if (el) el.scrollIntoView({ behavior: 'smooth' });
                    }}
                    className="w-full sm:w-auto px-7 py-3.5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] text-xs uppercase tracking-[0.14em] font-medium flex items-center justify-center space-x-2 transition-colors shadow-sm"
                  >
                    <span>Khám Phá Bộ Sưu Tập</span>
                    <ArrowRight className="w-4 h-4" />
                  </button>
                  <button
                    onClick={() => navigate('/tracking')}
                    className="w-full sm:w-auto px-7 py-3.5 rounded-full border border-[#CFC5B4] hover:border-[#0F3D2E] text-[#1A1E1C] hover:text-[#0F3D2E] text-xs uppercase tracking-[0.14em] font-medium transition-colors"
                  >
                    Tra Cứu Đơn Hàng
                  </button>
                </div>

                {/* Minimal Search Bar */}
                <form
                  onSubmit={handleSearchSubmit}
                  className="max-w-md mx-auto lg:mx-0 flex items-center bg-white border border-[#E2DACB] focus-within:border-[#0F3D2E] rounded-full p-1.5 pl-4 transition-colors shadow-sm"
                >
                  <Search className="w-4 h-4 text-[#8A8F8B] shrink-0" />
                  <input
                    type="text"
                    placeholder="Tìm Bản Hẹ, Quý Phi, Chột ngọc, ni 54mm..."
                    value={searchKeyword}
                    onChange={(e) => setSearchKeyword(e.target.value)}
                    className="w-full min-w-0 px-3 py-1.5 bg-transparent text-xs sm:text-sm text-[#1A1E1C] placeholder-[#9BA09C] focus:outline-none"
                  />
                  <button
                    type="submit"
                    className="px-4 py-2 rounded-full bg-[#F4F0E8] hover:bg-[#0F3D2E] text-[#0F3D2E] hover:text-white text-xs font-medium whitespace-nowrap transition-colors shrink-0"
                  >
                    Tìm
                  </button>
                </form>
              </div>

              {/* Right Gallery Studio Visual */}
              <div className="lg:col-span-6">
                <div className="relative max-w-md mx-auto lg:max-w-none">
                  <div className="p-3 sm:p-4 bg-white border border-[#E6DFD2] rounded-[28px] shadow-[0_20px_60px_rgba(15,61,46,0.08)]">
                    <div className="relative aspect-[4/3] sm:aspect-[5/4] rounded-[20px] overflow-hidden bg-[#EDE8DD]">
                      <img
                        src="https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=1000&q=85"
                        alt="Tuyệt tác Ngọc Phỉ Thúy Bảo Các"
                        className="w-full h-full object-cover"
                      />
                      <div className="absolute inset-0 bg-gradient-to-t from-[#0F2C22]/60 via-transparent to-transparent" />
                      <div className="absolute bottom-4 left-4 right-4 sm:bottom-6 sm:left-6 sm:right-6 flex items-end justify-between text-white">
                        <div>
                          <p className="text-[10px] uppercase tracking-[0.2em] text-[#E9D5A1]">
                            Bộ Sưu Tập Độc Bản
                          </p>
                          <p className="font-serif-luxury text-lg sm:text-xl font-medium">
                            Phỉ Thúy Myanmar Loại A
                          </p>
                        </div>
                        <span className="hidden sm:inline-block px-3 py-1 rounded-full bg-white/15 backdrop-blur-md border border-white/25 text-[11px] font-medium">
                          Kèm VGC / PNJ Lab
                        </span>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>
      ) : (
        <section className="border-b border-[#EAE3D5] bg-[#F4F0E8]">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 sm:py-12 flex flex-col md:flex-row md:items-end justify-between gap-6">
            <div>
              <p className="text-[11px] uppercase tracking-[0.22em] text-[#9A702C] font-semibold">
                Maison de Jade Catalog
              </p>
              <h1 className="font-serif-luxury text-3xl sm:text-4xl font-medium text-[#1A1E1C] mt-1">
                Bộ Sưu Tập Ngọc Tuyển Chọn
              </h1>
              <p className="text-xs sm:text-sm text-[#5C645E] mt-1.5">
                Phân loại chuẩn theo dáng bản vòng, ni tay, tầm giá và cửa hàng Saler.
              </p>
            </div>
            <form
              onSubmit={handleSearchSubmit}
              className="flex items-center bg-white border border-[#DED6C7] rounded-full p-1.5 pl-4 w-full md:w-80 shadow-sm"
            >
              <Search className="w-4 h-4 text-[#8A8F8B] shrink-0" />
              <input
                type="text"
                placeholder="Tìm tên ngọc, xuất xứ, shop..."
                value={searchKeyword}
                onChange={(e) => setSearchKeyword(e.target.value)}
                className="w-full min-w-0 px-2.5 py-1 bg-transparent text-xs text-[#1A1E1C] focus:outline-none"
              />
              <button
                type="submit"
                className="px-3.5 py-1.5 rounded-full bg-[#0F3D2E] text-white text-xs font-medium shrink-0"
              >
                Lọc
              </button>
            </form>
          </div>
        </section>
      )}

      {/* CATALOG SECTION: CLEAN BANGLE TABS + COLLAPSIBLE ADVANCED FILTERS */}
      <section id="jade-catalog" className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 space-y-8">
        {/* Section Title & Filter Toggle */}
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div>
            <p className="text-[10px] uppercase tracking-[0.2em] text-[#9A702C] font-semibold">
              Phòng Trưng Bày
            </p>
            <h2 className="font-serif-luxury text-2xl sm:text-3xl font-medium text-[#1A1E1C] mt-0.5">
              Tuyệt Phẩm Đang Niêm Yết
              <span className="ml-2.5 text-sm font-sans font-normal text-[#7B827D]">
                ({products.length} tác phẩm)
              </span>
            </h2>
          </div>

          <div className="flex items-center space-x-3">
            {hasActiveFilters && (
              <button
                onClick={resetAllFilters}
                className="text-xs text-[#9A702C] hover:underline font-medium flex items-center space-x-1"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                <span>Xóa lọc</span>
              </button>
            )}
            <button
              onClick={() => setFiltersOpen(!filtersOpen)}
              className={`px-4 py-2 rounded-full text-xs font-medium border flex items-center space-x-2 transition-colors ${
                filtersOpen || hasActiveFilters
                  ? 'bg-[#0F3D2E] text-white border-[#0F3D2E]'
                  : 'bg-white text-[#1A1E1C] border-[#DDD4C4] hover:border-[#0F3D2E]'
              }`}
            >
              <SlidersHorizontal className="w-3.5 h-3.5" />
              <span>Bộ Lọc Chi Tiết</span>
              {filtersOpen ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
            </button>
          </div>
        </div>

        {/* Clean Bangle Shape Navigation Tabs (Bản Hẹ, Bản Đũa, Bản Quý Phi, Bản Tròn, Chột Vòng) */}
        <div className="border-b border-[#E5DEC9] flex items-center space-x-6 overflow-x-auto no-scrollbar">
          <button
            onClick={() => setSelectedBangleType(null)}
            className={`pb-3.5 text-xs sm:text-[13px] font-medium whitespace-nowrap border-b-2 transition-colors ${
              selectedBangleType === null
                ? 'border-[#0F3D2E] text-[#0F3D2E]'
                : 'border-transparent text-[#6B726D] hover:text-[#1A1E1C]'
            }`}
          >
            Tất Cả Dáng Bản
          </button>
          {BANGLE_TYPES.filter((b) => b.code !== 'KHAC').map((shape) => (
            <button
              key={shape.code}
              onClick={() =>
                setSelectedBangleType(selectedBangleType === shape.code ? null : shape.code)
              }
              title={shape.description}
              className={`pb-3.5 text-xs sm:text-[13px] font-medium whitespace-nowrap border-b-2 transition-colors ${
                selectedBangleType === shape.code
                  ? 'border-[#0F3D2E] text-[#0F3D2E]'
                  : 'border-transparent text-[#6B726D] hover:text-[#1A1E1C]'
              }`}
            >
              {shape.label}
            </button>
          ))}
        </div>

        {/* Collapsible Minimal Filter Panel */}
        {filtersOpen && (
          <div className="p-5 rounded-2xl bg-white border border-[#EAE3D5] shadow-sm space-y-4">
            {/* Category Pills */}
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-[11px] uppercase tracking-[0.12em] text-[#8A8F8B] font-semibold mr-1">
                Danh mục:
              </span>
              <button
                onClick={() => setSelectedCategory(null)}
                className={`px-3 py-1.5 rounded-full text-xs font-medium border transition-colors ${
                  selectedCategory === null
                    ? 'bg-[#0F3D2E] text-white border-[#0F3D2E]'
                    : 'bg-[#FAF8F4] text-[#5C645E] border-[#E5DEC9] hover:border-[#0F3D2E]'
                }`}
              >
                Tất cả
              </button>
              {categories.map((cat) => (
                <button
                  key={cat.id}
                  onClick={() => setSelectedCategory(selectedCategory === cat.id ? null : cat.id)}
                  className={`px-3 py-1.5 rounded-full text-xs font-medium border transition-colors ${
                    selectedCategory === cat.id
                      ? 'bg-[#0F3D2E] text-white border-[#0F3D2E]'
                      : 'bg-[#FAF8F4] text-[#5C645E] border-[#E5DEC9] hover:border-[#0F3D2E]'
                  }`}
                >
                  {cat.name}
                </button>
              ))}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 pt-2 border-t border-[#F1ECE2] text-xs">
              <div>
                <label className="text-[10px] uppercase tracking-[0.12em] text-[#8A8F8B] font-semibold block mb-1">
                  Cửa Hàng (Saler)
                </label>
                <select
                  value={selectedSaler}
                  onChange={(e) => setSelectedSaler(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#E2DACB] text-[#1A1E1C] focus:border-[#0F3D2E] focus:outline-none"
                >
                  <option value="">Tất cả cửa hàng</option>
                  {salers.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.shopName} ({s.salerName})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="text-[10px] uppercase tracking-[0.12em] text-[#8A8F8B] font-semibold block mb-1">
                  Khoảng Giá
                </label>
                <select
                  value={selectedPriceRange}
                  onChange={(e) => setSelectedPriceRange(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#E2DACB] text-[#1A1E1C] focus:border-[#0F3D2E] focus:outline-none"
                >
                  {PRICE_RANGES.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.label}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="text-[10px] uppercase tracking-[0.12em] text-[#8A8F8B] font-semibold block mb-1">
                  Ni Tay / Đường Kính
                </label>
                <select
                  value={selectedWristSize}
                  onChange={(e) => setSelectedWristSize(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#E2DACB] text-[#1A1E1C] focus:border-[#0F3D2E] focus:outline-none"
                >
                  <option value="">Tất cả ni tay</option>
                  {WRIST_SIZES.map((sz) => (
                    <option key={sz} value={sz.replace('mm', '')}>
                      Ni {sz}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="text-[10px] uppercase tracking-[0.12em] text-[#8A8F8B] font-semibold block mb-1">
                  Sắp Xếp
                </label>
                <select
                  value={sortBy}
                  onChange={(e) => setSortBy(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#E2DACB] text-[#1A1E1C] focus:border-[#0F3D2E] focus:outline-none"
                >
                  <option value="featured">Tuyển chọn & Mới nhất</option>
                  <option value="price_asc">Giá: Thấp đến Cao</option>
                  <option value="price_desc">Giá: Cao đến Thấp</option>
                </select>
              </div>
            </div>
          </div>
        )}

        {/* Breathable 3-Column Luxury Gallery Grid */}
        {loading ? (
          <div className="py-24 text-center space-y-3">
            <div className="w-10 h-10 mx-auto border-2 border-[#0F3D2E] border-t-transparent rounded-full animate-spin" />
            <p className="text-xs text-[#6B726D]">Đang tải bộ sưu tập ngọc quý...</p>
          </div>
        ) : products.length === 0 ? (
          <div className="py-20 text-center space-y-4 bg-white border border-[#EAE3D5] rounded-2xl p-8">
            <Sparkles className="w-8 h-8 mx-auto text-[#9A702C] opacity-70" />
            <p className="font-serif-luxury text-xl text-[#1A1E1C]">
              Không tìm thấy tác phẩm phù hợp
            </p>
            <p className="text-xs text-[#6B726D]">
              Hãy thử nới lỏng ni tay, khoảng giá hoặc chọn dáng vòng khác.
            </p>
            <button
              onClick={resetAllFilters}
              className="px-5 py-2.5 rounded-full bg-[#0F3D2E] text-white text-xs font-medium"
            >
              Xem Toàn Bộ Tác Phẩm
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-7 sm:gap-8">
            {products.map((product) => (
              <ProductCard
                key={product.id}
                product={product}
                onSelect={handleSelectProduct}
                onQuickBuy={onQuickBuy}
              />
            ))}
          </div>
        )}
      </section>

      {/* EDITORIAL MAISON STORY BANNER */}
      {!isCollectionView && (
        <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-4">
          <div className="rounded-3xl bg-[#11231C] text-[#FAF8F4] p-8 sm:p-12 lg:p-14 grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
            <div className="lg:col-span-8 space-y-4">
              <div className="inline-flex items-center space-x-2 text-[#D8B46A] text-[11px] uppercase tracking-[0.2em] font-semibold">
                <ShieldCheck className="w-4 h-4" />
                <span>Tiêu Chuẩn Giám Định Bảo Các</span>
              </div>
              <h3 className="font-serif-luxury text-2xl sm:text-3xl font-medium leading-snug">
                Mua Ngọc Không Cần Tạo Tài Khoản — Đối Soát VietQR 3 Lớp Minh Bạch
              </h3>
              <p className="text-xs sm:text-sm text-[#C8C3B8] leading-relaxed max-w-2xl">
                Quý khách có thể đặt thỉnh tác phẩm ngay chỉ với Tên, Số điện thoại và Địa chỉ. Hệ
                thống tự động tách đơn theo từng cửa hàng Saler, giữ chỗ độc bản 15 phút và xác
                thực tiền về tài khoản người bán theo thời gian thực.
              </p>
            </div>
            <div className="lg:col-span-4 flex lg:justify-end">
              <button
                onClick={() => navigate('/register')}
                className="w-full sm:w-auto px-7 py-3.5 rounded-full bg-[#C49A4B] hover:bg-[#D5AE60] text-[#11231C] text-xs uppercase tracking-[0.14em] font-semibold transition-colors"
              >
                Đăng Ký Cửa Hàng Saler
              </button>
            </div>
          </div>
        </section>
      )}
    </div>
  );
}
