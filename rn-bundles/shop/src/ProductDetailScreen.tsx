/**
 * Shop → Product detail. Reads a single product via NetworkBridge.
 * "Add to Cart" emits the addToCart action — the native side translates
 * it into a CartRepository.add(...) call (Phase 12 wiring).
 */
import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, Button, Image, ScrollView, StyleSheet, Text, View } from 'react-native';
import { emitAction, formatCents } from '../../types/bridges';

interface Product {
  id: string;
  name: string;
  description: string;
  priceInCents: number;
  category: string;
  imageUrl: string;
}

interface Props {
  productId: string;
}

const SCREEN_NAME = 'ProductDetailScreen';

const ProductDetailScreen: React.FC<Props> = ({ productId }) => {
  const [product, setProduct] = useState<Product | null>(null);
  const [loading, setLoading] = useState(true);
  const [adding, setAdding] = useState(false);

  const load = useCallback(async () => {
    try {
      const res = await globalThis.NetworkBridge.request<Product>({
        method: 'GET',
        path: `/v1/shop/products/${productId}`,
        priority: 'NORMAL',
      });
      setProduct(res.body);
    } finally {
      setLoading(false);
    }
  }, [productId]);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) {
    return <View style={styles.center}><ActivityIndicator /></View>;
  }
  if (!product) {
    return <View style={styles.center}><Text>Product not found</Text></View>;
  }

  return (
    <ScrollView contentContainerStyle={styles.container}>
      <Image source={{ uri: product.imageUrl }} style={styles.image} />
      <Text style={styles.name}>{product.name}</Text>
      <Text style={styles.price}>{formatCents(product.priceInCents)}</Text>
      <Text style={styles.category}>{product.category}</Text>
      <Text style={styles.description}>{product.description}</Text>

      <View style={styles.button}>
        <Button
          title={adding ? 'Adding…' : 'Add to Cart'}
          disabled={adding}
          onPress={() => {
            setAdding(true);
            emitAction(SCREEN_NAME, { action: 'addToCart', productId: product.id, quantity: 1 });
            // Reset after a short visual delay; the native side's confirmation
            // flow doesn't round-trip a response in this demo.
            setTimeout(() => setAdding(false), 600);
          }}
        />
      </View>
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: { padding: 16 },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  image: { width: '100%', aspectRatio: 1, backgroundColor: '#ddd', borderRadius: 12 },
  name: { fontSize: 22, fontWeight: '600', marginTop: 16 },
  price: { fontSize: 20, fontWeight: '600', color: '#1f8a3a', marginTop: 4 },
  category: { fontSize: 12, color: '#888', textTransform: 'uppercase', marginTop: 4 },
  description: { fontSize: 14, marginTop: 16, lineHeight: 20 },
  button: { marginTop: 24 },
});

export default ProductDetailScreen;
