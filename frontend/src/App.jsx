import React, { useState, Suspense, lazy } from 'react';
import { BrowserRouter, Routes, Route, Navigate, useNavigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './modules/auth/context/AuthContext';
import { CartProvider, useCart } from './modules/order/context/CartContext';
import Navbar from './shared/components/Navbar';
import Footer from './shared/components/Footer';
import CartDrawer from './modules/order/components/CartDrawer';
import GuestCheckoutModal from './modules/order/components/GuestCheckoutModal';
import VietQrPaymentModal from './modules/payment/components/VietQrPaymentModal';
import AccountModal from './modules/auth/components/AccountModal';
import HomePage from './modules/catalog/pages/HomePage';

// Lazy-load secondary service pages & role portals to minimize initial JS payload on mobile
const ProductDetailPage = lazy(() => import('./modules/catalog/pages/ProductDetailPage'));
const OrderTrackingPage = lazy(() => import('./modules/order/pages/OrderTrackingPage'));
const LoginPage = lazy(() => import('./modules/auth/pages/LoginPage'));
const RegisterPage = lazy(() => import('./modules/auth/pages/RegisterPage'));
const SalerDashboard = lazy(() => import('./modules/portal/saler/SalerDashboard'));
const AdminDashboard = lazy(() => import('./modules/portal/admin/AdminDashboard'));

function PageLoader() {
  return (
    <div className="py-24 text-center space-y-3">
      <div className="w-10 h-10 mx-auto border-2 border-emerald-500 border-t-transparent rounded-full animate-spin" />
      <p className="text-xs text-gray-400">Đang tải trang...</p>
    </div>
  );
}

function ProtectedRoute({ allowedRoles, children }) {
  const { user, loading } = useAuth();
  if (loading) return <PageLoader />;
  if (!user) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

function MainApp() {
  const { clearCart } = useCart();
  const navigate = useNavigate();

  const [cartDrawerOpen, setCartDrawerOpen] = useState(false);
  const [checkoutModalOpen, setCheckoutModalOpen] = useState(false);
  const [checkoutItems, setCheckoutItems] = useState([]);
  const [checkoutSource, setCheckoutSource] = useState('cart');
  const [qrModalOpen, setQrModalOpen] = useState(false);
  const [accountModalOpen, setAccountModalOpen] = useState(false);
  const [activeOrders, setActiveOrders] = useState([]);
  const [refreshTick, setRefreshTick] = useState(0);

  const handleQuickBuy = (product, quantity = 1) => {
    setCheckoutItems([{ product, quantity }]);
    setCheckoutSource('quick');
    setCheckoutModalOpen(true);
  };

  const handleCartProceedCheckout = (cartItems) => {
    setCheckoutItems(cartItems);
    setCheckoutSource('cart');
    setCheckoutModalOpen(true);
  };

  const handleOrderCreated = (createdOrders) => {
    const list = Array.isArray(createdOrders) ? createdOrders : [createdOrders];
    setActiveOrders(list);
    setQrModalOpen(true);
    setRefreshTick((t) => t + 1);
    if (checkoutSource === 'cart') {
      clearCart();
    }
  };

  const handleOrderUpdated = (updatedOrder) => {
    setActiveOrders((prev) =>
      prev.map((o) => (o.orderCode === updatedOrder.orderCode ? updatedOrder : o))
    );
    setRefreshTick((t) => t + 1);
  };

  const handleOpenQrModalFromTracking = (orders) => {
    const list = Array.isArray(orders) ? orders : [orders];
    setActiveOrders(list);
    setQrModalOpen(true);
  };

  return (
    <div className="min-h-screen flex flex-col bg-[#FAF8F4] text-[#1A1E1C] selection:bg-[#0F3D2E] selection:text-[#FAF8F4]">
      <Navbar
        onOpenCart={() => setCartDrawerOpen(true)}
        onOpenAccount={() => setAccountModalOpen(true)}
      />

      <main className="flex-1">
        <Suspense fallback={<PageLoader />}>
          <Routes>
            <Route
              path="/"
              element={<HomePage onQuickBuy={handleQuickBuy} isCollectionView={false} refreshTick={refreshTick} />}
            />
            <Route
              path="/collection"
              element={<HomePage onQuickBuy={handleQuickBuy} isCollectionView={true} refreshTick={refreshTick} />}
            />
            <Route
              path="/products/:id"
              element={<ProductDetailPage onQuickBuy={handleQuickBuy} refreshTick={refreshTick} />}
            />
            <Route
              path="/tracking"
              element={<OrderTrackingPage onOpenQrModal={handleOpenQrModalFromTracking} refreshTick={refreshTick} />}
            />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route
              path="/saler"
              element={
                <ProtectedRoute allowedRoles={['SALER', 'ADMIN']}>
                  <SalerDashboard />
                </ProtectedRoute>
              }
            />
            <Route
              path="/admin"
              element={
                <ProtectedRoute allowedRoles={['ADMIN']}>
                  <AdminDashboard />
                </ProtectedRoute>
              }
            />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Suspense>
      </main>

      <Footer />

      <CartDrawer
        isOpen={cartDrawerOpen}
        onClose={() => setCartDrawerOpen(false)}
        onProceedCheckout={handleCartProceedCheckout}
      />

      <GuestCheckoutModal
        isOpen={checkoutModalOpen}
        onClose={() => setCheckoutModalOpen(false)}
        items={checkoutItems}
        onOrderCreated={handleOrderCreated}
        onNavigateAuth={(path) => navigate(path)}
      />

      <VietQrPaymentModal
        isOpen={qrModalOpen}
        onClose={() => setQrModalOpen(false)}
        orders={activeOrders}
        onOrderUpdated={handleOrderUpdated}
      />

      <AccountModal
        isOpen={accountModalOpen}
        onClose={() => setAccountModalOpen(false)}
      />
    </div>
  );
}

export default function App() {
  return (
    <BrowserRouter basename={import.meta.env.BASE_URL}>
      <AuthProvider>
        <CartProvider>
          <MainApp />
        </CartProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}
