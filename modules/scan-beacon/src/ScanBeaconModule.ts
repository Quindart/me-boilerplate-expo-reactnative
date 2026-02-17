// import { NativeModule, requireNativeModule } from "expo"

// import { BeaconSignal, ScanBeaconModuleEvents, ScanBeaconState } from "./ScanBeacon.types"

// export interface RssiConfig {
//   rssiHistorySize?: number
//   expSmoothing?: number
//   rssiThreshold?: number
//   confidenceDecayRate?: number
//   maxCandidates?: number
// }

// export interface ScanBeaconProps {
//   callbackInterval: number
//   validIds: string[]
//   streamRawData: boolean
//   config?: RssiConfig
// }

// declare class ScanBeaconModule extends NativeModule<ScanBeaconModuleEvents> {
//   // Scanner functionality
//   initialize(props: ScanBeaconProps): Promise<void>
//   getStateOfScan(): ScanBeaconState
//   startScan(): Promise<ScanBeaconState>
//   stopScan(): Promise<ScanBeaconState>
//   forceRefresh(): Promise<ScanBeaconState>
//   updateCallbackInterval(interval: number): Promise<number>

//   // Constants
//   readonly STATE_SCANNING: string
//   readonly STATE_NOT_SCANNING: string
//   readonly STATE_BLUETOOTH_UNSUPPORTED: string
//   readonly STATE_UNAUTHORIZED: string
//   readonly STATE_BLUETOOTH_OFF: string

//   // Legacy functionality
//   readonly PI: number
//   setValueAsync(value: string): Promise<void>
// }

// // This call loads the native module object from the JSI.
// export const ScanBeaconNativeModule = requireNativeModule<ScanBeaconModule>("ScanBeacon")

// // Keep track of callbacks
// let onDataCallbacks: ((beacons: BeaconSignal[]) => void)[] = []
// let onStatusCallbacks: ((status: ScanBeaconState) => void)[] = []

// // Setup event listeners for beacon data and status - will be active for the module's lifetime
// ScanBeaconNativeModule.addListener("onData", (event: { beacons: string }) => {
//   try {
//     const beacons = JSON.parse(event.beacons) as BeaconSignal[]
//     onDataCallbacks.forEach((callback) => {
//       callback(beacons)
//     })
//   } catch (error) {
//     console.error("Error parsing beacon data:", error)
//   }
// })

// ScanBeaconNativeModule.addListener("onStatus", (event: { status: ScanBeaconState }) => {
//   try {
//     const status = event.status
//     onStatusCallbacks.forEach((callback) => {
//       callback(status)
//     })
//   } catch (error) {
//     console.error("Error handling status update:", error)
//   }
// })

// /**
//  * Exported module with added callback functionality
//  */
// export default {
//   // Scanner functionality
//   initialize: ScanBeaconNativeModule.initialize.bind(ScanBeaconNativeModule),

//   // Direct properties from native module
//   get stateOfScan(): ScanBeaconState {
//     return ScanBeaconNativeModule.getStateOfScan() as ScanBeaconState
//   },

//   // Scanner methods
//   startScan: ScanBeaconNativeModule.startScan.bind(ScanBeaconNativeModule),
//   stopScan: ScanBeaconNativeModule.stopScan.bind(ScanBeaconNativeModule),
//   forceRefresh:
//     ScanBeaconNativeModule.forceRefresh?.bind(ScanBeaconNativeModule) ||
//     (() => Promise.resolve("not_available")),
//   updateCallbackInterval:
//     ScanBeaconNativeModule.updateCallbackInterval?.bind(ScanBeaconNativeModule) ||
//     (() => Promise.resolve(1.0)),

//   // Register callback for onData event
//   onData(callback: (beacons: BeaconSignal[]) => void): () => void {
//     onDataCallbacks.push(callback)

//     // Return cleanup function
//     return () => {
//       onDataCallbacks = onDataCallbacks.filter((cb) => cb !== callback)
//     }
//   },

//   // Register callback for onStatus event
//   onStatus(callback: (status: ScanBeaconState) => void): () => void {
//     onStatusCallbacks.push(callback)

//     // Return cleanup function
//     return () => {
//       onStatusCallbacks = onStatusCallbacks.filter((cb) => cb !== callback)
//     }
//   },

//   // Legacy functionality
//   PI: ScanBeaconNativeModule.PI,
//   setValueAsync: ScanBeaconNativeModule.setValueAsync.bind(ScanBeaconNativeModule),
// }
