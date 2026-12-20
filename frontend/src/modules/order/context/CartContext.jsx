import React, { createContext, useContext, useState, useEffect } from 'react';

const CartContext = createContext();

export const CartProvider = ({ children }) => {
  const [cartItems, setCartItems] = useState(() => {
    try {
      const saved = localStorage.getItem('cart');
      return saved ? JSON.parse(saved) : [];
    } catch {
      return [];
    }
  });

  useEffect(() => {
    localStorage.setItem('cart', JSON.stringify(cartItems));
  }, [cartItems]);

  const addToCart = (product, quantity = 1) => {
    const maxStock = Number(product.stock || 0);
    if (maxStock <= 0 || product.status === 'SOLD_OUT') {
      return { added: false, message: 'Sản phẩm hiện đã hết hàng!' };
    }

    let capped = false;
    setCartItems((prev) => {
      const existing = prev.find((item) => item.product.id === product.id);
      if (existing) {
        const nextQty = Math.min(maxStock, existing.quantity + quantity);
        if (existing.quantity + quantity > maxStock) capped = true;
        return prev.map((item) =>
          item.product.id === product.id
            ? { ...item, product, quantity: nextQty }
            : item
        );
      }
      const initialQty = Math.min(maxStock, Math.max(1, quantity));
      if (quantity > maxStock) capped = true;
      return [...prev, { product, quantity: initialQty }];
    });
    return { added: true, capped };
  };

  const updateQuantity = (productId, quantity) => {
    if (quantity <= 0) {
      removeFromCart(productId);
      return;
    }
    setCartItems((prev) =>
      prev.map((item) => {
        if (item.product.id !== productId) return item;
        const maxStock = Number(item.product.stock || 1);
        return { ...item, quantity: Math.min(maxStock, quantity) };
      })
    );
  };

  const removeFromCart = (productId) => {
    setCartItems((prev) => prev.filter((item) => item.product.id !== productId));
  };

  const clearCart = () => {
    setCartItems([]);
  };

  const totalAmount = cartItems.reduce(
    (sum, item) => sum + Number(item.product.price) * item.quantity,
    0
  );

  const totalCount = cartItems.reduce((sum, item) => sum + item.quantity, 0);

  // Group cart items by Saler so UI clearly displays shop breakdown & multi-QR split
  const groupedBySaler = Object.values(
    cartItems.reduce((acc, item) => {
      const key = item.product.salerId || item.product.shopName || 'default';
      if (!acc[key]) {
        acc[key] = {
          salerId: item.product.salerId,
          shopName: item.product.shopName || item.product.salerName || 'Cửa hàng ngọc',
          salerName: item.product.salerName,
          items: [],
          subtotal: 0,
        };
      }
      acc[key].items.push(item);
      acc[key].subtotal += Number(item.product.price) * item.quantity;
      return acc;
    }, {})
  );

  return (
    <CartContext.Provider
      value={{
        cartItems,
        groupedBySaler,
        addToCart,
        updateQuantity,
        removeFromCart,
        clearCart,
        totalAmount,
        totalCount,
      }}
    >
      {children}
    </CartContext.Provider>
  );
};

export const useCart = () => useContext(CartContext);
