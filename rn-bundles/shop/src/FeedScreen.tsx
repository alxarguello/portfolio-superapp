/**
 * Shop → Feed. Grid of products with infinite scroll and pull-to-refresh,
 * served from the native LoadCatalogueUseCase via NetworkBridge endpoint
 * `/v1/shop/products?page={n}&category={c}` (Phase 12 wires the actual
 * NetworkBridge → MockWebServer route).
 *
 * Tap a product → emits `openProduct` action; the native Shop entry point
 * resolves it to NavigationIntent.OpenProduct(id).
 */
import React, { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Image,
  RefreshControl,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { emitAction, formatCents } from '../../types/bridges';

interface Product {
  id: string;
  name: string;
  priceInCents: number;
  category: string;
  imageUrl: string;
}

interface CataloguePage {
  products: Product[];
  nextPage: number | null;
}

const SCREEN_NAME = 'FeedScreen';
const PAGE_SIZE = 20;

const FeedScreen: React.FC = () => {
  const [items, setItems] = useState<Product[]>([]);
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(true);
  const [loading, setLoading] = useState(false);
  const [refreshing, setRefreshing] = useState(false);

  const loadPage = useCallback(async (pageIdx: number, replace: boolean) => {
    if (loading) return;
    setLoading(true);
    try {
      const res = await globalThis.NetworkBridge.request<CataloguePage>({
        method: 'GET',
        path: '/v1/shop/products',
        query: { page: pageIdx, size: PAGE_SIZE, category: 'all' },
        priority: 'NORMAL',
      });
      setItems((prev) => (replace ? res.body.products : [...prev, ...res.body.products]));
      setPage(pageIdx);
      setHasMore(res.body.nextPage != null);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [loading]);

  useEffect(() => {
    loadPage(0, true);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onRefresh = useCallback(() => {
    setRefreshing(true);
    loadPage(0, true);
  }, [loadPage]);

  const onEndReached = useCallback(() => {
    if (hasMore && !loading) loadPage(page + 1, false);
  }, [hasMore, loading, page, loadPage]);

  return (
    <FlatList
      data={items}
      keyExtractor={(p) => p.id}
      numColumns={2}
      contentContainerStyle={styles.grid}
      refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
      onEndReachedThreshold={0.5}
      onEndReached={onEndReached}
      ListFooterComponent={loading && !refreshing ? <ActivityIndicator style={styles.footer} /> : null}
      renderItem={({ item }) => (
        <TouchableOpacity
          style={styles.card}
          onPress={() => emitAction(SCREEN_NAME, { action: 'openProduct', productId: item.id })}
        >
          <Image source={{ uri: item.imageUrl }} style={styles.image} />
          <Text style={styles.name} numberOfLines={1}>{item.name}</Text>
          <Text style={styles.price}>{formatCents(item.priceInCents)}</Text>
        </TouchableOpacity>
      )}
    />
  );
};

const styles = StyleSheet.create({
  grid: { padding: 8 },
  card: { flex: 1 / 2, margin: 8, borderRadius: 12, overflow: 'hidden', backgroundColor: '#f4f4f6' },
  image: { width: '100%', aspectRatio: 1, backgroundColor: '#ddd' },
  name: { fontSize: 14, padding: 8, paddingBottom: 0 },
  price: { fontSize: 14, fontWeight: '600', padding: 8, paddingTop: 4 },
  footer: { padding: 16 },
});

export default FeedScreen;
