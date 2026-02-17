import { useQuery } from "@tanstack/react-query"
import { BeaconApi } from "@/services/api/beacon.api"
import { IGetBeaconsParam } from "@/types/entities/beacon.type"

const api = new BeaconApi()

export const useBeacons = (params: IGetBeaconsParam) => {
  return useQuery<Set<string>>({
    queryKey: ["beacons"],
    queryFn: async () => {
      const response = await api.getBeacons(params)
      if (response.kind === "ok" && response.data) {
        return new Set(response.data)
      }
      throw new Error("Failed to fetch beacons")
    },
  })
}
