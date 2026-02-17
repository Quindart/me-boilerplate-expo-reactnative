import { PermissionsAndroid, Platform } from "react-native"
export const handleAndroidPermissions = async (): Promise<boolean> => {
  if (Platform.OS !== "android") return true

  try {
    if (Platform.Version >= 31) {
      const permissionsToCheck = [
        PermissionsAndroid.PERMISSIONS.BLUETOOTH_SCAN,
        PermissionsAndroid.PERMISSIONS.BLUETOOTH_CONNECT,
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
      ]
      const results = await Promise.all(
        permissionsToCheck.map((permission) => PermissionsAndroid.check(permission)),
      )

      const permissionsToRequest = permissionsToCheck.filter((_, index) => !results[index])

      if (permissionsToRequest.length > 0) {
        const requestResults = await PermissionsAndroid.requestMultiple(permissionsToRequest)
        const granted = Object.values(requestResults).every(
          (r) => r === PermissionsAndroid.RESULTS.GRANTED,
        )
        console.debug("[handleAndroidPermissions] Kết quả cấp quyền:", requestResults)
        return granted
      }
      console.debug("[handleAndroidPermissions] Tất cả quyền đã được cấp.")
      return true
    } else if (Platform.Version >= 23) {
      const hasFineLocation = await PermissionsAndroid.check(
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
      )

      if (!hasFineLocation) {
        const locationResult = await PermissionsAndroid.request(
          PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
        )
        console.debug("[handleAndroidPermissions] Quyền LOCATION:", locationResult)
        return locationResult === PermissionsAndroid.RESULTS.GRANTED
      } else {
        console.debug("[handleAndroidPermissions] Quyền LOCATION đã được cấp.")
        return true
      }
    }
    return true
  } catch (error) {
    console.error("[handleAndroidPermissions] Lỗi khi yêu cầu quyền:", error)
    return false
  }
}
