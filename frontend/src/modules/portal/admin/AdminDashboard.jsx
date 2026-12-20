import React, { useState, useEffect } from 'react';
import {
  ShieldCheck,
  Users,
  Package,
  CreditCard,
  Power,
  Activity,
  Gem,
  FolderTree,
  Plus,
  Trash2,
  Eye,
  EyeOff,
  Edit3,
  RefreshCw,
  Search,
  Database,
  Zap,
  Radio,
  Trash,
  CheckCircle2,
  Bell,
  Image as ImageIcon,
} from 'lucide-react';
import { authApi } from '../../auth/api/authApi';
import { catalogApi } from '../../catalog/api/catalogApi';
import { orderApi } from '../../order/api/orderApi';
import { paymentApi } from '../../payment/api/paymentApi';
import { notificationApi } from '../../notification/api/notificationApi';
import { getBangleLabel } from '../../catalog/utils/bangleTypes';

export default function AdminDashboard() {
  const [activeTab, setActiveTab] = useState('overview');
  const [stats, setStats] = useState(null);
  const [users, setUsers] = useState([]);
  const [products, setProducts] = useState([]);
  const [categories, setCategories] = useState([]);
  const [orders, setOrders] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [infraStatus, setInfraStatus] = useState(null);
  const [recentNotifications, setRecentNotifications] = useState([]);
  const [clearingCache, setClearingCache] = useState(false);
  const [cacheNotice, setCacheNotice] = useState('');
  const [loading, setLoading] = useState(false);

  const [userQuery, setUserQuery] = useState('');
  const [productQuery, setProductQuery] = useState('');
  const [orderQuery, setOrderQuery] = useState('');

  const [editingCat, setEditingCat] = useState(null);
  const [catForm, setCatForm] = useState({ name: '', description: '', imageUrl: '' });

  useEffect(() => {
    fetchDashboardData();
  }, []);

  const fetchDashboardData = async () => {
    setLoading(true);
    try {
      const [statsRes, usersRes, productsRes, categoriesRes, ordersRes, txRes, infraRes, notifRes] = await Promise.all([
        orderApi.getAdminDashboard(),
        authApi.getAdminUsers(),
        catalogApi.getAdminProducts(),
        catalogApi.getCategories(),
        orderApi.getAdminOrders(),
        paymentApi.getAdminTransactions(),
        authApi.getAdminInfraStatus().catch(() => ({ data: null })),
        notificationApi.getRecentEvents(8).catch(() => ({ data: [] })),
      ]);
      setStats(statsRes.data);
      setUsers(usersRes.data);
      setProducts(productsRes.data);
      setCategories(categoriesRes.data);
      setOrders(ordersRes.data);
      setTransactions(txRes.data);
      setInfraStatus(infraRes.data);
      setRecentNotifications(Array.isArray(notifRes.data) ? notifRes.data : []);
    } catch (err) {
      console.error('Error fetching admin data', err);
    } finally {
      setLoading(false);
    }
  };

  const handleClearRedisCache = async () => {
    setClearingCache(true);
    setCacheNotice('');
    try {
      const res = await authApi.clearRedisCache();
      setCacheNotice(res.data?.message || 'Đã xóa cache Redis thành công!');
      const infraRes = await authApi.getAdminInfraStatus().catch(() => ({ data: null }));
      if (infraRes.data) setInfraStatus(infraRes.data);
    } catch (err) {
      alert('Lỗi xóa cache Redis: ' + (err.response?.data?.message || err.message));
    } finally {
      setClearingCache(false);
    }
  };

  const handleToggleUser = async (userId) => {
    try {
      const res = await authApi.toggleAdminUserStatus(userId);
      setUsers((prev) => prev.map((u) => (u.id === userId ? res.data : u)));
    } catch (err) {
      alert('Lỗi cập nhật: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleToggleProductStatus = async (product) => {
    const nextStatus = product.status === 'ACTIVE' ? 'HIDDEN' : 'ACTIVE';
    try {
      const res = await catalogApi.updateAdminProductStatus(product.id, nextStatus);
      setProducts((prev) => prev.map((p) => (p.id === product.id ? res.data : p)));
    } catch (err) {
      alert('Lỗi cập nhật sản phẩm: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleDeleteProduct = async (productId) => {
    if (!window.confirm('Xác nhận xóa tác phẩm ngọc này?')) return;
    try {
      await catalogApi.deleteAdminProduct(productId);
      setProducts((prev) => prev.filter((p) => p.id !== productId));
    } catch (err) {
      alert('Lỗi xóa sản phẩm: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleSaveCategory = async (e) => {
    e.preventDefault();
    try {
      if (editingCat) {
        const res = await catalogApi.updateCategory(editingCat.id, catForm);
        setCategories((prev) => prev.map((c) => (c.id === editingCat.id ? res.data : c)));
      } else {
        const res = await catalogApi.createCategory(catForm);
        setCategories((prev) => [...prev, res.data]);
      }
      setEditingCat(null);
      setCatForm({ name: '', description: '', imageUrl: '' });
    } catch (err) {
      alert('Lỗi lưu danh mục: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleDeleteCategory = async (id) => {
    if (!window.confirm('Xóa danh mục này?')) return;
    try {
      await catalogApi.deleteCategory(id);
      setCategories((prev) => prev.filter((c) => c.id !== id));
    } catch (err) {
      alert(err.response?.data?.message || 'Không thể xóa danh mục!');
    }
  };

  const formatPrice = (val) =>
    new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val || 0);

  const txStatusBadge = (status) => {
    switch (status) {
      case 'MATCHED':
        return 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]';
      case 'PARTIAL':
        return 'bg-[#EFF3F8] text-[#284B6E] border-[#CBD8E6]';
      case 'OVERPAID':
        return 'bg-[#F8F0F4] text-[#7A3555] border-[#E4CBD8]';
      case 'ACCOUNT_MISMATCH':
        return 'bg-red-50 text-red-700 border-red-200';
      default:
        return 'bg-[#FBF4E4] text-[#8C621D] border-[#E5D2AE]';
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8 pb-20">
      {/* Header */}
      <div className="bg-white border border-[#EAE3D5] rounded-3xl p-6 sm:p-8 flex flex-col sm:flex-row sm:items-center justify-between gap-4 shadow-xs">
        <div className="flex items-center space-x-4">
          <div className="w-14 h-14 rounded-2xl bg-[#EEF5F1] border border-[#C6DDD0] flex items-center justify-center text-[#0F3D2E] shrink-0">
            <ShieldCheck className="w-7 h-7" />
          </div>
          <div>
            <span className="text-[10px] font-semibold text-[#9A702C] uppercase tracking-[0.16em] block">
              Quản Trị Hệ Thống (Admin)
            </span>
            <h1 className="font-serif-luxury text-2xl font-medium text-[#1A1E1C]">
              Bảo Các Ngọc Quý — Platform Governance
            </h1>
            <p className="text-xs text-[#6B726D] mt-0.5">
              Giám sát toàn sàn: tài khoản, kiểm duyệt ngọc, danh mục, đơn hàng & nhật ký ngân hàng
            </p>
          </div>
        </div>

        <button
          onClick={fetchDashboardData}
          disabled={loading}
          className="px-4 py-2.5 rounded-full bg-[#F4F0E8] hover:bg-[#EAE3D5] border border-[#DED6C7] text-[#0F3D2E] text-xs font-semibold flex items-center space-x-1.5 self-start sm:self-auto"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Làm Mới</span>
        </button>
      </div>

      {/* Tabs */}
      <div className="flex items-center space-x-2 border-b border-[#E5DEC9] pb-2 overflow-x-auto no-scrollbar">
        {[
          { id: 'overview', label: 'Tổng Quan', icon: Activity },
          { id: 'users', label: `Tài Khoản (${users.length})`, icon: Users },
          { id: 'products', label: `Kiểm Duyệt (${products.length})`, icon: Gem },
          { id: 'categories', label: `Danh Mục (${categories.length})`, icon: FolderTree },
          { id: 'orders', label: `Đơn Hàng (${orders.length})`, icon: Package },
          { id: 'transactions', label: `Đối Soát NH (${transactions.length})`, icon: CreditCard },
        ].map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            onClick={() => setActiveTab(id)}
            className={`px-4 py-2 rounded-full text-xs font-semibold transition-colors flex items-center space-x-1.5 whitespace-nowrap ${
              activeTab === id ? 'bg-[#0F3D2E] text-white' : 'text-[#5C645E] hover:bg-[#EFEAE0]'
            }`}
          >
            <Icon className="w-3.5 h-3.5" />
            <span>{label}</span>
          </button>
        ))}
      </div>

      {/* TAB 1: OVERVIEW */}
      {activeTab === 'overview' && stats && (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
            {[
              { label: 'Tổng Doanh Số Sàn (GMV)', val: formatPrice(stats.totalRevenue), sub: 'Đã xác thực tiền về' },
              { label: 'Tổng Đơn Hàng', val: `${stats.totalOrders} đơn`, sub: `${stats.paidOrders} đã thu · ${stats.pendingOrders} chờ` },
              { label: 'Cửa Hàng Đối Tác (Saler)', val: `${stats.salersCount} shop`, sub: `${stats.buyersCount} hội viên` },
              { label: 'Tác Phẩm Đang Niêm Yết', val: `${stats.totalProducts} tác phẩm`, sub: `${categories.length} danh mục` },
            ].map((c) => (
              <div key={c.label} className="bg-white border border-[#EAE3D5] rounded-2xl p-6 space-y-1.5 shadow-xs">
                <span className="text-[10px] uppercase tracking-wider font-semibold text-[#8A8F8B]">
                  {c.label}
                </span>
                <p className="font-serif-luxury text-2xl font-semibold text-[#0F3D2E]">{c.val}</p>
                <span className="text-[11px] text-[#6B726D]">{c.sub}</span>
              </div>
            ))}
          </div>

          {/* Live Infrastructure Telemetry Panel (MySQL · Redis · Kafka) */}
          {infraStatus && (
            <div className="bg-white border border-[#EAE3D5] rounded-3xl p-6 space-y-5 shadow-xs">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-[#F1ECE2]">
                <div>
                  <span className="text-[10px] uppercase tracking-[0.16em] font-semibold text-[#9A702C]">
                    Giám Sát Hạ Tầng Trực Tiếp
                  </span>
                  <h2 className="font-serif-luxury text-xl font-medium text-[#1A1E1C]">
                    Trạng Thái MySQL · Redis Cache · Apache Kafka
                  </h2>
                </div>
                <button
                  onClick={handleClearRedisCache}
                  disabled={clearingCache || infraStatus.redis?.status !== 'UP'}
                  className="px-4 py-2 rounded-full bg-[#FBF4E4] hover:bg-[#F3E5C5] border border-[#E5D2AE] text-[#7A5416] text-xs font-semibold flex items-center space-x-1.5 disabled:opacity-50 self-start sm:self-auto"
                >
                  <Trash className="w-3.5 h-3.5" />
                  <span>{clearingCache ? 'Đang dọn...' : 'Xóa Cache Redis'}</span>
                </button>
              </div>

              {cacheNotice && (
                <div className="p-3 rounded-xl bg-[#EEF5F1] border border-[#C6DDD0] text-[#0F3D2E] text-xs flex items-center space-x-2">
                  <CheckCircle2 className="w-4 h-4 shrink-0" />
                  <span>{cacheNotice}</span>
                </div>
              )}

              <div className="grid grid-cols-1 md:grid-cols-3 gap-4 text-xs">
                {/* MySQL Card */}
                <div className="p-4 rounded-2xl bg-[#FAF8F4] border border-[#EAE3D5] space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-[#1A1E1C] flex items-center space-x-2">
                      <Database className="w-4 h-4 text-[#0F3D2E]" />
                      <span>MySQL 8.0</span>
                    </span>
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-[#EEF5F1] text-[#0F3D2E] border border-[#C6DDD0]">
                      {infraStatus.mysql?.status || 'UP'}
                    </span>
                  </div>
                  <p className="text-[#6B726D]">
                    Cơ sở dữ liệu giao dịch chính (InnoDB).
                  </p>
                  <div className="pt-1 text-[11px] text-[#3A423D] font-mono">
                    Sản phẩm: <strong>{infraStatus.mysql?.products ?? 0}</strong> · Đơn hàng:{' '}
                    <strong>{infraStatus.mysql?.orders ?? 0}</strong>
                  </div>
                </div>

                {/* Redis Card */}
                <div className="p-4 rounded-2xl bg-[#FAF8F4] border border-[#EAE3D5] space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-[#1A1E1C] flex items-center space-x-2">
                      <Zap className="w-4 h-4 text-[#9A702C]" />
                      <span>Redis 7 Cache</span>
                    </span>
                    <span
                      className={`px-2.5 py-0.5 rounded-full text-[10px] font-semibold border ${
                        infraStatus.redis?.status === 'UP'
                          ? 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]'
                          : 'bg-[#FBF4E4] text-[#8C621D] border-[#E5D2AE]'
                      }`}
                    >
                      {infraStatus.redis?.status || 'DISABLED'}
                    </span>
                  </div>
                  <p className="text-[#6B726D]">
                    Cache danh mục, polling VietQR & chống trùng Webhook SETNX.
                  </p>
                  <div className="pt-1 text-[11px] text-[#3A423D] font-mono">
                    Độ trễ: <strong>{infraStatus.redis?.latencyMs ?? '—'}ms</strong> · Keys:{' '}
                    <strong>{infraStatus.redis?.cachedKeys ?? 0}</strong>
                  </div>
                </div>

                {/* Kafka Card */}
                <div className="p-4 rounded-2xl bg-[#FAF8F4] border border-[#EAE3D5] space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-[#1A1E1C] flex items-center space-x-2">
                      <Radio className="w-4 h-4 text-[#0F3D2E]" />
                      <span>Apache Kafka (KRaft)</span>
                    </span>
                    <span
                      className={`px-2.5 py-0.5 rounded-full text-[10px] font-semibold border ${
                        infraStatus.kafka?.status === 'UP'
                          ? 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]'
                          : 'bg-[#FBF4E4] text-[#8C621D] border-[#E5D2AE]'
                      }`}
                    >
                      {infraStatus.kafka?.status || 'DISABLED'}
                    </span>
                  </div>
                  <p className="text-[#6B726D]">
                    Hàng đợi sự kiện đơn hàng, thanh toán & vận đơn bất đồng bộ.
                  </p>
                  <div className="pt-1 text-[11px] text-[#3A423D] font-mono">
                    Phát: <strong>{infraStatus.kafka?.publishedEvents ?? 0}</strong> · Xử lý:{' '}
                    <strong>{infraStatus.kafka?.consumedEvents ?? 0}</strong>
                    {infraStatus.kafka?.lastEventTopic && (
                      <span className="block text-[10px] text-[#6B726D] truncate mt-0.5">
                        Gần nhất: {infraStatus.kafka.lastEventTopic}
                      </span>
                    )}
                  </div>
                </div>
              </div>

              {/* Extracted Microservices Telemetry (All 6 Bounded Contexts) */}
              {infraStatus.microservices && (
                <div className="pt-4 border-t border-[#F1ECE2] space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] uppercase tracking-[0.16em] font-semibold text-[#9A702C]">
                      Bản Đồ Microservices ({infraStatus.architecture === 'FULL_MICROSERVICES' ? '6/6 Dịch Vụ Độc Lập' : 'Chế Độ Chuyển Đổi Strangler Fig'})
                    </span>
                    <span className="text-[11px] text-[#6B726D]">
                      Định tuyến qua Nginx API Gateway
                    </span>
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3.5 text-xs">
                    {[
                      {
                        key: 'authService',
                        name: 'auth-service (:8081)',
                        desc: 'Danh tính, JWT, cấu hình STK Saler & khóa tài khoản Redis.',
                        meta: (s) => `Users: ${s?.totalUsers ?? '—'} · Salers: ${s?.salersCount ?? '—'}`,
                      },
                      {
                        key: 'catalogService',
                        name: 'catalog-service (:8082)',
                        desc: 'Sản phẩm, dáng vòng, danh mục, Redis cache & giữ/hoàn kho.',
                        meta: (s) => `SP: ${s?.products ?? '—'} · Danh mục: ${s?.categories ?? '—'}`,
                      },
                      {
                        key: 'paymentService',
                        name: 'payment-service (:8083)',
                        desc: 'VietQR, Webhook SePay/Casso 3 lớp, Redis SETNX & sổ cái NH.',
                        meta: (s) => `Giao dịch: ${s?.transactionsLogged ?? '—'}`,
                      },
                      {
                        key: 'mediaService',
                        name: 'media-service (:8084)',
                        desc: 'Upload ảnh/video soi ngọc, xác thực JWT Stateless.',
                        meta: (s) => `Tệp: ${s?.storedFiles ?? 0} (${s?.totalSizeMb ?? 0} MB)`,
                      },
                      {
                        key: 'notificationService',
                        name: 'notification-service (:8085)',
                        desc: 'Lắng nghe Kafka độc lập, gửi Telegram Bot & nhật ký sự kiện.',
                        meta: (s) => `Đã xử lý: ${s?.consumedEvents ?? 0} · TG: ${s?.telegramConfigured ? 'ON' : 'LOG'}`,
                      },
                      {
                        key: 'orderService',
                        name: 'order-service (:8086)',
                        desc: 'Tách đơn đa Saler, Saga bù trừ kho, lịch 15p & phát Kafka.',
                        meta: (s) => `Đơn: ${s?.orders ?? '—'} · Kafka gửi: ${s?.publishedEvents ?? 0}`,
                      },
                    ]
                      .filter((item) => infraStatus.microservices[item.key])
                      .map((item) => {
                        const svc = infraStatus.microservices[item.key];
                        const st = svc?.status || 'UNKNOWN';
                        return (
                          <div key={item.key} className="p-4 rounded-2xl bg-[#FAF8F4] border border-[#EAE3D5] space-y-1.5">
                            <div className="flex items-center justify-between gap-2">
                              <span className="font-semibold text-[#1A1E1C] truncate">{item.name}</span>
                              <span
                                className={`px-2 py-0.5 rounded-full text-[10px] font-semibold border shrink-0 ${
                                  st === 'UP'
                                    ? 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]'
                                    : st === 'EMBEDDED'
                                      ? 'bg-[#F4F0E8] text-[#5C645E] border-[#DED6C7]'
                                      : 'bg-red-50 text-red-700 border-red-200'
                                }`}
                              >
                                {st}
                              </span>
                            </div>
                            <p className="text-[11px] text-[#6B726D] leading-relaxed">{item.desc}</p>
                            <div className="pt-0.5 text-[11px] text-[#3A423D] font-mono">{item.meta(svc)}</div>
                          </div>
                        );
                      })}
                  </div>
                </div>
              )}

              {/* Live Kafka Event Feed from notification-service (:8085) */}
              {recentNotifications.length > 0 && (
                <div className="pt-4 border-t border-[#F1ECE2] space-y-2.5">
                  <span className="text-[10px] uppercase tracking-[0.16em] font-semibold text-[#9A702C] flex items-center space-x-1.5">
                    <Bell className="w-3.5 h-3.5" />
                    <span>Nhật Ký Sự Kiện Kafka Gần Nhất (notification-service)</span>
                  </span>
                  <div className="space-y-1.5 max-h-48 overflow-y-auto text-[11px]">
                    {recentNotifications.map((ev, idx) => (
                      <div
                        key={`${ev.orderCode}-${idx}`}
                        className="px-3.5 py-2 rounded-xl bg-[#FAF8F4] border border-[#EAE3D5] flex flex-col sm:flex-row sm:items-center justify-between gap-1"
                      >
                        <span className="text-[#1A1E1C] font-medium">{ev.summary}</span>
                        <span className="text-[10px] font-mono text-[#8A8F8B] shrink-0">
                          {ev.topic}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      )}

      {/* TAB 2: USERS */}
      {activeTab === 'users' && (
        <div className="space-y-3">
          <div className="flex items-center bg-white border border-[#DED6C7] rounded-full px-4 py-2 max-w-sm shadow-xs">
            <Search className="w-4 h-4 text-[#8A8F8B] shrink-0" />
            <input
              type="text"
              placeholder="Tìm username, họ tên, SĐT, tên shop..."
              value={userQuery}
              onChange={(e) => setUserQuery(e.target.value)}
              className="w-full px-2.5 bg-transparent text-xs text-[#1A1E1C] focus:outline-none"
            />
          </div>
          <div className="overflow-x-auto rounded-2xl border border-[#EAE3D5] bg-white shadow-xs">
            <table className="w-full text-left text-xs text-[#3A423D]">
              <thead className="bg-[#F4F0E8] uppercase tracking-wider text-[10px] text-[#6B726D] border-b border-[#EAE3D5]">
                <tr>
                  <th className="p-4">ID / Username</th>
                  <th className="p-4">Họ Tên & Liên Hệ</th>
                  <th className="p-4">Vai Trò</th>
                  <th className="p-4">Cửa Hàng & Ngân Hàng</th>
                  <th className="p-4">Trạng Thái</th>
                  <th className="p-4">Thao Tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#F1ECE2]">
                {users
                  .filter((u) => {
                    const q = userQuery.trim().toLowerCase();
                    if (!q) return true;
                    return [u.username, u.fullName, u.phone, u.email, u.shopName, u.role]
                      .filter(Boolean)
                      .some((v) => String(v).toLowerCase().includes(q));
                  })
                  .map((u) => (
                <tr key={u.id} className="hover:bg-[#FAF8F4]">
                  <td className="p-4 font-mono font-semibold text-[#1A1E1C]">
                    #{u.id} {u.username}
                  </td>
                  <td className="p-4">
                    <div className="font-semibold text-[#1A1E1C]">{u.fullName || '—'}</div>
                    <div className="text-[11px] text-[#6B726D]">{u.phone || u.email || '—'}</div>
                  </td>
                  <td className="p-4">
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-[#F4F0E8] text-[#0F3D2E] border border-[#E5DEC9]">
                      {u.role}
                    </span>
                  </td>
                  <td className="p-4">
                    {u.role === 'SALER' ? (
                      <div>
                        <div className="font-semibold text-[#0F3D2E]">{u.shopName}</div>
                        <div className="text-[11px] text-[#6B726D] font-mono">
                          {u.bankCode}: {u.bankAccountNo} ({u.bankAccountName})
                        </div>
                      </div>
                    ) : (
                      '—'
                    )}
                  </td>
                  <td className="p-4">
                    <span
                      className={`px-2.5 py-0.5 rounded-full text-[10px] font-semibold border ${
                        u.active
                          ? 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]'
                          : 'bg-red-50 text-red-700 border-red-200'
                      }`}
                    >
                      {u.active ? 'Hoạt động' : 'Tạm khóa'}
                    </span>
                  </td>
                  <td className="p-4">
                    {u.role !== 'ADMIN' && (
                      <button
                        onClick={() => handleToggleUser(u.id)}
                        className={`px-2.5 py-1 rounded-full text-[11px] font-semibold flex items-center space-x-1 ${
                          u.active
                            ? 'bg-red-50 hover:bg-red-100 text-red-700'
                            : 'bg-[#EEF5F1] hover:bg-[#DDECE4] text-[#0F3D2E]'
                        }`}
                      >
                        <Power className="w-3 h-3" />
                        <span>{u.active ? 'Khóa' : 'Mở khóa'}</span>
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          </div>
        </div>
      )}

      {/* TAB 3: PRODUCTS MODERATION */}
      {activeTab === 'products' && (
        <div className="space-y-3">
          <div className="flex items-center bg-white border border-[#DED6C7] rounded-full px-4 py-2 max-w-sm shadow-xs">
            <Search className="w-4 h-4 text-[#8A8F8B] shrink-0" />
            <input
              type="text"
              placeholder="Tìm tên tác phẩm, dáng bản, cửa hàng..."
              value={productQuery}
              onChange={(e) => setProductQuery(e.target.value)}
              className="w-full px-2.5 bg-transparent text-xs text-[#1A1E1C] focus:outline-none"
            />
          </div>
          <div className="overflow-x-auto rounded-2xl border border-[#EAE3D5] bg-white shadow-xs">
            <table className="w-full text-left text-xs text-[#3A423D]">
              <thead className="bg-[#F4F0E8] uppercase tracking-wider text-[10px] text-[#6B726D] border-b border-[#EAE3D5]">
                <tr>
                  <th className="p-4">Tác Phẩm</th>
                  <th className="p-4">Dáng Bản & Ni</th>
                  <th className="p-4">Cửa Hàng</th>
                  <th className="p-4">Giá & Kho</th>
                  <th className="p-4">Trạng Thái</th>
                  <th className="p-4">Kiểm Duyệt</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#F1ECE2]">
                {products
                  .filter((p) => {
                    const q = productQuery.trim().toLowerCase();
                    if (!q) return true;
                    return [p.name, p.shopName, p.salerName, p.categoryName, getBangleLabel(p.bangleType), p.wristSize]
                      .filter(Boolean)
                      .some((v) => String(v).toLowerCase().includes(q));
                  })
                  .map((p) => (
                <tr key={p.id} className="hover:bg-[#FAF8F4]">
                  <td className="p-4 flex items-center space-x-3">
                    <img
                      src={p.primaryImageUrl || p.imageUrls?.[0]}
                      alt=""
                      className="w-11 h-11 rounded-xl object-cover shrink-0 border border-[#EAE3D5]"
                    />
                    <div>
                      <div className="font-semibold text-[#1A1E1C] max-w-xs truncate">{p.name}</div>
                      <div className="text-[10px] text-[#6B726D]">{p.categoryName}</div>
                    </div>
                  </td>
                  <td className="p-4">
                    <span className="font-semibold text-[#9A702C]">{getBangleLabel(p.bangleType) || '—'}</span>
                    {p.wristSize && <div className="text-[10px] text-[#6B726D]">{p.wristSize}</div>}
                  </td>
                  <td className="p-4">
                    <div className="font-semibold text-[#0F3D2E]">{p.shopName}</div>
                    <div className="text-[10px] text-[#6B726D]">{p.salerName}</div>
                  </td>
                  <td className="p-4">
                    <div className="font-semibold text-[#1A1E1C]">{formatPrice(p.price)}</div>
                    <div className="text-[10px] text-[#6B726D]">Kho: {p.stock}</div>
                  </td>
                  <td className="p-4">
                    <span
                      className={`px-2.5 py-0.5 rounded-full text-[10px] font-semibold border ${
                        p.status === 'ACTIVE'
                          ? 'bg-[#EEF5F1] text-[#0F3D2E] border-[#C6DDD0]'
                          : 'bg-[#F4F0E8] text-[#6B726D] border-[#DED6C7]'
                      }`}
                    >
                      {p.status}
                    </span>
                  </td>
                  <td className="p-4">
                    <div className="flex items-center space-x-1.5">
                      <button
                        onClick={() => handleToggleProductStatus(p)}
                        className="px-2.5 py-1 rounded-full bg-[#F4F0E8] hover:bg-[#EAE3D5] text-[#0F3D2E] text-[11px] font-semibold flex items-center space-x-1"
                      >
                        {p.status === 'ACTIVE' ? <EyeOff className="w-3 h-3" /> : <Eye className="w-3 h-3" />}
                        <span>{p.status === 'ACTIVE' ? 'Ẩn' : 'Hiện'}</span>
                      </button>
                      <button
                        onClick={() => handleDeleteProduct(p.id)}
                        className="p-1.5 rounded-full bg-red-50 hover:bg-red-100 text-red-700"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          </div>
        </div>
      )}

      {/* TAB 4: CATEGORIES */}
      {activeTab === 'categories' && (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <form
            onSubmit={handleSaveCategory}
            className="bg-white border border-[#EAE3D5] rounded-2xl p-6 space-y-4 h-fit shadow-xs text-xs"
          >
            <h3 className="font-serif-luxury text-lg font-medium text-[#1A1E1C] flex items-center space-x-2">
              <Plus className="w-4 h-4 text-[#0F3D2E]" />
              <span>{editingCat ? 'Cập Nhật Danh Mục' : 'Thêm Danh Mục Mới'}</span>
            </h3>
            <div>
              <label className="block font-medium text-[#3A423D] mb-1">Tên Danh Mục *</label>
              <input
                type="text"
                required
                value={catForm.name}
                onChange={(e) => setCatForm({ ...catForm, name: e.target.value })}
                className="w-full px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#DED6C7]"
              />
            </div>
            <div>
              <label className="block font-medium text-[#3A423D] mb-1">Mô Tả</label>
              <textarea
                rows={3}
                value={catForm.description}
                onChange={(e) => setCatForm({ ...catForm, description: e.target.value })}
                className="w-full px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] resize-none"
              />
            </div>
            <div className="flex gap-2">
              <button
                type="submit"
                className="flex-1 py-2.5 rounded-full bg-[#0F3D2E] text-white font-semibold"
              >
                {editingCat ? 'Lưu Thay Đổi' : 'Tạo Danh Mục'}
              </button>
              {editingCat && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingCat(null);
                    setCatForm({ name: '', description: '', imageUrl: '' });
                  }}
                  className="px-4 py-2.5 rounded-full bg-[#F4F0E8] text-[#5C645E] font-medium"
                >
                  Hủy
                </button>
              )}
            </div>
          </form>

          <div className="lg:col-span-2 space-y-3">
            {categories.map((cat) => (
              <div
                key={cat.id}
                className="p-4 rounded-2xl bg-white border border-[#EAE3D5] flex items-center justify-between gap-4 shadow-xs"
              >
                <div>
                  <h4 className="font-semibold text-[#1A1E1C] text-sm">
                    #{cat.id} {cat.name}
                  </h4>
                  <p className="text-xs text-[#6B726D] mt-0.5">{cat.description}</p>
                </div>
                <div className="flex items-center space-x-1.5 shrink-0">
                  <button
                    onClick={() => {
                      setEditingCat(cat);
                      setCatForm({ name: cat.name || '', description: cat.description || '', imageUrl: cat.imageUrl || '' });
                    }}
                    className="p-2 rounded-full bg-[#F4F0E8] hover:bg-[#EAE3D5] text-[#0F3D2E]"
                  >
                    <Edit3 className="w-3.5 h-3.5" />
                  </button>
                  <button
                    onClick={() => handleDeleteCategory(cat.id)}
                    className="p-2 rounded-full bg-red-50 hover:bg-red-100 text-red-700"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 5: ORDERS */}
      {activeTab === 'orders' && (
        <div className="space-y-3">
          <div className="flex items-center bg-white border border-[#DED6C7] rounded-full px-4 py-2 max-w-sm shadow-xs">
            <Search className="w-4 h-4 text-[#8A8F8B] shrink-0" />
            <input
              type="text"
              placeholder="Tìm mã đơn NGOC, tên khách, SĐT, shop..."
              value={orderQuery}
              onChange={(e) => setOrderQuery(e.target.value)}
              className="w-full px-2.5 bg-transparent text-xs text-[#1A1E1C] focus:outline-none"
            />
          </div>
          <div className="overflow-x-auto rounded-2xl border border-[#EAE3D5] bg-white shadow-xs">
            <table className="w-full text-left text-xs text-[#3A423D]">
              <thead className="bg-[#F4F0E8] uppercase tracking-wider text-[10px] text-[#6B726D] border-b border-[#EAE3D5]">
                <tr>
                  <th className="p-4">Mã Đơn</th>
                  <th className="p-4">Khách Hàng</th>
                  <th className="p-4">Saler</th>
                  <th className="p-4">Tổng / Đã Thu</th>
                  <th className="p-4">Thanh Toán</th>
                  <th className="p-4">Vận Chuyển</th>
                  <th className="p-4">Thời Gian</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#F1ECE2]">
                {orders
                  .filter((ord) => {
                    const q = orderQuery.trim().toLowerCase();
                    if (!q) return true;
                    return [ord.orderCode, ord.customerName, ord.customerPhone, ord.shopName, ord.paymentStatus, ord.shippingStatus]
                      .filter(Boolean)
                      .some((v) => String(v).toLowerCase().includes(q));
                  })
                  .map((ord) => (
                <tr key={ord.id} className="hover:bg-[#FAF8F4]">
                  <td className="p-4 font-mono font-bold text-[#0F3D2E]">{ord.orderCode}</td>
                  <td className="p-4">
                    <div className="font-semibold text-[#1A1E1C]">{ord.customerName}</div>
                    <div className="text-[11px] text-[#6B726D]">{ord.customerPhone}</div>
                  </td>
                  <td className="p-4">
                    <div className="font-semibold text-[#0F3D2E]">{ord.shopName}</div>
                    <div className="text-[10px] text-[#6B726D] font-mono">{ord.bankAccountNo}</div>
                  </td>
                  <td className="p-4">
                    <div className="font-semibold text-[#1A1E1C]">{formatPrice(ord.totalAmount)}</div>
                    {Number(ord.paidAmount) > 0 && (
                      <div className="text-[10px] text-[#0F3D2E]">Thu: {formatPrice(ord.paidAmount)}</div>
                    )}
                  </td>
                  <td className="p-4">
                    <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-[#F4F0E8] text-[#0F3D2E] border border-[#E5DEC9]">
                      {ord.paymentStatus}
                    </span>
                  </td>
                  <td className="p-4">
                    <div className="font-medium">{ord.shippingStatus}</div>
                    {ord.trackingNumber && (
                      <div className="text-[10px] text-[#9A702C] font-mono">
                        {ord.shippingCarrier}: {ord.trackingNumber}
                      </div>
                    )}
                  </td>
                  <td className="p-4 text-[#6B726D] text-[11px]">
                    {new Date(ord.createdAt).toLocaleString('vi-VN')}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          </div>
        </div>
      )}

      {/* TAB 6: TRANSACTIONS */}
      {activeTab === 'transactions' && (
        <div className="overflow-x-auto rounded-2xl border border-[#EAE3D5] bg-white shadow-xs">
          <table className="w-full text-left text-xs text-[#3A423D]">
            <thead className="bg-[#F4F0E8] uppercase tracking-wider text-[10px] text-[#6B726D] border-b border-[#EAE3D5]">
              <tr>
                <th className="p-4">ID / Cổng</th>
                <th className="p-4">Mã Đơn</th>
                <th className="p-4">Đối Soát</th>
                <th className="p-4">Số Tiền</th>
                <th className="p-4">STK Nhận</th>
                <th className="p-4">Nội Dung & Ref</th>
                <th className="p-4">Thời Gian</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#F1ECE2]">
              {transactions.length === 0 ? (
                <tr>
                  <td colSpan={7} className="p-8 text-center text-[#8A8F8B]">
                    Chưa có giao dịch ngân hàng nào.
                  </td>
                </tr>
              ) : (
                transactions.map((tx) => (
                  <tr key={tx.id} className="hover:bg-[#FAF8F4]">
                    <td className="p-4 font-mono text-[#6B726D]">
                      #{tx.id} <span className="block text-[10px] text-[#0F3D2E]">{tx.gateway}</span>
                    </td>
                    <td className="p-4 font-mono font-bold text-[#0F3D2E]">{tx.orderCode}</td>
                    <td className="p-4">
                      <span className={`px-2.5 py-0.5 rounded-full text-[10px] font-semibold border ${txStatusBadge(tx.status)}`}>
                        {tx.status || 'MATCHED'}
                      </span>
                    </td>
                    <td className="p-4 font-semibold text-[#0F3D2E]">{formatPrice(tx.amount)}</td>
                    <td className="p-4 font-mono">{tx.bankAccount}</td>
                    <td className="p-4 max-w-xs">
                      <div className="truncate text-[#1A1E1C]">{tx.transactionContent}</div>
                      <div className="font-mono text-[10px] text-[#8A8F8B]">Ref: {tx.referenceNumber}</div>
                    </td>
                    <td className="p-4 text-[11px] text-[#6B726D]">
                      {tx.transactionTime ? new Date(tx.transactionTime).toLocaleString('vi-VN') : '—'}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
