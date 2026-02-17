export interface IExampleResponse {
    macAddress: string
    name: string
    rssiThreshold: number
    x: number
    y: number
    position: string
    thumbnailSrc: string
    imgSrcList: string
  }
  
  export interface IGetBeaconsParam {
    device: string
  }
  
  export interface IBeacon {
    beacon_name: string
    x: number
    y: number
    floor: number
    name: string
    text: string
    audio: string
  }
  