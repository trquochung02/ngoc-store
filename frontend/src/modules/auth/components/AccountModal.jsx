import React, { useState, useEffect } from 'react';
import {
  X,
  User,
  Lock,
  Phone,
  Mail,
  MapPin,
  CheckCircle2,
  AlertCircle,
  Save,
} from 'lucide-react';
import { authApi } from '../api/authApi';
import { useAuth } from '../context/AuthContext';

export default function AccountModal({ isOpen, onClose }) {
  const { user, updateUser } = useAuth();
  const [tab, setTab] = useState('profile');

  const [profile, setProfile] = useState({
    fullName: '',
    email: '',
    phone: '',
    address: '',
  });
  const [pwd, setPwd] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  });

  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState(null); // { type: 'success' | 'error', text }

  useEffect(() => {
    if (isOpen && user) {
      setProfile({
        fullName: user.fullName || '',
        email: user.email || '',
        phone: user.phone || '',
        address: user.address || '',
      });
      setPwd({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setMessage(null);
      setTab('profile');
    }
  }, [isOpen, user]);

  if (!isOpen || !user) return null;

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setMessage(null);

    if (profile.phone.trim()) {
      const cleaned = profile.phone.replace(/[\s.\-()]/g, '');
      if (!/^(\+84|84|0)[0-9]{8,10}$/.test(cleaned)) {
        setMessage({
          type: 'error',
          text: 'Số điện thoại không hợp lệ (ví dụ: 0988776655 hoặc +84988776655).',
        });
        return;
      }
    }

    setSaving(true);
    try {
      const res = await authApi.updateProfile(profile);
      updateUser(res.data);
      setMessage({ type: 'success', text: 'Đã cập nhật thông tin tài khoản thành công!' });
    } catch (err) {
      setMessage({
        type: 'error',
        text: err.response?.data?.message || 'Không thể cập nhật thông tin lúc này.',
      });
    } finally {
      setSaving(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setMessage(null);

    if (pwd.newPassword.length < 6) {
      setMessage({ type: 'error', text: 'Mật khẩu mới phải có ít nhất 6 ký tự.' });
      return;
    }
    if (pwd.newPassword !== pwd.confirmPassword) {
      setMessage({ type: 'error', text: 'Xác nhận mật khẩu mới không khớp.' });
      return;
    }

    setSaving(true);
    try {
      const res = await authApi.changePassword({
        currentPassword: pwd.currentPassword,
        newPassword: pwd.newPassword,
      });
      setPwd({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setMessage({
        type: 'success',
        text: res.data?.message || 'Đổi mật khẩu thành công!',
      });
    } catch (err) {
      setMessage({
        type: 'error',
        text: err.response?.data?.message || 'Đổi mật khẩu thất bại.',
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#11231C]/60 backdrop-blur-xs">
      <div className="relative w-full max-w-lg bg-[#FAF8F4] border border-[#E5DEC9] rounded-3xl shadow-2xl overflow-hidden flex flex-col max-h-[92vh]">
        {/* Header */}
        <div className="p-5 px-6 border-b border-[#E5DEC9] flex items-center justify-between bg-white">
          <div className="flex items-center space-x-3">
            <div className="w-10 h-10 rounded-full bg-[#0F3D2E] text-[#FAF8F4] flex items-center justify-center font-semibold text-sm shrink-0">
              {(user.fullName || user.username).charAt(0).toUpperCase()}
            </div>
            <div>
              <h3 className="font-serif-luxury text-lg font-medium text-[#1A1E1C]">
                Hồ Sơ Tài Khoản
              </h3>
              <p className="text-xs text-[#6B726D]">
                @{user.username} · <span className="font-semibold text-[#9A702C]">{user.role}</span>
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

        {/* Sub-tabs */}
        <div className="px-6 pt-4 bg-[#FAF8F4] flex items-center space-x-2 border-b border-[#EAE3D5]">
          <button
            onClick={() => {
              setTab('profile');
              setMessage(null);
            }}
            className={`pb-3 px-2 text-xs font-semibold border-b-2 flex items-center space-x-1.5 transition-colors ${
              tab === 'profile'
                ? 'border-[#0F3D2E] text-[#0F3D2E]'
                : 'border-transparent text-[#6B726D] hover:text-[#1A1E1C]'
            }`}
          >
            <User className="w-3.5 h-3.5" />
            <span>Thông Tin Cá Nhân</span>
          </button>
          <button
            onClick={() => {
              setTab('password');
              setMessage(null);
            }}
            className={`pb-3 px-2 text-xs font-semibold border-b-2 flex items-center space-x-1.5 transition-colors ${
              tab === 'password'
                ? 'border-[#0F3D2E] text-[#0F3D2E]'
                : 'border-transparent text-[#6B726D] hover:text-[#1A1E1C]'
            }`}
          >
            <Lock className="w-3.5 h-3.5" />
            <span>Đổi Mật Khẩu</span>
          </button>
        </div>

        {/* Content */}
        <div className="p-6 overflow-y-auto space-y-4">
          {message && (
            <div
              className={`p-3 rounded-xl text-xs flex items-center space-x-2 border ${
                message.type === 'success'
                  ? 'bg-[#EEF5F1] border-[#C6DDD0] text-[#0F3D2E]'
                  : 'bg-red-50 border-red-200 text-red-700'
              }`}
            >
              {message.type === 'success' ? (
                <CheckCircle2 className="w-4 h-4 shrink-0" />
              ) : (
                <AlertCircle className="w-4 h-4 shrink-0" />
              )}
              <span>{message.text}</span>
            </div>
          )}

          {tab === 'profile' ? (
            <form onSubmit={handleSaveProfile} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                  <User className="w-3.5 h-3.5 text-[#0F3D2E]" />
                  <span>Họ và Tên *</span>
                </label>
                <input
                  type="text"
                  required
                  value={profile.fullName}
                  onChange={(e) => setProfile({ ...profile, fullName: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                    <Phone className="w-3.5 h-3.5 text-[#0F3D2E]" />
                    <span>Số Điện Thoại</span>
                  </label>
                  <input
                    type="tel"
                    placeholder="0988776655"
                    value={profile.phone}
                    onChange={(e) => setProfile({ ...profile, phone: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                    <Mail className="w-3.5 h-3.5 text-[#0F3D2E]" />
                    <span>Email</span>
                  </label>
                  <input
                    type="email"
                    placeholder="ten@example.com"
                    value={profile.email}
                    onChange={(e) => setProfile({ ...profile, email: e.target.value })}
                    className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                  />
                </div>
              </div>

              <div>
                <label className="block font-medium text-[#3A423D] mb-1 flex items-center space-x-1.5">
                  <MapPin className="w-3.5 h-3.5 text-[#0F3D2E]" />
                  <span>Địa Chỉ Giao Hàng Mặc Định</span>
                </label>
                <textarea
                  rows={2}
                  placeholder="Số nhà, đường, quận/huyện, tỉnh/thành..."
                  value={profile.address}
                  onChange={(e) => setProfile({ ...profile, address: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C] resize-none"
                />
              </div>

              <button
                type="submit"
                disabled={saving}
                className="w-full py-3 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-white font-semibold text-xs uppercase tracking-[0.12em] flex items-center justify-center space-x-2 transition-colors disabled:opacity-50"
              >
                <Save className="w-4 h-4" />
                <span>{saving ? 'Đang lưu...' : 'Lưu Thông Tin Cá Nhân'}</span>
              </button>
            </form>
          ) : (
            <form onSubmit={handleChangePassword} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-[#3A423D] mb-1">
                  Mật Khẩu Hiện Tại *
                </label>
                <input
                  type="password"
                  required
                  value={pwd.currentPassword}
                  onChange={(e) => setPwd({ ...pwd, currentPassword: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <div>
                <label className="block font-medium text-[#3A423D] mb-1">
                  Mật Khẩu Mới (tối thiểu 6 ký tự) *
                </label>
                <input
                  type="password"
                  required
                  minLength={6}
                  value={pwd.newPassword}
                  onChange={(e) => setPwd({ ...pwd, newPassword: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <div>
                <label className="block font-medium text-[#3A423D] mb-1">
                  Nhập Lại Mật Khẩu Mới *
                </label>
                <input
                  type="password"
                  required
                  minLength={6}
                  value={pwd.confirmPassword}
                  onChange={(e) => setPwd({ ...pwd, confirmPassword: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] focus:border-[#0F3D2E] focus:outline-none text-sm text-[#1A1E1C]"
                />
              </div>

              <button
                type="submit"
                disabled={saving}
                className="w-full py-3 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-white font-semibold text-xs uppercase tracking-[0.12em] flex items-center justify-center space-x-2 transition-colors disabled:opacity-50"
              >
                <Lock className="w-4 h-4" />
                <span>{saving ? 'Đang cập nhật...' : 'Cập Nhật Mật Khẩu'}</span>
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
