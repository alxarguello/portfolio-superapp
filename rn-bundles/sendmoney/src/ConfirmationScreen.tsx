/**
 * SendMoney → Confirmation step (RN replacement for native SendMoneyConfirmScreen).
 *
 * Conforms to ADR-015 / Confirmation Step Display Contract: shows recipient,
 * amount, method as primary content; opKey appears as a supplementary
 * "Reference" line. Primary button label is action-specific ("Send $X.XX").
 */
import React from 'react';
import { Button, StyleSheet, Text, View } from 'react-native';
import { emitAction } from '../../types/bridges';

interface Props {
  opKey: string;
  recipient: string;
  amount: string;
  method: string;
}

const SCREEN_NAME = 'ConfirmationScreen';

const ConfirmationScreen: React.FC<Props> = ({ opKey, recipient, amount, method }) => {
  const formattedAmount = formatAmount(amount);

  return (
    <View style={styles.container}>
      <Text style={styles.title}>Confirm Transfer</Text>
      <Text style={styles.subtitle}>Review the details before sending</Text>

      <View style={styles.card}>
        <Row label="To" value={recipient || '—'} />
        <Row label="Amount" value={formattedAmount} />
        <Row label="Via" value={methodLabel(method)} />
        <Row label="Reference" value={`${opKey.slice(0, 8)}…`} />
      </View>

      <View style={styles.buttons}>
        <Button title={`Send ${formattedAmount}`} onPress={() => emitAction(SCREEN_NAME, { action: 'confirm', opKey })} />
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
    case 'EMAIL':
      return 'Email';
    case 'SMS':
      return 'SMS';
    case 'QR':
      return 'QR Code';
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
