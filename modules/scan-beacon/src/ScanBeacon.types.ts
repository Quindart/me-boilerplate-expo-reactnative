// /**
//  * Single beacon signal data
//  */
// export type BeaconSignal = {
//   id: string;
//   rssi: number;
//   name?: string;
//   filtered?: boolean;
// };

// /**
//  * Events provided by the scan-beacon module
//  */
// export type ScanBeaconModuleEvents = {
//   onChange: (params: ChangeEventPayload) => void;
//   onData: (params: BeaconDataEventPayload) => void;
//   onStatus: (params: StatusEventPayload) => void;
// };

// /**
//  * Legacy event data format
//  */
// export type ChangeEventPayload = {
//   value: string;
// };

// /**
//  * Beacon data event payload
//  */
// export type BeaconDataEventPayload = {
//   beacons: string; // JSON string of BeaconSignal[]
// };

// /**
//  * Status event payload
//  */
// export type StatusEventPayload = {
//   status: ScanBeaconState;
// };

// /**
//  * Possible states for the beacon scanner
//  */
// export type ScanBeaconState =
//   | 'not_initialized'
//   | 'scanning'
//   | 'not_scanning'
//   | 'bluetooth_unsupported'
//   | 'unauthorized'
//   | 'bluetooth_off';
