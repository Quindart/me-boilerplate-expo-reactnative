import Config from "@/config"
import { ApiConfig } from "@/types/api"
import { ApisauceInstance, create } from "apisauce"


export const DEFAULT_API_CONFIG: ApiConfig = {
  url: Config.API_URL,
  timeout: 15000,
}

export class Api {
  apisauce: ApisauceInstance
  config: ApiConfig
  constructor(config: ApiConfig = DEFAULT_API_CONFIG) {
    this.config = config
    this.apisauce = create({
      baseURL: this.config.url,
      timeout: this.config.timeout,
      headers: {
        Accept: "application/json",
      },
    })
  }
}
export const api = new Api()
