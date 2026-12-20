import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { User, Store, CreditCard, ArrowRight, ShieldAlert } from 'lucide-react';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [role, setRole] = useState('BUYER');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [address, setAddress] = useState('');

  const [shopName, setShopName] = useState('');
  const [bankName, setBankName] = useState('MBBank (Ngân hàng Quân Đội)');
  const [bankCode, setBankCode] = useState('MB');
  const [bankAccountNo, setBankAccountNo] = useState('');
  const [bankAccountName, setBankAccountName] = useState('');

  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const BANK_LIST = [
    { name: 'MBBank (Ngân hàng Quân Đội)', code: 'MB' },
    { name: 'Vietcombank', code: 'VCB' },
    { name: 'Techcombank', code: 'TCB' },
    { name: 'VietinBank', code: 'CTG' },
    { name: 'BIDV', code: 'BIDV' },
    { name: 'ACB (Á Châu)', code: 'ACB' },
    { name: 'VPBank', code: 'VPB' },
    { name: 'TPBank', code: 'TPB' },
  ];

  const handleBankChange = (e) => {
    const selected = BANK_LIST.find((b) => b.code === e.target.value);
    if (selected) {
      setBankCode(selected.code);
      setBankName(selected.name);
    }
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setLoading(true);
    try {
      const payload = {
        username: username.trim(),
        password,
        fullName: fullName.trim(),
        phone: phone.trim(),
        address: address.trim(),
        role,
        shopName: role === 'SALER' ? shopName.trim() : null,
        bankName: role === 'SALER' ? bankName : null,
        bankCode: role === 'SALER' ? bankCode : null,
        bankAccountNo: role === 'SALER' ? bankAccountNo.trim() : null,
        bankAccountName: role === 'SALER' ? bankAccountName.trim().toUpperCase() : null,
      };

      const res = await register(payload);
      navigate(res.user.role === 'SALER' ? '/saler' : '/');
    } catch (err) {
      setErrorMsg(err.response?.data?.message || err.message || 'Đăng ký thất bại');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-xl mx-auto px-4 py-12 space-y-7 pb-20">
      <div className="text-center space-y-2">
        <p className="text-[11px] uppercase tracking-[0.2em] text-[#9A702C] font-semibold">
          Gia Nhập Bảo Các
        </p>
        <h1 className="font-serif-luxury text-3xl font-medium text-[#1A1E1C]">Đăng Ký Tài Khoản</h1>
        <p className="text-xs text-[#6B726D]">
          Chọn đăng ký Hội viên mua ngọc (Buyer) hoặc mở Cửa hàng đối tác (Saler)
        </p>
      </div>

      <div className="grid grid-cols-2 p-1 rounded-full bg-[#EFEAE0] border border-[#E2DACB] max-w-sm mx-auto">
        <button
          type="button"
          onClick={() => setRole('BUYER')}
          className={`py-2 rounded-full text-xs font-semibold flex items-center justify-center space-x-1.5 transition-colors ${
            role === 'BUYER' ? 'bg-[#0F3D2E] text-white' : 'text-[#5C645E]'
          }`}
        >
          <User className="w-3.5 h-3.5" />
          <span>Người Mua</span>
        </button>
        <button
          type="button"
          onClick={() => setRole('SALER')}
          className={`py-2 rounded-full text-xs font-semibold flex items-center justify-center space-x-1.5 transition-colors ${
            role === 'SALER' ? 'bg-[#9A702C] text-white' : 'text-[#5C645E]'
          }`}
        >
          <Store className="w-3.5 h-3.5" />
          <span>Người Bán (Saler)</span>
        </button>
      </div>

      <div className="bg-white border border-[#EAE3D5] rounded-3xl p-7 sm:p-8 shadow-sm space-y-5">
        {errorMsg && (
          <div className="p-3.5 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs flex items-center space-x-2">
            <ShieldAlert className="w-4 h-4 shrink-0" />
            <span>{errorMsg}</span>
          </div>
        )}

        <form onSubmit={handleRegisterSubmit} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">
                Tên Đăng Nhập *
              </label>
              <input
                type="text"
                required
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="saler_ngocquy"
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">Mật Khẩu *</label>
              <input
                type="password"
                required
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Tối thiểu 6 ký tự"
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">Họ và Tên *</label>
              <input
                type="text"
                required
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="Nguyễn Văn Quý"
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">
                Số Điện Thoại *
              </label>
              <input
                type="tel"
                required
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="0988776655"
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[#3A423D] mb-1">
              Địa Chỉ Liên Hệ / Showroom
            </label>
            <input
              type="text"
              value={address}
              onChange={(e) => setAddress(e.target.value)}
              placeholder="79 Hàng Bạc, Hoàn Kiếm, Hà Nội"
              className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
            />
          </div>

          {role === 'SALER' && (
            <div className="pt-4 border-t border-[#EAE3D5] space-y-4">
              <div className="flex items-center space-x-2 text-[#9A702C] text-xs uppercase tracking-wider font-semibold">
                <CreditCard className="w-4 h-4" />
                <span>Tài Khoản Ngân Hàng Nhận Tiền VietQR</span>
              </div>

              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1">
                  Tên Cửa Hàng / Thương Hiệu *
                </label>
                <input
                  type="text"
                  required={role === 'SALER'}
                  value={shopName}
                  onChange={(e) => setShopName(e.target.value)}
                  placeholder="Ngọc Quý Bảo Các"
                  className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[#3A423D] mb-1">Ngân Hàng</label>
                <select
                  value={bankCode}
                  onChange={handleBankChange}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                >
                  {BANK_LIST.map((b) => (
                    <option key={b.code} value={b.code}>
                      {b.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-medium text-[#3A423D] mb-1">
                    Số Tài Khoản *
                  </label>
                  <input
                    type="text"
                    required={role === 'SALER'}
                    value={bankAccountNo}
                    onChange={(e) => setBankAccountNo(e.target.value)}
                    placeholder="0988776655"
                    className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C] font-mono"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-[#3A423D] mb-1">
                    Chủ Tài Khoản (In Hoa) *
                  </label>
                  <input
                    type="text"
                    required={role === 'SALER'}
                    value={bankAccountName}
                    onChange={(e) => setBankAccountName(e.target.value.toUpperCase())}
                    placeholder="NGUYEN VAN QUY"
                    className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C] font-mono uppercase"
                  />
                </div>
              </div>
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            className={`w-full py-3.5 rounded-full text-white font-semibold text-xs uppercase tracking-[0.12em] flex items-center justify-center space-x-2 transition-colors ${
              role === 'SALER'
                ? 'bg-[#9A702C] hover:bg-[#825C20]'
                : 'bg-[#0F3D2E] hover:bg-[#175440]'
            }`}
          >
            <span>
              {loading
                ? 'Đang tạo tài khoản...'
                : role === 'SALER'
                  ? 'Mở Cửa Hàng Người Bán'
                  : 'Hoàn Tất Đăng Ký'}
            </span>
            <ArrowRight className="w-4 h-4" />
          </button>
        </form>

        <p className="text-center text-xs text-[#6B726D]">
          Đã có tài khoản?{' '}
          <button
            onClick={() => navigate('/login')}
            className="text-[#0F3D2E] font-semibold hover:underline"
          >
            Đăng nhập ngay
          </button>
        </p>
      </div>
    </div>
  );
}
