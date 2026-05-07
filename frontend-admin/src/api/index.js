import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000
})

// 请求拦截器 - 添加token
api.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器 - 处理401
api.interceptors.response.use(
  response => response,
  error => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export const authApi = {
  login: (username, password) => api.post('/auth/login', { username, password }),
  register: (username, password, nickname) => api.post('/auth/register', { username, password, nickname }),
  getCurrentUser: () => api.get('/auth/me')
}

export const contentApi = {
  list: () => api.get('/content/list'),
  save: (data) => api.post('/content/save', data),
  get: (movieId) => api.get(`/content/${movieId}`),
  delete: (movieId) => api.delete(`/content/${movieId}`),
  getHistory: (movieId) => api.get(`/content/history/${movieId}`),
  getVersion: (movieId, version) => api.get(`/content/version/${movieId}/${version}`),
  submitReview: (movieId) => api.post('/content/review', { movieId }),
  review: (movieId, approved) => api.post('/content/review/approve', { movieId, approved }),
  saveDraft: (movieId, content) => api.post('/content/draft', { movieId, content }),
  getDraft: (movieId) => api.get(`/content/draft/${movieId}`),
  diff: (movieId, fromVersion, toVersion) => 
    api.get(`/content/diff/${movieId}`, { params: { fromVersion, toVersion } }),
  renderMarkdown: (markdown) => api.post('/content/markdown/render', { markdown })
}

export const uploadApi = {
  image: (file, movieId, mediaType) => {
    const formData = new FormData()
    formData.append('file', file)
    if (movieId) formData.append('movieId', movieId)
    formData.append('mediaType', mediaType || 'STILL')
    return api.post('/upload/image', formData)
  },
  thumbnail: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return api.post('/upload/thumbnail', formData)
  },
  video: (file, movieId) => {
    const formData = new FormData()
    formData.append('file', file)
    if (movieId) formData.append('movieId', movieId)
    return api.post('/upload/video', formData)
  },
  batch: (files, movieId, mediaType) => {
    const formData = new FormData()
    files.forEach(f => formData.append('files', f))
    if (movieId) formData.append('movieId', movieId)
    formData.append('mediaType', mediaType || 'STILL')
    return api.post('/upload/batch', formData)
  },
  initChunk: (data) => api.post('/upload/chunk/init', data),
  uploadChunk: (formData) => api.post('/upload/chunk', formData),
  mergeChunks: (data) => api.post('/upload/chunk/merge', data)
}

export const mediaApi = {
  getPosters: (movieId) => api.get(`/media/${movieId}/posters`),
  getStills: (movieId) => api.get(`/media/${movieId}/stills`),
  getTrailers: (movieId) => api.get(`/media/${movieId}/trailers`),
  getAll: (movieId) => api.get(`/media/${movieId}/all`),
  delete: (id) => api.delete(`/media/${id}`),
  updateSort: (ids) => api.put('/media/sort', { ids }),
  updateGroup: (id, groupName) => api.put(`/media/${id}/group`, { groupName })
}

export const storageApi = {
  getStats: () => api.get('/storage/stats'),
  getMyQuota: () => api.get('/storage/quota'),
  getUserQuota: (userId) => api.get(`/storage/quota/${userId}`),
  updateUserQuota: (userId, totalQuota) => api.put(`/storage/quota/${userId}`, { totalQuota }),
  getMyFileStats: () => api.get('/storage/files/stats'),
  cleanupChunks: () => api.post('/storage/cleanup/chunks')
}

export default api
