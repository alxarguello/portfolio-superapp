/**
 * Shop → Cart. Reads the cart from native CartRepository via NetworkBridge
 * (`/v1/shop/cart` — Phase 12 wires the actual route). Quantity controls
 * fire `updateQuantity`; "Checkout" fires `checkout` which the native side
 * translates to NavigationIntent.PayMerchant + CartRepository.markCheckoutPending.
 *
 * After payment confirms, the native CartCheckoutCoordinator clears the
 * cart (round-trip closure per ADR-014). When this screen re-mounts, the
 * cart re-fetch returns an empty cart.
 */
import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Button, FlatList, StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { emitAction, formatCents } from '../../types/bridges';

interface CartItem {
  productId: string;
  name: string;
  priceInCents: number;
  quantity: number;
}

interface CartView {
  items: CartItem[];
  totalCents: number;
  cartId: string;
  merchantId: string;
}

const SCREEN_NAME = 'CartScreen';

const CartScreen: React.FC = () => {
  const [cart, setCart] = useState<CartView | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    try {
      const res = await globalThis.NetworkBridge.request<CartView>({
        method: 'GET',
        path: '/v1/shop/cart',
        priority: 'NORMAL',
      });
      setCart(res.body);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) {
    return <View style={styles.center}><ActivityIndicator /></View>;
  }
  if (!cart || cart.items.length === 0) {
    return (
      <View style={styles.center}>
        <Text style={styles.empty}>Your cart is empty</Text>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <FlatList
        data={cart.items}
        keyExtractor={(it) => it.productId}
        renderItem={({ item }) => (
          <View style={styles.row}>
            <View style={styles.rowMain}>
              <Text style={styles.name} numberOfLines={1}>{item.name}</Text>
              <Text style={styles.price}>{formatCents(item.priceInCents)} × {item.quantity}</Text>
            </View>
            <View style={styles.qty}>
              <QtyButton
                label="−"
                onPress={() =>
                  emitAction(SCREEN_NAME, { action: 'updateQuantity', productId: item.productId, quantity: Math.max(0, item.quantity - 1) })
                }
              />
              <Text style={styles.qtyValue}>{item.quantity}</Text>
              <QtyButton
                label="+"
                onPress={() =>
                  emitAction(SCREEN_NAME, { action: 'updateQuantity', productId: item.productId, quantity: item.quantity + 1 })
                }
              />
            </View>
          </View>
        )}
      />
      <View style={styles.footer}>
        <View style={styles.totalRow}>
          <Text style={styles.totalLabel}>Total</Text>
          <Text style={styles.totalValue}>{formatCents(cart.totalCents)}</Text>
        </View>
        <Button
          title={`Checkout · ${formatCents(cart.totalCents)}`}
          onPress={() =>
            emitAction(SCREEN_NAME, {
              action: 'checkout',
              cartId: cart.cartId,
              merchantId: cart.merchantId,
              totalCents: cart.totalCents,
            })
          }
        />
      </View>
    </View>
  );
};

const QtyButton: React.FC<{ label: string; onPress: () => void }> = ({ label, onPress }) => (
  <TouchableOpacity style={styles.qtyBtn} onPress={onPress}>
    <Text style={styles.qtyBtnText}>{label}</Text>
  </TouchableOpacity>
);

const styles = StyleSheet.create({
  container: { flex: 1 },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: 32 },
  empty: { color: '#666', fontSize: 16 },
  row: { flexDirection: 'row', padding: 16, borderBottomWidth: 1, borderBottomColor: '#eee', alignItems: 'center' },
  rowMain: { flex: 1 },
  name: { fontSize: 16 },
  price: { fontSize: 12, color: '#666', marginTop: 4 },
  qty: { flexDirection: 'row', alignItems: 'center' },
  qtyBtn: { width: 32, height: 32, borderRadius: 16, backgroundColor: '#eee', alignItems: 'center', justifyContent: 'center' },
  qtyBtnText: { fontSize: 18, fontWeight: '600' },
  qtyValue: { width: 32, textAlign: 'center', fontSize: 16 },
  footer: { padding: 16, borderTopWidth: 1, borderTopColor: '#eee' },
  totalRow: { flexDirection: 'row', justifyContent: 'space-between', marginBottom: 12 },
  totalLabel: { fontSize: 16, color: '#666' },
  totalValue: { fontSize: 18, fontWeight: '600' },
});

export default CartScreen;
