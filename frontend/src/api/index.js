const BASE = '/api'

async function request(path, options = {}) {
  const response = await fetch(BASE + path, {
    headers: { 'Content-Type': 'application/json' },
    ...options
  })
  const body = await response.json()
  if (body.code !== 200) {
    throw new Error(body.message || '请求失败')
  }
  return body.data
}

export const api = {
  courses: () => request('/courses'),
  overview: (courseId) => request('/workbench/overview' + (courseId ? `?courseId=${courseId}` : '')),
  lessons: (courseId, kw) => {
    const params = new URLSearchParams()
    if (courseId) params.append('courseId', courseId)
    if (kw) params.append('kw', kw)
    const query = params.toString()
    return request('/lessons' + (query ? '?' + query : ''))
  },
  segments: (lessonId) => request(`/lessons/${lessonId}/segments`),
  diagnostics: (lessonId) => request(`/workbench/diagnostics?lessonId=${lessonId}`),
  extract: (segmentId) => request(`/analysis/segments/${segmentId}/extract`, { method: 'POST' }),
  updateTask: (taskId, status) => request(`/review-tasks/${taskId}`, {
    method: 'PATCH',
    body: JSON.stringify({ status })
  })
}
