/**
 * SendMoney → Transfer history (RN-only screen).
 *
 * Reads pages of transfers from NetworkBridge and renders them in a flat
 * list. Pull-to-refresh re-fetches page 0. NetworkBridge is the only path
 * to native — no shared in-process state, so we don't need any contract
 * beyond fetching and rendering.
 */
import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, FlatList, RefreshControl, StyleSheet, Text, View } from 'react-native';
import { formatCents } from '../../types/bridges';

interface TransferSummary {
  id: string;
  recipient: string;
  amountCents: number;
  method: string;
  state: 'PENDING' | 'CONFIRMED' | 'FAILED';
  createdAt: number;
}

const HistoryScreen: React.FC = () => {
  const [items, setItems] = useState<TransferSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async () => {
    try {
      const res = await globalThis.NetworkBridge.request<{ transfers: TransferSummary[] }>({
        method: 'GET',
        path: '/v1/sendmoney/history',
        priority: 'NORMAL',
      });
      setItems(res.body.transfers);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const onRefresh = useCallback(() => {
    setRefreshing(true);
    load();
  }, [load]);

  if (loading) {
    return (
      <View style={styles.center}>
        <ActivityIndicator />
      </View>
    );
  }

  return (
    <FlatList
      data={items}
      keyExtractor={(item) => item.id}
      refreshControl={<RefreshControl refreshing={refreshing} onRefresh={onRefresh} />}
      ListEmptyComponent={() => (
        <View style={styles.center}>
          <Text style={styles.empty}>No transfers yet</Text>
        </View>
      )}
      renderItem={({ item }) => (
        <View style={styles.row}>
          <View style={styles.rowMain}>
            <Text style={styles.recipient}>{item.recipient}</Text>
            <Text style={styles.method}>{item.method.toLowerCase()}</Text>
          </View>
          <View style={styles.rowMeta}>
            <Text style={styles.amount}>{formatCents(item.amountCents)}</Text>
            <Text style={[styles.state, stateColor(item.state)]}>{item.state}</Text>
          </View>
        </View>
      )}
    />
  );
};

function stateColor(state: TransferSummary['state']) {
  switch (state) {
    case 'CONFIRMED':
      return { color: '#1f8a3a' };
    case 'PENDING':
      return { color: '#a36a00' };
    case 'FAILED':
      return { color: '#b3261e' };
  }
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: 32 },
  empty: { color: '#666', fontSize: 16 },
  row: { flexDirection: 'row', padding: 16, borderBottomWidth: 1, borderBottomColor: '#eee' },
  rowMain: { flex: 1 },
  rowMeta: { alignItems: 'flex-end' },
  recipient: { fontSize: 16 },
  method: { fontSize: 12, color: '#888', marginTop: 2 },
  amount: { fontSize: 16, fontWeight: '600' },
  state: { fontSize: 11, marginTop: 4, fontWeight: '600' },
});

export default HistoryScreen;
