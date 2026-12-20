import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Lock, User, ArrowRight, ShieldAlert } from 'lucide-react';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setLoading(true);
    try {
      const res = await login(username, password);
      if (res.user.role === 'ADMIN') navigate('/admin');
      else if (res.user.role === 'SALER') navigate('/saler');
      else navigate('/');
    } catch (err) {
      setErrorMsg(err.response?.data?.message || err.message || 'Đăng nhập không thành công');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-md mx-auto px-4 py-12 sm:py-16 space-y-8">
      <div className="text-center space-y-2">
        <p className="text-[11px] uppercase tracking-[0.2em] text-[#9A702C] font-semibold">
          Bảo Các Ngọc Quý
        </p>
        <h1 className="font-serif-luxury text-3xl font-medium text-[#1A1E1C]">
          Đăng Nhập Tài Khoản
        </h1>
        <p className="text-xs text-[#6B726D]">
          Dành cho Quản trị viên, Cửa hàng đối tác (Saler) và Hội viên
        </p>
      </div>

      <div className="bg-white border border-[#EAE3D5] rounded-3xl p-7 sm:p-8 shadow-sm space-y-6">
        {errorMsg && (
          <div className="p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs flex items-center space-x-2">
            <ShieldAlert className="w-4 h-4 shrink-0" />
            <span>{errorMsg}</span>
          </div>
        )}

        <form onSubmit={handleLoginSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-[#3A423D] mb-1.5 flex items-center space-x-1.5">
              <User className="w-3.5 h-3.5 text-[#0F3D2E]" />
              <span>Tên Đăng Nhập</span>
            </label>
            <input
              type="text"
              required
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="admin, saler1, buyer1..."
              className="w-full px-4 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
            />
          </div>

          <div>
            <label className="block text-xs font-medium text-[#3A423D] mb-1.5 flex items-center space-x-1.5">
              <Lock className="w-3.5 h-3.5 text-[#0F3D2E]" />
              <span>Mật Khẩu</span>
            </label>
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="w-full px-4 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-3.5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] font-semibold text-xs uppercase tracking-[0.12em] flex items-center justify-center space-x-2 transition-colors"
          >
            <span>{loading ? 'Đang xác thực...' : 'Đăng Nhập'}</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        </form>

        <div className="pt-4 border-t border-[#F1ECE2] space-y-2.5">
          <p className="text-[10px] uppercase tracking-[0.15em] text-[#8A8F8B] font-semibold text-center">
            Tài khoản dùng thử nhanh
          </p>
          <div className="grid grid-cols-3 gap-2">
            {[
              { label: 'Admin', u: 'admin' },
              { label: 'Saler 1', u: 'saler1' },
              { label: 'Buyer 1', u: 'buyer1' },
            ].map((item) => (
              <button
                key={item.u}
                type="button"
                onClick={() => {
                  setUsername(item.u);
                  setPassword('123456');
                }}
                className="py-2 rounded-xl bg-[#FAF8F4] hover:bg-[#EFEAE0] border border-[#E5DEC9] text-xs font-medium text-[#1A1E1C] transition-colors"
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>

        <p className="text-center text-xs text-[#6B726D]">
          Chưa có tài khoản?{' '}
          <button
            onClick={() => navigate('/register')}
            className="text-[#0F3D2E] font-semibold hover:underline"
          >
            Đăng ký ngay
          </button>
        </p>
      </div>
    </div>
  );
}
