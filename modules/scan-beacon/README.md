# ScanBeacon Module

A React Native module for scanning BLE beacons using the AltBeacon library, specifically designed for museum indoor positioning systems.

## Features

- **AltBeacon Library Integration**: Uses the industry-standard AltBeacon library for robust beacon detection
- **Advanced RSSI Processing**: Includes exponential smoothing and median filtering for stable readings
- **iBeacon Support**: Built-in support for iBeacon format
- **React Native Compatible**: Seamless integration with Expo modules

## Installation

This module is integrated into your React Native app as part of the beacon scanning system.

## Usage

```typescript
import ScanBeaconModule from 'modules/scan-beacon/src/ScanBeaconModule';

// Initialize the scanner
await ScanBeaconModule.initialize({
  callbackInterval: 1.0,
  validIds: ["80:EC:CC:CF:61:B2", "E0:99:1C:7C:C4:2C"],
  streamRawData: true,
  config: {
    rssiHistorySize: 1,
    expSmoothing: 0.4,
  },
});

// Set up listeners
const unsubscribeData = ScanBeaconModule.onData((beacons) => {
  console.log('Detected beacons:', beacons);
});

const unsubscribeStatus = ScanBeaconModule.onStatus((status) => {
  console.log('Scanner status:', status);
});

// Start scanning
await ScanBeaconModule.startScan();

// Stop scanning
await ScanBeaconModule.stopScan();

// Cleanup
unsubscribeData();
unsubscribeStatus();
```

## Configuration Options

- **callbackInterval**: How often to report beacon data (in seconds)
- **validIds**: Array of beacon MAC addresses to filter for
- **streamRawData**: Whether to use advanced RSSI processing
- **config.rssiHistorySize**: Number of RSSI readings to keep for median filtering
- **config.expSmoothing**: Exponential smoothing factor (0.0-1.0)

## Beacon Data Format

Each detected beacon returns:
```typescript
{
  id: string;        // Beacon MAC address
  rssi: number;      // Signal strength
  name: string;      // Beacon name
  distance: number;  // Calculated distance in meters
}
```

## Scanner States

- `not_initialized`: Module not initialized
- `scanning`: Currently scanning for beacons
- `not_scanning`: Ready but not scanning
- `bluetooth_unsupported`: Device doesn't support BLE
- `unauthorized`: Missing required permissions
- `bluetooth_off`: Bluetooth is disabled

## Permissions Required

### Android
- `BLUETOOTH` / `BLUETOOTH_SCAN` (API 31+)
- `BLUETOOTH_ADMIN` (API 30-)
- `ACCESS_FINE_LOCATION`
- `ACCESS_COARSE_LOCATION`

### iOS
- `NSBluetoothAlwaysUsageDescription`
- `NSBluetoothPeripheralUsageDescription`

## Implementation Details

This module integrates:
- **DnmBeaconManager**: Main beacon scanning manager using AltBeacon
- **RssiProcessor**: Advanced signal processing with smoothing and filtering
- **ScanConfig**: Configuration management for scanning parameters
- **BeaconResult**: Structured beacon data with distance calculation

The implementation provides:
1. Robust beacon detection using AltBeacon library
2. Advanced RSSI filtering for stable readings
3. Distance calculation using path loss models
4. Efficient event-driven architecture for React Native integration
