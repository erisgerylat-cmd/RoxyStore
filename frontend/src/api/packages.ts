import http from './http'

export interface PackageListItem {
  id: number
  name: string
  displayName: string
  description: string
  authorName: string
  totalDownloads: number
  favoriteCount: number
  ratingAvg: string
  ratingCount: number
  isOfficial: boolean
  keywords: string[]
  categories: string[]
  createdAt: string
  updatedAt: string
}

export interface UploadResponse {
  versionId: number
  status: string
  message: string
  packageName: string
  version: string
  riskLevel: string
  hasHooks: boolean
  hasWorkflows: boolean
  hasPrompts: boolean
  hasTools: boolean
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
}

/**
 * 查询角色包列表
 */
export const listPackages = (params: {
  q?: string
  page?: number
  size?: number
  sort?: string
}): Promise<PageResponse<PackageListItem>> => {
  return http.get('/packages', { params })
}

/**
 * 根据包名查询角色包详情
 */
export const getPackageByName = (name: string): Promise<any> => {
  return http.get(`/packages/${name}`)
}

/**
 * 上传角色包
 */
export const uploadPackage = (file: File): Promise<UploadResponse> => {
  const formData = new FormData()
  formData.append('file', file)

  return http.post('/packages/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}
