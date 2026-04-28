/**
 * Payment → Receipt. Shown after the operation transitions to CONFIRMED.
 * Read-only summary; "Done" returns the user to the Payment vertical's
 * entry point. This is NOT a confirmation step — no commitment happens
 * here — so per ADR-015 the primary visual content is the result, not
 * a Confirm button. The opKey is still shown for support traceability.
 */
import React from 'react';
import { Button, StyleSheet, Text, View } from 'react-native';
import { emitAction } from '../../types/bridges';

interface Props {
  opKey: string;
  merchantName?: string;
  amount: string;
  method: string;
  timestamp?: string;
}

const SCREEN_NAME = 'ReceiptScreen';

const ReceiptScreen: React.FC<Props> = ({ opKey, merchantName, amount, method, timestamp }) => {
  return (
    <View style={styles.container}>
      <View style={styles.checkmark}>
        <Text style={styles.checkmarkText}>✓</Text>
      </View>
      <Text style={styles.title}>Payment Confirmed</Text>
      <Text style={styles.subtitle}>{`${formatAmount(amount)} to ${merchantName ?? '—'}`}</Text>

      <View style={styles.card}>
        <Row label="Method" value={method} />
        <Row label="Reference" value={opKey} />
        {timestamp ? <Row label="Time" value={timestamp} /> : null}
      </View>

      <Button title="Done" onPress={() => emitAction(SCREEN_NAME, { action: 'done', opKey })} />
    </View>
  );
};

const Row: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <View style={styles.row}>
    <Text style={styles.rowLabel}>{label}</Text>
    <Text style={styles.rowValue} numberOfLines={1} ellipsizeMode="middle">{value}</Text>
  </View>
);

function formatAmount(amount: string): string {
  const n = parseFloat(amount);
  if (Number.isNaN(n)) return amount ? `$${amount}` : '—';
  return `$${n.toFixed(2)}`;
}

const styles = StyleSheet.create({
  container: { flex: 1, padding: 24, alignItems: 'center', justifyContent: 'center' },
  checkmark: { width: 72, height: 72, borderRadius: 36, backgroundColor: '#1f8a3a', alignItems: 'center', justifyContent: 'center', marginBottom: 16 },
  checkmarkText: { color: '#fff', fontSize: 40, fontWeight: '700' },
  title: { fontSize: 24, fontWeight: '600' },
  subtitle: { fontSize: 16, color: '#666', marginTop: 4, marginBottom: 24 },
  card: { backgroundColor: '#f4f4f6', borderRadius: 12, padding: 16, alignSelf: 'stretch', marginBottom: 32 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 6 },
  rowLabel: { color: '#666', fontSize: 14 },
  rowValue: { fontSize: 14, maxWidth: '60%' },
});

export default ReceiptScreen;
