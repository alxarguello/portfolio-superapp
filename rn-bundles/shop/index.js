// Phase 10 stub bundle entry point — registers the three Shop screens.
// Phase 11 replaces the .tsx files with real implementations and wires
// Metro/build pipeline. The native ShopEntryPoint references these screen
// names: "FeedScreen", "ProductDetailScreen", "CartScreen".
import { AppRegistry } from 'react-native';
import FeedScreen from './src/FeedScreen';
import ProductDetailScreen from './src/ProductDetailScreen';
import CartScreen from './src/CartScreen';

AppRegistry.registerComponent('FeedScreen', () => FeedScreen);
AppRegistry.registerComponent('ProductDetailScreen', () => ProductDetailScreen);
AppRegistry.registerComponent('CartScreen', () => CartScreen);
