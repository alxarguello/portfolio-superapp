/**
 * Payment → Make Payment (Review) — RN replacement for the native MakePayment route.
 *
 * Shows the merchant + amount as primary content (per ADR-015) with method
 * selection. Pre-fills from props supplied by the native ShopEntryPoint /
 * PaymentEntryPoint. Primary button reads "Pay $X.XX" (action-specific).
 */
import React, { useMemo, useState } from 'react';
import { Button, StyleSheet, Text, TextInput, View } from 'react-native';
import { emitAction } from '../../types/bridges';

interface Props {
  merchantId: string;
  merchantName?: string;
  defaultAmount?: string;
  paymentId?: string;
}

const SCREEN_NAME = 'MakePaymentScreen';

const MakePaymentScreen: React.FC<Props> = ({ merchantId, merchantName, defaultAmount, paymentId }) => {
  const [amount, setAmount] = useState(defaultAmount ?? '');
  const [method, setMethod] = useState<'CARD' | 'BANK'>('CARD');
  const formattedAmount = useMemo(() => formatAmount(amount), [amount]);

  return (
    <View style={styles.container}>
      <Text style={styles.title}>Review Payment</Text>
      <Text style={styles.subtitle}>Review the details and tap Pay to submit</Text>

      <View style={styles.card}>
        <Row label="Merchant" value={merchantName ?? merchantId} />
        <Row label="Amount" value={formattedAmount} />
        <Row label="Via" value={method === 'CARD' ? 'Card' : 'Bank'} />
        {paymentId ? <Row label="Bill" value={paymentId} /> : null}
      </View>

      <Text style={styles.sectionTitle}>Amount</Text>
      <TextInput
        style={styles.input}
        keyboardType="decimal-pad"
        placeholder="0.00"
        value={amount}
        onChangeText={setAmount}
      />

      <Text style={styles.sectionTitle}>Payment Method</Text>
      <View style={styles.methodRow}>
        <MethodPill label="Card" selected={method === 'CARD'} onPress={() => setMethod('CARD')} />
        <MethodPill label="Bank" selected={method === 'BANK'} onPress={() => setMethod('BANK')} />
      </View>

      <View style={styles.buttons}>
        <Button
          title={`Pay ${formattedAmount}`}
          onPress={() => emitAction(SCREEN_NAME, { action: 'pay', merchantId, amount, method, paymentId })}
        />
        <View style={styles.spacer} />
        <Button
          title="Cancel"
          color="#888"
          onPress={() => emitAction(SCREEN_NAME, { action: 'cancel' })}
        />
      </View>
    </View>
  );
};

const Row: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <View style={styles.row}>
    <Text style={styles.rowLabel}>{label}</Text>
    <Text style={styles.rowValue}>{value}</Text>
  </View>
);

const MethodPill: React.FC<{ label: string; selected: boolean; onPress: () => void }> = ({ label, selected, onPress }) => (
  <View style={[styles.pill, selected && styles.pillSelected]} onTouchEnd={onPress}>
    <Text style={[styles.pillText, selected && styles.pillTextSelected]}>{label}</Text>
  </View>
);

function formatAmount(amount: string): string {
  const n = parseFloat(amount);
  if (Number.isNaN(n)) return amount ? `$${amount}` : '—';
  return `$${n.toFixed(2)}`;
}

const styles = StyleSheet.create({
  container: { flex: 1, padding: 24 },
  title: { fontSize: 28, fontWeight: '600', textAlign: 'center', marginTop: 16 },
  subtitle: { fontSize: 14, textAlign: 'center', color: '#666', marginTop: 8, marginBottom: 24 },
  card: { backgroundColor: '#f4f4f6', borderRadius: 12, padding: 16, marginBottom: 24 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 6 },
  rowLabel: { color: '#666', fontSize: 14 },
  rowValue: { fontSize: 16 },
  sectionTitle: { fontSize: 14, color: '#666', marginTop: 12, marginBottom: 6 },
  input: { borderWidth: 1, borderColor: '#ccc', borderRadius: 8, padding: 12, fontSize: 16 },
  methodRow: { flexDirection: 'row' },
  pill: { borderWidth: 1, borderColor: '#ccc', borderRadius: 999, paddingHorizontal: 16, paddingVertical: 8, marginRight: 8 },
  pillSelected: { backgroundColor: '#1f8a3a', borderColor: '#1f8a3a' },
  pillText: { color: '#333' },
  pillTextSelected: { color: '#fff', fontWeight: '600' },
  buttons: { marginTop: 'auto', paddingBottom: 16 },
  spacer: { height: 12 },
});

export default MakePaymentScreen;
