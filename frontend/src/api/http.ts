import axios from 'axios'

const http = axios.create({
  baseURL: '/api',
  timeout: 45000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('zhilan_token')
  if (token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && typeof body.code === 'number') {
      if (body.code === 0) return body.data
      const err: any = new Error(body.message || '请求失败')
      err.code = body.code
      return Promise.reject(err)
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || (error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络连接失败，请确认后端服务已启动')
    if (status === 401 && !location.pathname.startsWith('/login') && !location.pathname.startsWith('/register')) {
      localStorage.removeItem('zhilan_token')
      localStorage.removeItem('zhilan_user')
      const redirect = encodeURIComponent(location.pathname + location.search)
      location.href = `/login?redirect=${redirect}`
    }
    const err: any = new Error(message)
    err.status = status
    return Promise.reject(err)
  }
)

export default http