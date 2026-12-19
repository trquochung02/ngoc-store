import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import {
  Store,
  Package,
  Plus,
  Upload,
  DollarSign,
  Clock,
  CheckCircle2,
  CreditCard,
  Trash2,
  Edit3,
  Image as ImageIcon,
  QrCode,
  X,
  Film,
  Star,
  AlertTriangle,
  XCircle,
  Save,
} from 'lucide-react';
import api from '../api';
import { BANGLE_TYPES, getBangleLabel, getBangleBadgeClass, normalizeBangleCode } from '../utils/bangleTypes';

export default function SalerDashboard() {
  const { user, updateUser } = useAuth();
  const [activeTab, setActiveTab] = useState('products');

  const [stats, setStats] = useState(null);
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(false);

  const [shippingDrafts, setShippingDrafts] = useState({});
  const [savingOrderId, setSavingOrderId] = useState(null);

  const [productModalOpen, setProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState(null);
  const [formData, setFormData] = useState({
    name: '',
    description: '',
    price: '',
    stock: 1,
    categoryId: '',
    gemType: '',
    bangleType: 'BAN_HE',
    wristSize: '',
    origin: '',
    color: '',
    dimensions: '',
    weight: '',
    certification: '',
    videoUrl: '',
    featured: false,
    status: 'ACTIVE',
    imageUrls: [],
  });
  const [uploadingImage, setUploadingImage] = useState(false);
  const [uploadingVideo, setUploadingVideo] = useState(false);
  const [imageUrlInput, setImageUrlInput] = useState('');

  const [bankConfig, setBankConfig] = useState({
    bankName: user?.bankName || 'MBBank',
    bankCode: user?.bankCode || 'MB',
    bankAccountNo: user?.bankAccountNo || '',
    bankAccountName: user?.bankAccountName || '',
    shopName: user?.shopName || '',
  });
  const [bankSaveSuccess, setBankSaveSuccess] = useState(false);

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

  useEffect(() => {
    if (user) {
      setBankConfig({
        bankName: user.bankName || 'MBBank',
        bankCode: user.bankCode || 'MB',
        bankAccountNo: user.bankAccountNo || '',
        bankAccountName: user.bankAccountName || '',
        shopName: user.shopName || '',
      });
    }
  }, [user]);

  useEffect(() => {
    fetchStats();
    fetchProducts();
    fetchOrders();
    fetchCategories();
  }, []);

  const fetchStats = async () => {
    try {
      const res = await api.get('/saler/statistics');
      setStats(res.data);
    } catch (err) {
      console.error(err);
    }
  };

  const fetchProducts = async () => {
    setLoading(true);
    try {
      const res = await api.get('/saler/products');
      setProducts(res.data);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const fetchOrders = async () => {
    try {
      const res = await api.get('/saler/orders');
      setOrders(res.data);
      const drafts = {};
      res.data.forEach((o) => {
        drafts[o.id] = {
          status: o.shippingStatus,
          shippingCarrier: o.shippingCarrier || '',
          trackingNumber: o.trackingNumber || '',
        };
      });
      setShippingDrafts(drafts);
    } catch (err) {
      console.error(err);
    }
  };

  const fetchCategories = async () => {
    try {
      const res = await api.get('/categories');
      setCategories(res.data);
    } catch (err) {
      console.error(err);
    }
  };

  const formatPrice = (val) =>
    new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val || 0);

  const handleFileUpload = async (e) => {
    const files = e.target.files;
    if (!files || files.length === 0) return;
    setUploadingImage(true);
    try {
      for (let i = 0; i < files.length; i++) {
        const bodyFormData = new FormData();
        bodyFormData.append('file', files[i]);
        const res = await api.post('/files/upload', bodyFormData, {
          headers: { 'Content-Type': 'multipart/form-data' },
        });
        setFormData((prev) => ({ ...prev, imageUrls: [...prev.imageUrls, res.data.url] }));
      }
    } catch (err) {
      alert('Không thể tải ảnh lên: ' + (err.response?.data?.message || err.message));
    } finally {
      setUploadingImage(false);
      e.target.value = '';
    }
  };

  const handleVideoUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploadingVideo(true);
    try {
      const bodyFormData = new FormData();
      bodyFormData.append('file', file);
      const res = await api.post('/files/upload', bodyFormData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setFormData((prev) => ({ ...prev, videoUrl: res.data.url }));
    } catch (err) {
      alert('Không thể tải video lên: ' + (err.response?.data?.message || err.message));
    } finally {
      setUploadingVideo(false);
      e.target.value = '';
    }
  };

  const handleAddImageUrl = () => {
    if (imageUrlInput.trim()) {
      setFormData((prev) => ({ ...prev, imageUrls: [...prev.imageUrls, imageUrlInput.trim()] }));
      setImageUrlInput('');
    }
  };

  const handleRemoveImage = (index) => {
    setFormData((prev) => ({
      ...prev,
      imageUrls: prev.imageUrls.filter((_, i) => i !== index),
    }));
  };

  const handleOpenProductModal = (product = null) => {
    if (product) {
      setEditingProduct(product);
      setFormData({
        name: product.name || '',
        description: product.description || '',
        price: product.price || '',
        stock: product.stock ?? 1,
        categoryId: product.categoryId || '',
        gemType: product.gemType || '',
        bangleType: normalizeBangleCode(product.bangleType) || 'BAN_HE',
        wristSize: product.wristSize || '',
        origin: product.origin || '',
        color: product.color || '',
        dimensions: product.dimensions || '',
        weight: product.weight || '',
        certification: product.certification || '',
        videoUrl: product.videoUrl || '',
        featured: Boolean(product.featured),
        status: product.status || 'ACTIVE',
        imageUrls: product.imageUrls || [],
      });
    } else {
      setEditingProduct(null);
      setFormData({
        name: '',
        description: '',
        price: '',
        stock: 1,
        categoryId: categories[0]?.id || '',
        gemType: 'Phỉ Thúy Myanmar Loại A',
        bangleType: 'BAN_HE',
        wristSize: '54mm',
        origin: 'Kachin, Myanmar',
        color: 'Xanh Lý Tự Nhiên',
        dimensions: 'Ni 54mm x Bản 13mm',
        weight: '48 gram',
        certification: 'Chứng thư kiểm định VGC',
        videoUrl: '',
        featured: false,
        status: 'ACTIVE',
        imageUrls: [],
      });
    }
    setProductModalOpen(true);
  };

  const handleSaveProduct = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        ...formData,
        price: Number(formData.price),
        stock: Number(formData.stock),
        categoryId: formData.categoryId ? Number(formData.categoryId) : null,
      };
      if (editingProduct) {
        await api.put(`/saler/products/${editingProduct.id}`, payload);
      } else {
        await api.post('/saler/products', payload);
      }
      setProductModalOpen(false);
      fetchProducts();
      fetchStats();
    } catch (err) {
      alert('Lỗi lưu sản phẩm: ' + (err.response?.data?.message || err.message));
    }
  };

  const handleDeleteProduct = async (id) => {
    if (window.confirm('Xác nhận xóa tác phẩm ngọc này?')) {
      try {
        await api.delete(`/saler/products/${id}`);
        fetchProducts();
        fetchStats();
      } catch (err) {
        alert('Lỗi khi xóa: ' + (err.response?.data?.message || err.message));
      }
    }
  };

  const handleUpdateShipping = async (orderId) => {
    const draft = shippingDrafts[orderId];
    if (!draft) return;
    setSavingOrderId(orderId);
    try {
      await api.put(`/saler/orders/${orderId}/shipping`, draft);
      await fetchOrders();
      await fetchProducts();
    } catch (err) {
      alert('Lỗi cập nhật vận chuyển: ' + (err.response?.data?.message || err.message));
    } finally {
      setSavingOrderId(null);
    }
  };

  const handleSaveBankConfig = async (e) => {
    e.preventDefault();
    try {
      const res = await api.put('/saler/bank-config', bankConfig);
      updateUser(res.data);
      setBankSaveSuccess(true);
      setTimeout(() => setBankSaveSuccess(false), 3000);
    } catch (err) {
      alert('Lỗi lưu cấu hình ngân hàng: ' + (err.response?.data?.message || err.message));
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8 pb-20">
      {/* Header */}
      <div className="bg-white border border-[#EAE3D5] rounded-3xl p-6 sm:p-8 flex flex-col sm:flex-row sm:items-center justify-between gap-4 shadow-xs">
        <div className="flex items-center space-x-4">
          <div className="w-14 h-14 rounded-2xl bg-[#FBF4E4] border border-[#E5D2AE] flex items-center justify-center text-[#9A702C] shrink-0">
            <Store className="w-7 h-7" />
          </div>
          <div>
            <span className="text-[10px] font-semibold text-[#9A702C] uppercase tracking-[0.16em] block">
              Kênh Người Bán Đối Tác (Saler)
            </span>
            <h1 className="font-serif-luxury text-2xl font-medium text-[#1A1E1C]">
              {user?.shopName || 'Cửa Hàng Của Tôi'}
            </h1>
            <p className="text-xs text-[#6B726D] mt-0.5">
              Chủ shop: <strong className="text-[#1A1E1C]">{user?.fullName}</strong> · VietQR:{' '}
              <span className="text-[#0F3D2E] font-mono font-semibold">
                {user?.bankName} ({user?.bankAccountNo || 'Chưa cấu hình'})
              </span>
            </p>
          </div>
        </div>

        <button
          onClick={() => handleOpenProductModal()}
          className="px-5 py-3 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-[#FAF8F4] font-semibold text-xs uppercase tracking-wider flex items-center justify-center space-x-2 transition-colors self-start sm:self-auto shrink-0"
        >
          <Plus className="w-4 h-4" />
          <span>Đăng Tác Phẩm Mới</span>
        </button>
      </div>

      {/* Warning banner if Saler has not configured Bank Account No */}
      {!user?.bankAccountNo && (
        <div className="p-4 sm:p-5 rounded-2xl bg-[#FBF4E4] border border-[#E5D2AE] flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-start space-x-3">
            <AlertTriangle className="w-5 h-5 text-[#9A702C] shrink-0 mt-0.5" />
            <div className="text-xs text-[#7A5416] space-y-0.5">
              <p className="font-semibold text-sm text-[#5C3D0C]">
                Chưa cấu hình Số tài khoản ngân hàng nhận VietQR
              </p>
              <p>
                Khách hàng sẽ không thể đặt mua và tạo mã thanh toán VietQR cho sản phẩm của shop cho đến khi bạn cập nhật số tài khoản nhận tiền.
              </p>
            </div>
          </div>
          <button
            onClick={() => setActiveTab('bank')}
            className="px-4 py-2 rounded-full bg-[#9A702C] hover:bg-[#7F5A20] text-white text-xs font-semibold whitespace-nowrap shrink-0 self-start sm:self-center"
          >
            Cấu Hình Ngay
          </button>
        </div>
      )}

      {/* Tabs */}
      <div className="flex items-center space-x-2 border-b border-[#E5DEC9] pb-2 overflow-x-auto no-scrollbar">
        {[
          { id: 'products', label: `Sản Phẩm (${products.length})`, icon: Package },
          { id: 'orders', label: `Đơn Hàng (${orders.length})`, icon: CheckCircle2 },
          { id: 'bank', label: 'Ngân Hàng & VietQR', icon: CreditCard },
          { id: 'stats', label: 'Thống Kê Doanh Thu', icon: DollarSign },
        ].map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            onClick={() => setActiveTab(id)}
            className={`px-4 py-2 rounded-full text-xs font-semibold transition-colors flex items-center space-x-1.5 whitespace-nowrap ${
              activeTab === id
                ? 'bg-[#0F3D2E] text-white'
                : 'text-[#5C645E] hover:bg-[#EFEAE0]'
            }`}
          >
            <Icon className="w-3.5 h-3.5" />
            <span>{label}</span>
          </button>
        ))}
      </div>

      {/* TAB 1: PRODUCTS */}
      {activeTab === 'products' && (
        <div className="space-y-4">
          {loading ? (
            <p className="text-sm text-[#6B726D] py-8">Đang tải danh sách...</p>
          ) : products.length === 0 ? (
            <div className="bg-white border border-[#EAE3D5] rounded-3xl p-12 text-center space-y-3 shadow-xs">
              <Package className="w-10 h-10 mx-auto text-[#9A702C] opacity-75" />
              <h3 className="font-serif-luxury text-xl font-medium text-[#1A1E1C]">
                Cửa hàng chưa có tác phẩm nào
              </h3>
              <p className="text-xs text-[#6B726D] max-w-md mx-auto">
                Hãy đăng tải hình ảnh, video soi ngọc, phân loại dáng bản vòng (Bản Hẹ, Bản Đũa, Bản Quý Phi, Chột Vòng) để bắt đầu đón khách.
              </p>
              <button
                onClick={() => handleOpenProductModal()}
                className="inline-flex items-center space-x-2 px-5 py-2.5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-white text-xs font-semibold"
              >
                <Plus className="w-4 h-4" />
                <span>Đăng Tác Phẩm Đầu Tiên</span>
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {products.map((p) => {
                const bLabel = getBangleLabel(p.bangleType);
                const bBadge = getBangleBadgeClass(p.bangleType);
                return (
                  <div
                    key={p.id}
                    className="bg-white rounded-2xl overflow-hidden border border-[#EAE3D5] flex flex-col justify-between shadow-xs"
                  >
                    <div>
                      <div className="relative aspect-[4/3] bg-[#F3EFE7] overflow-hidden">
                        <img
                          src={
                            p.primaryImageUrl ||
                            p.imageUrls?.[0] ||
                            'https://images.unsplash.com/photo-1615655406736-b37c4fabf923?auto=format&fit=crop&w=600&q=80'
                          }
                          alt={p.name}
                          className="absolute inset-0 w-full h-full object-cover"
                        />
                        <div className="absolute top-2.5 left-2.5 flex gap-1.5">
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-semibold bg-white/95 border ${
                              p.status === 'ACTIVE'
                                ? 'text-[#0F3D2E] border-[#C6DDD0]'
                                : 'text-[#6B726D] border-[#DDD4C4]'
                            }`}
                          >
                            {p.status}
                          </span>
                          {p.featured && (
                            <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-[#9A702C] text-white flex items-center space-x-0.5">
                              <Star className="w-2.5 h-2.5" />
                              <span>Nổi bật</span>
                            </span>
                          )}
                          {p.videoUrl && (
                            <span className="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-white/95 text-[#0F3D2E] border border-[#E5DEC9] flex items-center space-x-0.5">
                              <Film className="w-2.5 h-2.5" />
                              <span>Video</span>
                            </span>
                          )}
                        </div>
                        <span className="absolute top-2.5 right-2.5 px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-white/95 text-[#1A1E1C] border border-[#E5DEC9]">
                          Kho: {p.stock}
                        </span>
                      </div>

                      <div className="p-4 space-y-2">
                        <h3 className="font-serif-luxury text-base font-medium text-[#1A1E1C] line-clamp-1">
                          {p.name}
                        </h3>
                        <p className="text-sm text-[#0F3D2E] font-semibold">{formatPrice(p.price)}</p>
                        <div className="flex flex-wrap items-center gap-1.5 text-[11px] text-[#6B726D]">
                          {bLabel && (
                            <span className={`px-2 py-0.5 rounded-full text-[10px] font-semibold border ${bBadge}`}>
                              {bLabel}
                            </span>
                          )}
                          {p.wristSize && <span>Ni {p.wristSize.replace(/^Ni\s*/i, '')}</span>}
                          {p.weight && <span>· {p.weight}</span>}
                        </div>
                      </div>
                    </div>

                    <div className="p-3.5 px-4 flex items-center justify-end space-x-2 border-t border-[#F1ECE2]">
                      <button
                        onClick={() => handleOpenProductModal(p)}
                        className="px-3 py-1.5 rounded-full bg-[#F4F0E8] hover:bg-[#EAE3D5] text-[#0F3D2E] text-xs font-semibold flex items-center space-x-1"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                        <span>Sửa</span>
                      </button>
                      <button
                        onClick={() => handleDeleteProduct(p.id)}
                        className="px-3 py-1.5 rounded-full bg-red-50 hover:bg-red-100 text-red-700 text-xs font-semibold flex items-center space-x-1"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                        <span>Xóa</span>
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* TAB 2: ORDERS */}
      {activeTab === 'orders' && (
        <div className="overflow-x-auto rounded-2xl border border-[#EAE3D5] bg-white shadow-xs">
          <table className="w-full text-left text-xs text-[#3A423D]">
            <thead className="bg-[#F4F0E8] uppercase tracking-wider text-[10px] text-[#6B726D] border-b border-[#EAE3D5]">
              <tr>
                <th className="p-4">Mã Đơn</th>
                <th className="p-4">Khách Hàng & Ghi Chú</th>
                <th className="p-4">Tác Phẩm & Dáng Bản</th>
                <th className="p-4">Thanh Toán</th>
                <th className="p-4">Vận Chuyển & Mã Vận Đơn</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#F1ECE2]">
              {orders.length === 0 ? (
                <tr>
                  <td colSpan={5} className="p-8 text-center text-[#8A8F8B]">
                    Chưa có đơn hàng nào cho shop của bạn.
                  </td>
                </tr>
              ) : (
                orders.map((ord) => {
                  const draft = shippingDrafts[ord.id] || {
                    status: ord.shippingStatus,
                    shippingCarrier: ord.shippingCarrier || '',
                    trackingNumber: ord.trackingNumber || '',
                  };
                  return (
                    <tr key={ord.id} className="hover:bg-[#FAF8F4] align-top">
                      <td className="p-4">
                        <div className="font-mono font-bold text-[#0F3D2E]">{ord.orderCode}</div>
                        <div className="text-[10px] text-[#8A8F8B] mt-0.5">
                          {new Date(ord.createdAt).toLocaleString('vi-VN')}
                        </div>
                      </td>
                      <td className="p-4 space-y-0.5">
                        <div className="font-semibold text-[#1A1E1C]">{ord.customerName}</div>
                        <div className="text-[11px] text-[#0F3D2E]">{ord.customerPhone}</div>
                        <div className="text-[11px] text-[#6B726D] max-w-xs">{ord.customerAddress}</div>
                        {ord.customerNote && (
                          <div className="text-[11px] text-[#9A702C] italic pt-1">
                            Ghi chú: {ord.customerNote}
                          </div>
                        )}
                      </td>
                      <td className="p-4 space-y-1">
                        {ord.items?.map((it) => (
                          <div key={it.id} className="max-w-xs">
                            <div className="font-medium text-[#1A1E1C]">
                              {it.productName} <strong className="text-[#0F3D2E]">×{it.quantity}</strong>
                            </div>
                            <div className="text-[10px] text-[#7B827D]">
                              {it.bangleType ? `${getBangleLabel(it.bangleType)}` : ''}
                              {it.wristSize ? ` · Ni ${it.wristSize.replace(/^Ni\s*/i, '')}` : ''}
                            </div>
                          </div>
                        ))}
                      </td>
                      <td className="p-4 space-y-1.5">
                        <div className="font-semibold text-[#0F3D2E]">{formatPrice(ord.totalAmount)}</div>
                        {ord.paymentStatus === 'PAID' ? (
                          <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-[#EEF5F1] text-[#0F3D2E] border border-[#C6DDD0] inline-flex items-center space-x-1">
                            <CheckCircle2 className="w-3 h-3" />
                            <span>Đã Nhận Đủ</span>
                          </span>
                        ) : ord.paymentStatus === 'PARTIAL' ? (
                          <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-[#EFF3F8] text-[#284B6E] border border-[#CBD8E6] inline-flex items-center space-x-1">
                            <AlertTriangle className="w-3 h-3" />
                            <span>Nhận {formatPrice(ord.paidAmount)}</span>
                          </span>
                        ) : ord.paymentStatus === 'EXPIRED' || ord.paymentStatus === 'CANCELLED' ? (
                          <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-red-50 text-red-700 border border-red-200 inline-flex items-center space-x-1">
                            <XCircle className="w-3 h-3" />
                            <span>{ord.paymentStatus}</span>
                          </span>
                        ) : (
                          <span className="px-2.5 py-0.5 rounded-full text-[10px] font-semibold bg-[#FBF4E4] text-[#8C621D] border border-[#E5D2AE] inline-flex items-center space-x-1">
                            <Clock className="w-3 h-3" />
                            <span>Chờ Quét QR</span>
                          </span>
                        )}
                      </td>
                      <td className="p-4 space-y-2 min-w-[230px]">
                        <select
                          value={draft.status}
                          onChange={(e) =>
                            setShippingDrafts((prev) => ({
                              ...prev,
                              [ord.id]: { ...draft, status: e.target.value },
                            }))
                          }
                          className="w-full px-2.5 py-1.5 rounded-lg bg-[#FAF8F4] border border-[#DED6C7] text-xs text-[#1A1E1C]"
                        >
                          <option value="PENDING">Chờ Xác Nhận</option>
                          <option value="CONFIRMED">Đã Xác Nhận</option>
                          <option value="SHIPPING">Đang Vận Chuyển</option>
                          <option value="DELIVERED">Đã Giao Thành Công</option>
                          <option value="CANCELLED">Hủy Đơn (Hoàn Kho)</option>
                        </select>
                        <div className="grid grid-cols-2 gap-1.5">
                          <input
                            type="text"
                            placeholder="ĐVVC (VTP, GHTK)"
                            value={draft.shippingCarrier}
                            onChange={(e) =>
                              setShippingDrafts((prev) => ({
                                ...prev,
                                [ord.id]: { ...draft, shippingCarrier: e.target.value },
                              }))
                            }
                            className="px-2 py-1 rounded-lg bg-[#FAF8F4] border border-[#DED6C7] text-[11px]"
                          />
                          <input
                            type="text"
                            placeholder="Mã vận đơn"
                            value={draft.trackingNumber}
                            onChange={(e) =>
                              setShippingDrafts((prev) => ({
                                ...prev,
                                [ord.id]: { ...draft, trackingNumber: e.target.value },
                              }))
                            }
                            className="px-2 py-1 rounded-lg bg-[#FAF8F4] border border-[#DED6C7] text-[11px] font-mono"
                          />
                        </div>
                        <button
                          onClick={() => handleUpdateShipping(ord.id)}
                          disabled={savingOrderId === ord.id}
                          className="w-full py-1.5 rounded-lg bg-[#0F3D2E] hover:bg-[#175440] text-white text-[11px] font-semibold flex items-center justify-center space-x-1"
                        >
                          <Save className="w-3 h-3" />
                          <span>{savingOrderId === ord.id ? 'Đang lưu...' : 'Lưu Vận Đơn'}</span>
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      )}

      {/* TAB 3: BANK CONFIG */}
      {activeTab === 'bank' && (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
          <form
            onSubmit={handleSaveBankConfig}
            className="bg-white border border-[#EAE3D5] rounded-3xl p-6 sm:p-8 space-y-4 shadow-xs"
          >
            <h2 className="font-serif-luxury text-xl font-medium text-[#1A1E1C] flex items-center space-x-2">
              <CreditCard className="w-5 h-5 text-[#9A702C]" />
              <span>Tài Khoản Ngân Hàng Nhận Tiền</span>
            </h2>
            {bankSaveSuccess && (
              <div className="p-3 rounded-xl bg-[#EEF5F1] border border-[#C6DDD0] text-[#0F3D2E] text-xs flex items-center space-x-2">
                <CheckCircle2 className="w-4 h-4" />
                <span>Đã lưu cấu hình ngân hàng thành công!</span>
              </div>
            )}
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">Tên Cửa Hàng</label>
              <input
                type="text"
                required
                value={bankConfig.shopName}
                onChange={(e) => setBankConfig({ ...bankConfig, shopName: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">Ngân Hàng</label>
              <select
                value={bankConfig.bankCode}
                onChange={(e) => {
                  const b = BANK_LIST.find((x) => x.code === e.target.value);
                  setBankConfig({ ...bankConfig, bankCode: e.target.value, bankName: b?.name || e.target.value });
                }}
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] text-sm"
              >
                {BANK_LIST.map((b) => (
                  <option key={b.code} value={b.code}>
                    {b.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">Số Tài Khoản</label>
              <input
                type="text"
                required
                value={bankConfig.bankAccountNo}
                onChange={(e) => setBankConfig({ ...bankConfig, bankAccountNo: e.target.value })}
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] text-sm font-mono"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#3A423D] mb-1">
                Chủ Tài Khoản (In Hoa)
              </label>
              <input
                type="text"
                required
                value={bankConfig.bankAccountName}
                onChange={(e) =>
                  setBankConfig({ ...bankConfig, bankAccountName: e.target.value.toUpperCase() })
                }
                className="w-full px-3.5 py-2.5 rounded-xl bg-[#FAF8F4] border border-[#DED6C7] text-sm font-mono uppercase"
              />
            </div>
            <button
              type="submit"
              className="w-full py-3 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-white font-semibold text-xs uppercase tracking-wider"
            >
              Lưu Cấu Hình Ngân Hàng
            </button>
          </form>

          <div className="bg-white border border-[#EAE3D5] rounded-3xl p-6 sm:p-8 flex flex-col items-center justify-center text-center space-y-4 shadow-xs">
            <span className="text-xs font-semibold text-[#0F3D2E] uppercase tracking-wider flex items-center space-x-1.5">
              <QrCode className="w-4 h-4" />
              <span>Xem Trước VietQR Của Shop</span>
            </span>
            <div className="p-4 rounded-2xl bg-[#FAF8F4] border border-[#E5DEC9]">
              <img
                src={`https://img.vietqr.io/image/${bankConfig.bankCode || 'MB'}-${bankConfig.bankAccountNo || '0988776655'}-compact2.png?amount=1000000&addInfo=DEMO_TEST&accountName=${encodeURIComponent(bankConfig.bankAccountName || 'NGOC QUY')}`}
                alt="Demo VietQR"
                className="w-52 h-52 object-contain"
              />
            </div>
            <p className="text-xs text-[#5C645E]">
              STK: <strong className="text-[#0F3D2E] font-mono">{bankConfig.bankAccountNo}</strong> ({bankConfig.bankCode})
              <br />
              Chủ TK: <strong>{bankConfig.bankAccountName}</strong>
            </p>
          </div>
        </div>
      )}

      {/* TAB 4: STATS */}
      {activeTab === 'stats' && stats && (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {[
            { label: 'Doanh Thu Đã Thu', val: formatPrice(stats.totalRevenue), sub: 'Tiền đã vào tài khoản' },
            { label: 'Đơn Đã Thanh Toán', val: `${stats.paidOrdersCount} đơn`, sub: 'Giao dịch hoàn tất' },
            { label: 'Đơn Chờ / Cọc', val: `${stats.pendingOrdersCount} đơn`, sub: 'Đang giữ chỗ 15 phút' },
            { label: 'Tác Phẩm Đang Bán', val: `${stats.totalProducts} tác phẩm`, sub: 'Đang niêm yết' },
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
      )}

      {/* MODAL: ADD / EDIT PRODUCT */}
      {productModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#11231C]/60 backdrop-blur-xs">
          <div className="relative w-full max-w-2xl bg-[#FAF8F4] border border-[#E5DEC9] rounded-3xl shadow-2xl overflow-hidden flex flex-col max-h-[92vh]">
            <div className="p-4 px-6 border-b border-[#E5DEC9] flex items-center justify-between bg-white">
              <h3 className="font-serif-luxury text-lg font-medium text-[#1A1E1C]">
                {editingProduct ? 'Chỉnh Sửa Tác Phẩm Ngọc' : 'Đăng Bán Tác Phẩm Ngọc Mới'}
              </h3>
              <button
                onClick={() => setProductModalOpen(false)}
                className="p-1.5 rounded-full text-[#6B726D] hover:bg-[#F4F0E8]"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSaveProduct} className="p-6 overflow-y-auto space-y-4 flex-1 text-xs">
              <div>
                <label className="block font-medium text-[#3A423D] mb-1">Tên Tác Phẩm *</label>
                <input
                  type="text"
                  required
                  value={formData.name}
                  onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] text-sm"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Giá Bán (VNĐ) *</label>
                  <input
                    type="number"
                    required
                    min="1000"
                    value={formData.price}
                    onChange={(e) => setFormData({ ...formData, price: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7] font-mono"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Tồn Kho *</label>
                  <input
                    type="number"
                    required
                    min="0"
                    value={formData.stock}
                    onChange={(e) => setFormData({ ...formData, stock: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Danh Mục</label>
                  <select
                    value={formData.categoryId}
                    onChange={(e) => setFormData({ ...formData, categoryId: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  >
                    {categories.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block font-semibold text-[#0F3D2E] mb-1">Dáng Bản Vòng *</label>
                  <select
                    value={formData.bangleType}
                    onChange={(e) => setFormData({ ...formData, bangleType: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  >
                    {BANGLE_TYPES.map((b) => (
                      <option key={b.code} value={b.code}>
                        {b.label} — {b.description}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block font-semibold text-[#0F3D2E] mb-1">Ni Tay / Đường Kính</label>
                  <input
                    type="text"
                    value={formData.wristSize}
                    onChange={(e) => setFormData({ ...formData, wristSize: e.target.value })}
                    placeholder="52mm, 54mm, 53x48mm..."
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Chủng Loại Ngọc</label>
                  <input
                    type="text"
                    value={formData.gemType}
                    onChange={(e) => setFormData({ ...formData, gemType: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Xuất Xứ</label>
                  <input
                    type="text"
                    value={formData.origin}
                    onChange={(e) => setFormData({ ...formData, origin: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Màu Sắc & Nước Ngọc</label>
                  <input
                    type="text"
                    value={formData.color}
                    onChange={(e) => setFormData({ ...formData, color: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Trọng Lượng</label>
                  <input
                    type="text"
                    value={formData.weight}
                    onChange={(e) => setFormData({ ...formData, weight: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Kích Thước Chi Tiết</label>
                  <input
                    type="text"
                    value={formData.dimensions}
                    onChange={(e) => setFormData({ ...formData, dimensions: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Chứng Thư Giám Định</label>
                  <input
                    type="text"
                    value={formData.certification}
                    onChange={(e) => setFormData({ ...formData, certification: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  />
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 items-center">
                <div>
                  <label className="block font-medium text-[#3A423D] mb-1">Trạng Thái</label>
                  <select
                    value={formData.status}
                    onChange={(e) => setFormData({ ...formData, status: e.target.value })}
                    className="w-full px-3 py-2 rounded-xl bg-white border border-[#DED6C7]"
                  >
                    <option value="ACTIVE">Đang mở bán (ACTIVE)</option>
                    <option value="HIDDEN">Tạm ẩn (HIDDEN)</option>
                    <option value="SOLD_OUT">Tạm hết hàng (SOLD_OUT)</option>
                  </select>
                </div>
                <label className="flex items-center space-x-2 pt-3 cursor-pointer text-[#9A702C] font-semibold">
                  <input
                    type="checkbox"
                    checked={formData.featured}
                    onChange={(e) => setFormData({ ...formData, featured: e.target.checked })}
                    className="w-4 h-4 accent-[#0F3D2E]"
                  />
                  <span>Đánh dấu Tuyệt Phẩm Nổi Bật</span>
                </label>
              </div>

              {/* Image Upload */}
              <div className="p-4 rounded-2xl bg-white border border-[#EAE3D5] space-y-3">
                <span className="font-semibold text-[#0F3D2E] uppercase tracking-wider flex items-center space-x-1.5">
                  <Upload className="w-4 h-4" />
                  <span>Hình Ảnh Sản Phẩm</span>
                </span>
                <div className="flex flex-wrap items-center gap-2">
                  <label className="cursor-pointer px-4 py-2 rounded-full bg-[#0F3D2E] text-white font-medium flex items-center space-x-1.5">
                    <ImageIcon className="w-3.5 h-3.5" />
                    <span>{uploadingImage ? 'Đang tải...' : 'Tải Ảnh Lên'}</span>
                    <input
                      type="file"
                      multiple
                      accept="image/jpeg,image/png,image/webp,image/gif"
                      onChange={handleFileUpload}
                      className="hidden"
                    />
                  </label>
                  <input
                    type="text"
                    placeholder="Hoặc dán link ảnh https://..."
                    value={imageUrlInput}
                    onChange={(e) => setImageUrlInput(e.target.value)}
                    className="flex-1 min-w-[180px] px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#DED6C7]"
                  />
                  <button
                    type="button"
                    onClick={handleAddImageUrl}
                    className="px-3 py-2 rounded-xl bg-[#F4F0E8] border border-[#DED6C7] font-semibold text-[#0F3D2E]"
                  >
                    Thêm
                  </button>
                </div>
                {formData.imageUrls.length > 0 && (
                  <div className="flex flex-wrap gap-2.5">
                    {formData.imageUrls.map((url, idx) => (
                      <div key={idx} className="relative w-16 h-16 rounded-xl overflow-hidden border border-[#DED6C7]">
                        <img src={url} alt="" className="w-full h-full object-cover" />
                        <button
                          type="button"
                          onClick={() => handleRemoveImage(idx)}
                          className="absolute top-0.5 right-0.5 p-0.5 rounded-full bg-white/90 text-red-600"
                        >
                          <X className="w-3 h-3" />
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Video Upload */}
              <div className="p-4 rounded-2xl bg-white border border-[#EAE3D5] space-y-2.5">
                <span className="font-semibold text-[#9A702C] uppercase tracking-wider flex items-center space-x-1.5">
                  <Film className="w-4 h-4" />
                  <span>Video Soi Đèn / Quay Thực Tế (.mp4, .webm)</span>
                </span>
                <div className="flex flex-wrap items-center gap-2">
                  <label className="cursor-pointer px-4 py-2 rounded-full bg-[#9A702C] text-white font-medium flex items-center space-x-1.5">
                    <Film className="w-3.5 h-3.5" />
                    <span>{uploadingVideo ? 'Đang tải...' : 'Tải Video'}</span>
                    <input
                      type="file"
                      accept="video/mp4,video/webm,video/quicktime"
                      onChange={handleVideoUpload}
                      className="hidden"
                    />
                  </label>
                  <input
                    type="text"
                    placeholder="Hoặc dán URL video .mp4..."
                    value={formData.videoUrl}
                    onChange={(e) => setFormData({ ...formData, videoUrl: e.target.value })}
                    className="flex-1 min-w-[180px] px-3 py-2 rounded-xl bg-[#FAF8F4] border border-[#DED6C7]"
                  />
                </div>
              </div>

              <div>
                <label className="block font-medium text-[#3A423D] mb-1">Mô Tả Chi Tiết</label>
                <textarea
                  rows={3}
                  value={formData.description}
                  onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                  className="w-full px-3.5 py-2.5 rounded-xl bg-white border border-[#DED6C7] text-sm resize-none"
                />
              </div>

              <button
                type="submit"
                className="w-full py-3.5 rounded-full bg-[#0F3D2E] hover:bg-[#175440] text-white font-semibold uppercase tracking-wider"
              >
                {editingProduct ? 'Cập Nhật Tác Phẩm' : 'Đăng Bán Lên Phòng Trưng Bày'}
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
