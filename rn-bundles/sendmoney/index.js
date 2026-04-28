// Phase 11 entry point — registers SendMoney's RN screens with AppRegistry.
// The native ShopEntryPoint / SendMoneyEntryPoint references screen names
// "ConfirmationScreen" and "HistoryScreen" (see lib/rn-bridge/.../ReactNativeScreen.kt).
import { AppRegistry } from 'react-native';
import ConfirmationScreen from './src/ConfirmationScreen';
import HistoryScreen from './src/HistoryScreen';

AppRegistry.registerComponent('ConfirmationScreen', () => ConfirmationScreen);
AppRegistry.registerComponent('HistoryScreen', () => HistoryScreen);
