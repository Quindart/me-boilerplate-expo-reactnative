import { ApiResponse } from "apisauce"
import { IGetBeaconsParam } from "@/types/entities/beacon.type"
import { Api } from "./api"
import { GeneralApiProblem, getGeneralApiProblem } from "./apiProblem"

export class BeaconApi extends Api {
  constructor() {
    super()
    this.apisauce.setBaseURL(`${this.config.url}`)
  }

  async getBeacons(params: IGetBeaconsParam): Promise<
    | {
      kind: "ok"
      data: string[] | undefined
    }
    | GeneralApiProblem
  > {
    const response: ApiResponse<string[]> = await this.apisauce.get(`api/filter`, params)
    if (!response.ok) {
      const problem = getGeneralApiProblem(response)
      if (problem) return problem
    }

    try {
      const data = response.data
      return { kind: "ok", data }
    } catch (e) {
      if (__DEV__ && e instanceof Error) {
        console.error(`Bad data: ${e.message}\n${response.data}`, e.stack)
      }
      return { kind: "bad-data" }
    }
  }
}
