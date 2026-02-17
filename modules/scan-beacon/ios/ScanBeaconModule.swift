import ExpoModulesCore
import CoreBluetooth

// Beacon data structure
struct Beacon: Codable {
    let id: String
    let name: String
    let rssi: Float
}

struct BeaconData {
    let id: String
    var name: String?
    var rssiHistory: [Float]
    var filteredRssi: Float
    var lastUpdated: TimeInterval
}

// Separate delegate class to handle Bluetooth functionality
class BluetoothDelegate: NSObject, CBCentralManagerDelegate {
    weak var module: ScanBeaconModule?
    
    init(module: ScanBeaconModule) {
        self.module = module
        super.init()
    }
    
    func centralManagerDidUpdateState(_ central: CBCentralManager) {
        guard let module = module else { return }
        switch central.state {
        case .poweredOn:
            if module.isIniting {
                module.isIniting = false
                _ = module.startScan()
            }
            if module.isScanning {
                _ = module.startScan()
            }
        case .poweredOff, .unauthorized, .unsupported:
            module.stopScan()
            module.beacons.removeAll()
        default:
            break
        }
    }
    
    func centralManager(_ central: CBCentralManager, didDiscover peripheral: CBPeripheral, advertisementData: [String : Any], rssi RSSI: NSNumber) {
        guard let module = module else { return }
        if let name = peripheral.name, !name.isEmpty, module.validBeaconIds.contains(name) {
            if module.isStreamRawData {
                // Process RSSI and update confidence scores
                let beaconId = peripheral.identifier.uuidString
                module.processRssi(beaconId: beaconId, rawRssi: RSSI.floatValue, name: peripheral.name)
                module.updateConfidenceScores(beaconId: beaconId)
                // Calculate best beacons and update state
                let bestBeacons = module.calculateBestBeacons()
                module.updateBestBeacons(newBeacons: bestBeacons)
            } else {
                let beacon = Beacon(id: peripheral.identifier.uuidString, name: name, rssi: RSSI.floatValue)
                // Remove old beacon with same ID if exists
                if let index = module.beacons.firstIndex(where: { $0.id == beacon.id }) {
                    module.beacons.remove(at: index)
                }
                
                // Add new beacon data
                module.beacons.append(beacon)
            }
        }
    }
}

public class ScanBeaconModule: Module {
    
    // BLE Manager properties
    private var centralManager: CBCentralManager?
    private var bluetoothDelegate: BluetoothDelegate?
    var isIniting = false
    var isScanning = false
    private var timer: Timer?
    var beacons: [Beacon] = []
    
    // Beacon data processing
    private var beaconsData: [String: BeaconData] = [:]
    private var confidenceScores: [String: Float] = [:]
    private var currentBestBeacons: [Beacon] = []
    private var rssiHistorySize: Int = 1
    private var expSmoothing: Float = 0.4
    private var rssiThreshold: Float = -200
    private var confidenceDecayRate: Float = 1.0
    private var maxCandidates: Int = 100

    // Constants for UPDATE
    private var updateInterval: TimeInterval = 1.0
    var validBeaconIds: [String] = []
    var isStreamRawData: Bool = false
    
    // Cleanup
    deinit {
        stopScan()
    }
    
    public func definition() -> ModuleDefinition {
        Name("ScanBeacon")

        Constants([
            "STATE_SCANNING": "scanning",
            "STATE_NOT_SCANNING": "not_scanning",
            "STATE_BLUETOOTH_UNSUPPORTED": "bluetooth_unsupported",
            "STATE_UNAUTHORIZED": "unauthorized",
            "STATE_BLUETOOTH_OFF": "bluetooth_off"
        ])
        // Define events that can be sent to JavaScript
        Events("onChange", "onData", "onStatus")
        // Start scanning for beacons
        AsyncFunction("startScan") { () -> String in
            return self.startScan()
        }
        // Stop scanning for beacons
        AsyncFunction("stopScan") { () -> Void in
            return self.stopScan()
        }
        // Initialize with custom parameters using props object
        AsyncFunction("initialize") { (props: [String: Any]) -> Void in
            // Request location permission for beacon scanning
            if centralManager == nil {
                // Initialize Bluetooth manager
                bluetoothDelegate = BluetoothDelegate(module: self)
                centralManager = CBCentralManager(delegate: bluetoothDelegate, queue: nil)
                sendStatusEvent("initializing")
            }
            if let callbackInterval = props["callbackInterval"] as? Double {
                self.updateInterval = callbackInterval > 0 ? callbackInterval : 1.0
                if timer != nil {
                    timer?.invalidate()
                    setupTimer()
                }
            }
            if let validIds = props["validIds"] as? [String] {
                self.validBeaconIds = validIds
            }
            
            if let streamRawData = props["streamRawData"] as? Bool {
                self.isStreamRawData = streamRawData
            }
            
            // Extract RSSI processing configuration if provided
            if let config = props["config"] as? [String: Any] {
                if let historySize = config["rssiHistorySize"] as? Int {
                    self.rssiHistorySize = historySize
                }
                
                if let smoothing = config["expSmoothing"] as? Float {
                    self.expSmoothing = smoothing
                }
                
                if let threshold = config["rssiThreshold"] as? Float {
                    self.rssiThreshold = threshold
                }
                
                if let decayRate = config["confidenceDecayRate"] as? Float {
                    self.confidenceDecayRate = decayRate
                }
                
                if let candidates = config["maxCandidates"] as? Int {
                    self.maxCandidates = candidates
                }
            }
            
            print("Initialized with interval: \(self.updateInterval), valid IDs: \(self.validBeaconIds), streamRawData: \(self.isStreamRawData)")
            print("RSSI config: historySize=\(self.rssiHistorySize), expSmoothing=\(self.expSmoothing), threshold=\(self.rssiThreshold), decayRate=\(self.confidenceDecayRate), maxCandidates=\(self.maxCandidates)")
        }
        // Get current state as a function
        Function("getStateOfScan") { () -> String in
            if self.centralManager == nil {
                return "not_initialized"
            }
            
            switch self.centralManager!.state {
            case .poweredOn:
                return self.isScanning ? "scanning" : "not_scanning"
            case .poweredOff:
                return "bluetooth_off"
            case .unauthorized:
                return "unauthorized"
            case .unsupported:
                return "bluetooth_unsupported"
            default:
                return "not_scanning"
            }
        }
        AsyncFunction("setValueAsync") { (value: String) in
            self.sendEvent("onChange", [
                "value": value
            ])
        }
    }
    
    // Start scanning for beacons
    func startScan() -> String {
        if centralManager == nil {
            // Initialize Bluetooth manager
            bluetoothDelegate = BluetoothDelegate(module: self)
            centralManager = CBCentralManager(delegate: bluetoothDelegate, queue: nil)
            isIniting = true
            sendStatusEvent("initializing")
            return "initializing"
        }
        
        guard let centralManager = centralManager else {
            let status = "not_initialized"
            sendStatusEvent(status)
            return status
        }
        
        switch centralManager.state {
        case .poweredOn:
            // Start scanning for all devices
            centralManager.scanForPeripherals(withServices: nil, options: [CBCentralManagerScanOptionAllowDuplicatesKey: true])
            isScanning = true
            
            // Setup timer to send data periodically
            setupTimer()
            
            let status = "scanning"
            sendStatusEvent(status)
            return status
        case .poweredOff:
            let status = "bluetooth_off"
            sendStatusEvent(status)
            return status
        case .unauthorized:
            let status = "unauthorized"
            sendStatusEvent(status)
            return status
        case .unsupported:
            let status = "bluetooth_unsupported"
            sendStatusEvent(status)
            return status
        default:
            let status = "not_scanning"
            sendStatusEvent(status)
            return status
        }
    }
    
    // Stop scanning for beacons
    func stopScan() {
        guard let centralManager = centralManager, isScanning else { return }
        
        // Stop scanning
        centralManager.stopScan()
        isScanning = false
        
        // Invalidate timer
        timer?.invalidate()
        timer = nil
        
        // Send status event
        sendStatusEvent("not_scanning")
    }
    
    // Process RSSI without Kalman filter
    func processRssi(beaconId: String, rawRssi: Float, name: String? = nil) {
        let now = Date().timeIntervalSince1970
        var beaconData = beaconsData[beaconId]
        
        // Initialize if not exist
        if beaconData == nil {
            beaconData = BeaconData(
                id: beaconId,
                name: name,
                rssiHistory: [],
                filteredRssi: rawRssi,
                lastUpdated: now
            )
        } else if let name = name {
            // Update name if provided
            beaconData?.name = name
        }
        
        // Only use rawRssi
        let filtered = rawRssi
        
        // Exponential smoothing
        let smoothedRssi = expSmoothing * filtered + (1 - expSmoothing) * (beaconData?.filteredRssi ?? rawRssi)
        
        // Update RSSI history (fixed-size queue)
        var newHistory = beaconData?.rssiHistory ?? []
        newHistory.append(smoothedRssi)
        if newHistory.count > rssiHistorySize {
            newHistory = Array(newHistory.suffix(rssiHistorySize))
        }
        
        // Calculate median RSSI for stabilizing
        let sortedHistory = newHistory.sorted()
        let medianRssi = sortedHistory[sortedHistory.count / 2]
        
        // Update beacon data
        beaconData?.rssiHistory = newHistory
        beaconData?.filteredRssi = medianRssi
        beaconData?.lastUpdated = now
        
        // Store updated beacon data
        if let updatedBeacon = beaconData {
            beaconsData[beaconId] = updatedBeacon
        }
    }
    
    // Update confidence scores for beacons
    func updateConfidenceScores(beaconId: String) {
        // Increase confidence point for current beacon
        let currentScore = confidenceScores[beaconId] ?? 0
        confidenceScores[beaconId] = min(currentScore + 0.5, 5)
        
        // Decrease confidence for the others
        for (id, score) in confidenceScores {
            if id != beaconId {
                let decayedScore = max(score - confidenceDecayRate, 0)
                confidenceScores[id] = decayedScore
            }
        }
    }
    // Calculate best beacons based on RSSI and confidence
    func calculateBestBeacons() -> [Beacon] {
        let now = Date().timeIntervalSince1970
        let currentBestId = currentBestBeacons.first?.id
        
        // Get valid beacons (with good RSSI and recent updates)
        var validBeacons: [BeaconData] = []
        for (_, beaconData) in beaconsData {
            if beaconData.filteredRssi >= rssiThreshold && now - beaconData.lastUpdated < 10 {
                validBeacons.append(beaconData)
            }
        }
        
        if validBeacons.isEmpty {
            print("No valid beacons found.")
            return []
        }
        // Create scored beacons
        var scoredBeacons: [(beacon: BeaconData, score: Float, isAdjacent: Bool, isCurrentBest: Bool)] = []
        
        for beacon in validBeacons {
            let isAdjacent = true // Simplified adjacency check for now
            let isCurrentBest = beacon.id == currentBestId
            let confidenceScore = confidenceScores[beacon.id] ?? 0
            let totalScore = beacon.filteredRssi + confidenceScore
            
            scoredBeacons.append((beacon: beacon, score: totalScore, isAdjacent: isAdjacent, isCurrentBest: isCurrentBest))
        }
        
        // Sort beacons by priority
        scoredBeacons.sort { (a, b) -> Bool in
            if a.beacon.filteredRssi != b.beacon.filteredRssi {
                return a.beacon.filteredRssi > b.beacon.filteredRssi
            }
            if a.isCurrentBest != b.isCurrentBest {
                return a.isCurrentBest
            }
            if a.isAdjacent != b.isAdjacent {
                return a.isAdjacent
            }
            return a.score > b.score
        }
        
        // Convert to Beacon array and limit to maxCandidates
        let resultBeacons = scoredBeacons.prefix(maxCandidates).map { scoredBeacon -> Beacon in
            return Beacon(
                id: scoredBeacon.beacon.id,
                name: scoredBeacon.beacon.name ?? "Unknown",
                rssi: scoredBeacon.beacon.filteredRssi
            )
        }
        
        return Array(resultBeacons)
    }
    
    // Update best beacons and send event if changed
    func updateBestBeacons(newBeacons: [Beacon]) {
        if newBeacons.isEmpty {
            return
        }
        
        let newTopBeacons = Array(newBeacons.prefix(1))
        let currentTopBeacons = Array(currentBestBeacons.prefix(1))
        
        // Check if top beacons have changed
        var beaconsChanged = false
        if newTopBeacons.count > 0 && currentTopBeacons.count > 0 {
            beaconsChanged = newTopBeacons[0].id != currentTopBeacons[0].id
        } else if newTopBeacons.count != currentTopBeacons.count {
            beaconsChanged = true
        }
        
        if beaconsChanged {
            currentBestBeacons = newBeacons
            
            // Send event with new best beacons
            if let jsonData = try? JSONEncoder().encode(newTopBeacons),
               let jsonString = String(data: jsonData, encoding: .utf8) {
                sendEvent("onData", ["beacons": jsonString])
            }
        }
    }
    
    // Send beacon data to JavaScript
    private func sendBeaconData() {
        if !self.beacons.isEmpty {
            let jsonData = try? JSONEncoder().encode(self.beacons)
            if let jsonString = String(data: jsonData!, encoding: .utf8) {
                print("Callback Send Data\n" + jsonString)
                self.sendEvent("onData", ["beacons": jsonString])
                // self.beacons.removeAll()
            }
        } else {
            print("Callback Send Empty Data")
            self.sendEvent("onData", ["beacons": "[]"])
        }
    }
    
    // Setup timer to send data periodically
    private func setupTimer() {
        timer = Timer(timeInterval: updateInterval, repeats: true) { [weak self] _ in
            guard let self = self else { return }
            self.sendBeaconData()
        }
        
        // Make sure to add the timer to the main run loop
        if let timer = timer {
            RunLoop.main.add(timer, forMode: .common)
        }
    }
    // Helper method to send state change event
    private func sendStateEvent(_ state: String) {
        sendEvent("onChange", ["value": state])
    }
    // Helper method to send status event
    private func sendStatusEvent(_ status: String) {
        sendEvent("onStatus", ["status": status])
    }
}
