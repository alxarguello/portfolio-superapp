/**
 * Payment → Confirmation step (post-initiation). The native PaymentViewModel
 * has already returned an opKey; this screen asks the user to finalize the
 * pending operation. Distinct from MakePaymentScreen which is the Review
 * step — see ADR-015 for why two confirm screens must look distinct.
 *
 * Primary content: merchant, amount, method (matches what the user just
 * approved on the Review step). opKey appears as supplementary "Reference".
 */
import React from 'react';
import { Button, StyleSheet, Text, View } from 'react-native';
import { emitAction } from '../../types/bridges';

interface Props {
  opKey: string;
  merchantId: string;
  merchantName?: string;
  amount: string;
  method: string;
}

const SCREEN_NAME = 'ConfirmationScreen';

const ConfirmationScreen: React.FC<Props> = ({ opKey, merchantId, merchantName, amount, method }) => {
  const formattedAmount = formatAmount(amount);

  return (
    <View style={styles.container}>
      <Text style={styles.title}>Confirm Payment</Text>
      <Text style={styles.subtitle}>Confirm the pending operation</Text>

      <View style={styles.card}>
        <Row label="Merchant" value={merchantName ?? merchantId} />
        <Row label="Amount" value={formattedAmount} />
        <Row label="Via" value={methodLabel(method)} />
        <Row label="Reference" value={`${opKey.slice(0, 8)}…`} />
      </View>

      <View style={styles.buttons}>
        <Button title="Confirm" onPress={() => emitAction(SCREEN_NAME, { action: 'confirm', opKey })} />
        <View style={styles.spacer} />
        <Button title="Cancel" color="#888" onPress={() => emitAction(SCREEN_NAME, { action: 'cancel', opKey })} />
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

function methodLabel(method: string): string {
  switch (method.toUpperCase()) {
    case 'CARD':
      return 'Card';
    case 'BANK':
      return 'Bank';
    case 'MERCHANT':
      return 'Merchant';
    default:
      return method || '—';
  }
}

function formatAmount(amount: string): string {
  const n = parseFloat(amount);
  if (Number.isNaN(n)) return amount ? `$${amount}` : '—';
  return `$${n.toFixed(2)}`;
}

const styles = StyleSheet.create({
  container: { flex: 1, padding: 24, justifyContent: 'center' },
  title: { fontSize: 28, fontWeight: '600', textAlign: 'center' },
  subtitle: { fontSize: 16, textAlign: 'center', color: '#666', marginTop: 8, marginBottom: 24 },
  card: { backgroundColor: '#f4f4f6', borderRadius: 12, padding: 16, marginBottom: 32 },
  row: { flexDirection: 'row', justifyContent: 'space-between', paddingVertical: 6 },
  rowLabel: { color: '#666', fontSize: 14 },
  rowValue: { fontSize: 16 },
  buttons: { flexDirection: 'column' },
  spacer: { height: 12 },
});

export default ConfirmationScreen;
