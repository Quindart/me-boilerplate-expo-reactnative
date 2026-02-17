
export const BEACON_COLOR_MAP: Record<string, string> = {
    "E0:58:96:93:E8:C3": "#FF0000", // Đỏ thuần
    "EC:38:96:74:6A:16": "#00FF00", // Xanh lá thuần
    "F3:B6:02:28:8C:6B": "#0000FF", // Xanh dương thuần
    "DD:13:1F:0C:B9:DE": "#FFFF00", // Vàng thuần
    "CB:1E:70:26:4E:D7": "#FF00FF", // Hồng/Magenta
  
    "DA:6D:DF:E9:C7:6D": "#00FFFF", // Cyan
    "CC:B7:A0:E2:46:10": "#FF6600", // Cam đậm
    "C5:C8:E9:F9:75:08": "#00FF99", // Xanh ngọc sáng
    "F1:6F:2D:54:9F:79": "#6600FF", // Tím đậm
    "C4:FE:22:65:85:2A": "#FF0099", // Hồng đậm
  
    "C8:C1:B9:07:57:E7": "#99FF00", // Vàng chanh
    "CD:5E:E4:69:48:72": "#0099FF", // Xanh biển
    "EC:93:01:98:E2:2C": "#FF3333", // Đỏ tươi
    "FD:11:15:6E:62:E8": "#33FF33", // Xanh lá neon
    "DA:EE:57:04:58:9C": "#3333FF", // Xanh dương sáng
  
    "E9:93:F9:BE:7A:D1": "#FFCC00", // Vàng cam
    "D2:3A:DD:8F:0D:51": "#c026d3", // Đỏ hồng
    "C7:A3:D6:ED:08:B6": "#00FFCC", // Xanh ngọc cyan
    "C9:72:07:82:9B:49": "#CC00FF", // Tím hồng
    "D0:71:63:60:EA:A4": "#F39F9F", // Xanh vàng
  
    "DB:D4:BE:84:F5:F0": "#0066FF", // Xanh royal
    "C4:1B:34:DE:EE:ED": "#fecdd3", // Cam sáng
    "C5:08:4F:61:69:42": "#00FF66", // Xanh mint
    "DF:18:03:45:18:F8": "#c4b5fd", // Tím neon
    "CD:03:E2:85:05:0C": "#FF0033", // Đỏ cherry
  
    "C4:A8:82:2E:63:55": "#B95E82", // Xanh lime
    "C2:1A:49:F8:CF:34": "#0033FF", // Xanh cobalt
    "C5:EA:8C:9E:17:26": "#FFAA00", // Vàng vàng
    "DF:9B:64:F6:89:A6": "#FF00AA", // Hồng magenta
    "CE:8C:35:37:9D:12": "#00FFAA", // Xanh aqua
  
    "F6:D4:A2:F4:8A:7E": "#AA00FF", // Tím đậm
    "FC:A6:F8:9F:D8:C2": "#FFECC0", // Vàng xanh
    "DB:7B:41:7D:77:68": "#00AAFF", // Xanh sky
    "CD:DC:DE:E1:5A:8C": "#FF6699", // Hồng pastel
  }
  
// Bộ màu tương phản cao (kết hợp Tableau 10 + D3 Category10 + bổ sung)
export const FALLBACK_COLORS = [
  "#ef4444", "#f97316", "#f59e0b", "#eab308", "#84cc16", "#22c55e",
  "#10b981", "#14b8a6", "#06b6d4", "#0ea5e9", "#3b82f6", "#6366f1",
  "#8b5cf6", "#a855f7", "#c026d3", "#d946ef", "#ec4899", "#f43f5e",
  "#fb7185", "#fda4af", "#fdba74", "#fcd34d", "#bef264", "#86efac",
  "#5eead4", "#67e8f9", "#7dd3fc", "#93c5fd", "#a5b4fc", "#c4b5fd",
  "#d8b4fe", "#f0abfc", "#f9a8d4", "#fecdd3",
]

function hashToIndex(str: string, modulo: number): number {
  let hash = 0
  for (let i = 0; i < str.length; i++) {
    hash = (hash << 5) - hash + str.charCodeAt(i)
    hash |= 0 // Convert to 32bit integer
  }
  return Math.abs(hash) % modulo
}

export function getBeaconColor(beaconId: string, _fallbackIndex: number = 0): string {
  if (BEACON_COLOR_MAP[beaconId]) {
    return BEACON_COLOR_MAP[beaconId]
  }
  const idx = hashToIndex(beaconId, FALLBACK_COLORS.length)
  return FALLBACK_COLORS[idx]
}

export function getAllDefinedBeaconIds(): string[] {
  return Object.keys(BEACON_COLOR_MAP)
}

export function hasDefinedColor(beaconId: string): boolean {
  return beaconId in BEACON_COLOR_MAP
}

