import React, { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../modules/auth/context/AuthContext';
import { useCart } from '../../modules/order/context/CartContext';
import {
  ShoppingBag,
  LogOut,
  ShieldCheck,
  Store,
  PackageCheck,
  Menu,
  X,
  User as UserIcon,
} from 'lucide-react';

export default function Navbar({ onOpenCart, onOpenAccount }) {
  const { user, logout } = useAuth();
  const { totalCount } = useCart();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [userDropdownOpen, setUserDropdownOpen] = useState(false);

  const isPath = (p) => location.pathname === p;

  const go = (path) => {
    setMobileMenuOpen(false);
    setUserDropdownOpen(false);
    navigate(path);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <header className="sticky top-0 z-40">
      {/* Subtle Heritage Top Announcement Bar */}
      <div className="bg-[#0F2C22] text-[#E9DFC9] text-[10px] sm:text-[11px] tracking-[0.12em] uppercase py-2 px-4 text-center">
        <span className="hidden sm:inline">
          100% Ngọc Phỉ Thúy Thiên Nhiên Chuẩn A &nbsp;•&nbsp; Chứng Thư Giám Định VGC / PNJ / SJC &nbsp;•&nbsp; Bảo Hiểm Giao Hàng Toàn Quốc
        </span>
        <span className="sm:hidden">
          Ngọc Tự Nhiên Chuẩn A • Chứng Thư VGC / PNJ / SJC
        </span>
      </div>

      {/* Main Editorial Header */}
      <div className="bg-[#FAF8F4]/95 backdrop-blur-md border-b border-[#E7E0D3]">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between h-16 sm:h-20 gap-3">
            {/* Brand Wordmark */}
            <button
              type="button"
              onClick={() => go('/')}
              className="flex items-center space-x-2.5 text-left group shrink-0"
            >
              <div className="w-8 h-8 sm:w-9 sm:h-9 rounded-full border border-[#0F3D2E]/30 bg-[#0F3D2E] flex items-center justify-center shrink-0 shadow-sm">
                <span className="font-serif-luxury text-[#E9D5A1] text-sm sm:text-base font-semibold leading-none">
                  B
                </span>
              </div>
              <div className="leading-none">
                <span className="font-serif-luxury text-lg sm:text-[22px] font-semibold tracking-[0.14em] text-[#0F3D2E] block whitespace-nowrap">
                  BẢO CÁC
                </span>
                <span className="text-[8.5px] sm:text-[9.5px] uppercase tracking-[0.22em] text-[#9A702C] font-medium block whitespace-nowrap mt-1">
                  Maison de Jade
                </span>
              </div>
            </button>

            {/* Desktop Center Navigation */}
            <nav className="hidden md:flex items-center space-x-9">
              {[
                { path: '/', label: 'Trang Chủ' },
                { path: '/collection', label: 'Bộ Sưu Tập' },
                { path: '/tracking', label: 'Tra Cứu Đơn Hàng' },
              ].map((item) => (
                <button
                  key={item.path}
                  onClick={() => go(item.path)}
                  className={`text-[13px] uppercase tracking-[0.12em] font-medium whitespace-nowrap py-1 border-b transition-colors ${
                    isPath(item.path)
                      ? 'text-[#0F3D2E] border-[#9A702C]'
                      : 'text-[#5C645E] border-transparent hover:text-[#0F3D2E]'
                  }`}
                >
                  {item.label}
                </button>
              ))}
            </nav>

            {/* Right Utility Icons */}
            <div className="flex items-center space-x-2 sm:space-x-4 shrink-0">
              {/* Auth (Desktop) */}
              {user ? (
                <div className="relative">
                  <button
                    onClick={() => setUserDropdownOpen(!userDropdownOpen)}
                    className="flex items-center space-x-2 py-1.5 px-2.5 sm:px-3 rounded-full border border-[#DDD4C4] bg-white hover:border-[#0F3D2E]/40 transition-colors"
                  >
                    <div className="w-6 h-6 rounded-full bg-[#0F3D2E] text-[#FAF8F4] text-xs font-semibold flex items-center justify-center shrink-0">
                      {(user.fullName || user.username).charAt(0).toUpperCase()}
                    </div>
                    <span className="hidden sm:inline text-xs font-medium text-[#1A1E1C] max-w-[110px] truncate">
                      {user.fullName || user.username}
                    </span>
                  </button>

                  {userDropdownOpen && (
                    <div
                      className="absolute right-0 mt-2 w-56 rounded-xl bg-white border border-[#E5DEC9] shadow-xl py-2 z-50"
                      onMouseLeave={() => setUserDropdownOpen(false)}
                    >
                      <div className="px-4 py-2.5 border-b border-[#F0EAE0]">
                        <p className="text-[11px] text-[#8A8F8B]">Tài khoản</p>
                        <p className="text-xs font-semibold text-[#0F3D2E] truncate">
                          {user.fullName || user.username} · {user.role}
                        </p>
                      </div>

                      {user.role === 'ADMIN' && (
                        <button
                          onClick={() => go('/admin')}
                          className="w-full text-left px-4 py-2.5 text-xs font-medium text-[#1A1E1C] hover:bg-[#FAF8F4] flex items-center space-x-2.5"
                        >
                          <ShieldCheck className="w-4 h-4 text-[#0F3D2E]" />
                          <span>Quản Trị Hệ Thống</span>
                        </button>
                      )}

                      {(user.role === 'SALER' || user.role === 'ADMIN') && (
                        <button
                          onClick={() => go('/saler')}
                          className="w-full text-left px-4 py-2.5 text-xs font-medium text-[#1A1E1C] hover:bg-[#FAF8F4] flex items-center space-x-2.5"
                        >
                          <Store className="w-4 h-4 text-[#9A702C]" />
                          <span>Kênh Người Bán (Saler)</span>
                        </button>
                      )}

                      <button
                        onClick={() => go('/tracking')}
                        className="w-full text-left px-4 py-2.5 text-xs font-medium text-[#1A1E1C] hover:bg-[#FAF8F4] flex items-center space-x-2.5"
                      >
                        <PackageCheck className="w-4 h-4 text-[#0F3D2E]" />
                        <span>Đơn Hàng Của Tôi</span>
                      </button>

                      <button
                        onClick={() => {
                          setUserDropdownOpen(false);
                          onOpenAccount?.();
                        }}
                        className="w-full text-left px-4 py-2.5 text-xs font-medium text-[#1A1E1C] hover:bg-[#FAF8F4] flex items-center space-x-2.5"
                      >
                        <UserIcon className="w-4 h-4 text-[#9A702C]" />
                        <span>Hồ Sơ & Đổi Mật Khẩu</span>
                      </button>

                      <div className="border-t border-[#F0EAE0] my-1" />

                      <button
                        onClick={() => {
                          logout();
                          go('/');
                        }}
                        className="w-full text-left px-4 py-2 text-xs font-medium text-red-700 hover:bg-red-50 flex items-center space-x-2.5"
                      >
                        <LogOut className="w-4 h-4" />
                        <span>Đăng Xuất</span>
                      </button>
                    </div>
                  )}
                </div>
              ) : (
                <div className="hidden md:flex items-center space-x-4">
                  <button
                    onClick={() => go('/login')}
                    className="text-xs uppercase tracking-[0.12em] font-medium text-[#5C645E] hover:text-[#0F3D2E] whitespace-nowrap transition-colors"
                  >
                    Đăng Nhập
                  </button>
                  <button
                    onClick={() => go('/register')}
                    className="px-4 py-2 rounded-full text-xs uppercase tracking-[0.1em] font-medium bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] whitespace-nowrap transition-colors"
                  >
                    Đăng Ký
                  </button>
                </div>
              )}

              {/* Cart Bag Button */}
              <button
                onClick={onOpenCart}
                aria-label="Giỏ hàng"
                className="relative p-2 text-[#1A1E1C] hover:text-[#0F3D2E] transition-colors shrink-0"
              >
                <ShoppingBag className="w-5 h-5 stroke-[1.75]" />
                {totalCount > 0 && (
                  <span className="absolute top-0.5 right-0 bg-[#9A702C] text-white font-semibold text-[10px] min-w-[18px] h-[18px] px-1 rounded-full flex items-center justify-center">
                    {totalCount}
                  </span>
                )}
              </button>

              {/* Mobile Hamburger */}
              <button
                onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
                aria-label="Menu"
                className="md:hidden p-2 text-[#1A1E1C] hover:text-[#0F3D2E] shrink-0"
              >
                {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
              </button>
            </div>
          </div>

          {/* Clean Mobile Slide-down Menu */}
          {mobileMenuOpen && (
            <div className="md:hidden py-4 border-t border-[#E7E0D3] space-y-1">
              {[
                { path: '/', label: 'Trang Chủ' },
                { path: '/collection', label: 'Bộ Sưu Tập Ngọc' },
                { path: '/tracking', label: 'Tra Cứu Đơn Hàng' },
              ].map((item) => (
                <button
                  key={item.path}
                  onClick={() => go(item.path)}
                  className={`block w-full text-left px-3 py-2.5 rounded-lg text-sm font-medium ${
                    isPath(item.path)
                      ? 'bg-[#EFEAE0] text-[#0F3D2E]'
                      : 'text-[#3A423D] hover:bg-[#F4F0E8]'
                  }`}
                >
                  {item.label}
                </button>
              ))}

              {user ? (
                <div className="pt-2 mt-2 border-t border-[#E7E0D3] space-y-1">
                  {user.role === 'ADMIN' && (
                    <button
                      onClick={() => go('/admin')}
                      className="w-full text-left px-3 py-2.5 rounded-lg text-sm font-medium text-[#0F3D2E] hover:bg-[#F4F0E8] flex items-center space-x-2"
                    >
                      <ShieldCheck className="w-4 h-4" />
                      <span>Quản Trị Hệ Thống</span>
                    </button>
                  )}
                  {(user.role === 'SALER' || user.role === 'ADMIN') && (
                    <button
                      onClick={() => go('/saler')}
                      className="w-full text-left px-3 py-2.5 rounded-lg text-sm font-medium text-[#9A702C] hover:bg-[#F4F0E8] flex items-center space-x-2"
                    >
                      <Store className="w-4 h-4" />
                      <span>Kênh Người Bán (Saler)</span>
                    </button>
                  )}
                  <button
                    onClick={() => {
                      setMobileMenuOpen(false);
                      onOpenAccount?.();
                    }}
                    className="w-full text-left px-3 py-2.5 rounded-lg text-sm font-medium text-[#1A1E1C] hover:bg-[#F4F0E8] flex items-center space-x-2"
                  >
                    <UserIcon className="w-4 h-4 text-[#9A702C]" />
                    <span>Hồ Sơ & Đổi Mật Khẩu</span>
                  </button>
                  <button
                    onClick={() => {
                      logout();
                      go('/');
                    }}
                    className="w-full text-left px-3 py-2.5 rounded-lg text-sm font-medium text-red-700 hover:bg-red-50 flex items-center space-x-2"
                  >
                    <LogOut className="w-4 h-4" />
                    <span>Đăng Xuất ({user.username})</span>
                  </button>
                </div>
              ) : (
                <div className="pt-3 mt-2 border-t border-[#E7E0D3] grid grid-cols-2 gap-2.5">
                  <button
                    onClick={() => go('/login')}
                    className="py-2.5 rounded-full text-xs uppercase tracking-wider font-medium border border-[#0F3D2E] text-[#0F3D2E] flex items-center justify-center space-x-1.5"
                  >
                    <UserIcon className="w-3.5 h-3.5" />
                    <span>Đăng Nhập</span>
                  </button>
                  <button
                    onClick={() => go('/register')}
                    className="py-2.5 rounded-full text-xs uppercase tracking-wider font-medium bg-[#0F3D2E] text-[#FAF8F4]"
                  >
                    Đăng Ký
                  </button>
                </div>
              )}
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
