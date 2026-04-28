/**
 * Trading → Dashboard. Subscribes to TickBridge for live price updates
 * (~5Hz batched native-side per ADR-013). Renders one card per symbol;
 * each card is `React.memo`'d on `{ symbol, price }` so a tick to one
 * symbol does not re-render unrelated cards.
 *
 * Buy/Sell buttons fire NativeCallback `trade` events; the native side
 * routes to NavigationIntent.ExecuteTrade(symbol, side).
 */
import React, { memo, useEffect, useMemo, useState } from 'react';
import { Button, ScrollView, StyleSheet, Text, View } from 'react-native';
import { emitAction, formatCents } from '../../types/bridges';

interface PortfolioPosition {
  symbol: string;
  shares: number;
  averageCostCents: number;
}

interface PortfolioSnapshot {
  totalValueCents: number;
  positions: PortfolioPosition[];
}

interface TickPayload {
  symbol: string;
  price: number;
  timestamp: number;
}

const SCREEN_NAME = 'TradingDashboard';

const TradingDashboard: React.FC = () => {
  const [portfolio, setPortfolio] = useState<PortfolioSnapshot | null>(null);
  const [prices, setPrices] = useState<Record<string, number>>({});

  // One-shot portfolio fetch
  useEffect(() => {
    let cancelled = false;
    globalThis.NetworkBridge.request<PortfolioSnapshot>({
      method: 'GET',
      path: '/v1/trading/portfolio',
      priority: 'NORMAL',
    }).then((res) => {
      if (!cancelled) setPortfolio(res.body);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  // Subscribe to live ticks
  useEffect(() => {
    const unsubscribe = globalThis.TickBridge.register(SCREEN_NAME, (jsonPayload: string) => {
      try {
        const ticks = JSON.parse(jsonPayload) as TickPayload[];
        setPrices((prev) => {
          const next = { ...prev };
          for (const t of ticks) next[t.symbol] = t.price;
          return next;
        });
      } catch {
        // ignore malformed batch
      }
    });
    return unsubscribe;
  }, []);

  const totalValue = useMemo(() => {
    if (!portfolio) return undefined;
    // Recompute total using live prices when available, fall back to avg cost.
    return portfolio.positions.reduce((sum, p) => {
      const livePrice = prices[p.symbol];
      const priceCents = livePrice != null ? Math.round(livePrice * 100) : p.averageCostCents;
      return sum + p.shares * priceCents;
    }, 0);
  }, [portfolio, prices]);

  if (!portfolio) {
    return (
      <View style={styles.center}>
        <Text>Loading portfolio…</Text>
      </View>
    );
  }

  return (
    <ScrollView contentContainerStyle={styles.container}>
      <View style={styles.summary}>
        <Text style={styles.summaryLabel}>Portfolio Value</Text>
        <Text style={styles.summaryValue}>{formatCents(totalValue)}</Text>
      </View>

      {portfolio.positions.map((pos) => (
        <StockCard
          key={pos.symbol}
          symbol={pos.symbol}
          shares={pos.shares}
          averageCostCents={pos.averageCostCents}
          livePrice={prices[pos.symbol]}
        />
      ))}
    </ScrollView>
  );
};

interface StockCardProps {
  symbol: string;
  shares: number;
  averageCostCents: number;
  livePrice: number | undefined;
}

const StockCard = memo(function StockCard({ symbol, shares, averageCostCents, livePrice }: StockCardProps) {
  const livePriceCents = livePrice != null ? Math.round(livePrice * 100) : undefined;
  const positionValueCents = (livePriceCents ?? averageCostCents) * shares;
  const change = livePriceCents != null ? livePriceCents - averageCostCents : 0;
  const changePct = livePriceCents != null && averageCostCents > 0 ? (change / averageCostCents) * 100 : 0;

  return (
    <View style={styles.card}>
      <View style={styles.cardTop}>
        <Text style={styles.symbol}>{symbol}</Text>
        <Text style={styles.livePrice}>{formatCents(livePriceCents) ?? '—'}</Text>
      </View>
      <View style={styles.cardMid}>
        <Text style={styles.cardMeta}>{shares} shares · avg {formatCents(averageCostCents)}</Text>
        <Text style={[styles.change, { color: change >= 0 ? '#1f8a3a' : '#b3261e' }]}>
          {change >= 0 ? '+' : ''}{changePct.toFixed(2)}%
        </Text>
      </View>
      <View style={styles.cardBottom}>
        <Text style={styles.position}>{formatCents(positionValueCents)}</Text>
        <View style={styles.actions}>
          <View style={styles.actionBtn}>
            <Button title="Buy" onPress={() => emitAction(SCREEN_NAME, { action: 'trade', symbol, side: 'BUY' })} />
          </View>
          <View style={styles.actionBtn}>
            <Button title="Sell" color="#b3261e" onPress={() => emitAction(SCREEN_NAME, { action: 'trade', symbol, side: 'SELL' })} />
          </View>
        </View>
      </View>
    </View>
  );
});

const styles = StyleSheet.create({
  container: { padding: 16 },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  summary: { backgroundColor: '#0d2c4f', borderRadius: 12, padding: 20, marginBottom: 16 },
  summaryLabel: { color: '#cfd8e3', fontSize: 14 },
  summaryValue: { color: '#fff', fontSize: 30, fontWeight: '700', marginTop: 4 },
  card: { backgroundColor: '#f4f4f6', borderRadius: 12, padding: 16, marginBottom: 12 },
  cardTop: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline' },
  cardMid: { flexDirection: 'row', justifyContent: 'space-between', marginTop: 4 },
  cardBottom: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: 12 },
  symbol: { fontSize: 18, fontWeight: '700' },
  livePrice: { fontSize: 18, fontWeight: '600' },
  cardMeta: { fontSize: 12, color: '#666' },
  change: { fontSize: 12, fontWeight: '600' },
  position: { fontSize: 16, fontWeight: '600' },
  actions: { flexDirection: 'row' },
  actionBtn: { marginLeft: 8 },
});

export default TradingDashboard;
