
export interface ValidationError {
    loc: (string | number)[]
    msg: string
    type: string
  }
  
  export interface HTTPValidationError {
    detail: ValidationError[]
  }
  
  export interface EpisodeItem {
    title: string
    pubDate: string
    link: string
    guid: string
    author: string
    thumbnail: string
    description: string
    content: string
    enclosure: {
      link: string
      type: string
      length: number
      duration: number
      rating: { scheme: string; value: string }
    }
    categories: string[]
  }
  
  export interface ApiFeedResponse {
    status: string
    feed: {
      url: string
      title: string
      link: string
      author: string
      description: string
      image: string
    }
    items: EpisodeItem[]
  }
  
  export interface ApiConfig {
    url: string
    timeout: number
  }
  