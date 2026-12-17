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

function query(params) {
  const search = new URLSearchParams()
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value !== '' && value !== null && value !== undefined) search.append(key, value)
  })
  const text = search.toString()
  return text ? '?' + text : ''
}

function json(method, payload) {
  return { method, body: JSON.stringify(payload) }
}

export const api = {
  courses: () => request('/courses'),
  knowledgePoints: () => request('/knowledge-points'),
  overview: (courseId) => request('/workbench/overview' + query({ courseId })),
  lessons: (courseId, kw) => request('/lessons' + query({ courseId, kw })),
  createLesson: (payload) => request('/lessons', json('POST', payload)),
  segments: (lessonId) => request(`/lessons/${lessonId}/segments`),
  importSegments: (lessonId, payload) =>
    request(`/lessons/${lessonId}/segments/batch`, json('POST', payload)),
  diagnostics: (lessonId) => request('/workbench/diagnostics' + query({ lessonId })),
  extract: (segmentId) => request(`/analysis/segments/${segmentId}/extract`, { method: 'POST' }),
  extractLesson: (lessonId) => request(`/analysis/lessons/${lessonId}/extract`, { method: 'POST' }),
  attributions: (lessonId) => request('/attributions' + query({ lessonId })),
  review: (id, payload) => request(`/attributions/${id}/review`, json('PUT', payload)),
  recompute: (courseId) => request('/mastery/recompute' + query({ courseId }), { method: 'POST' }),
  generateTasks: (courseId, threshold) =>
    request('/review-tasks/generate' + query({ courseId, threshold }), { method: 'POST' }),
  tasks: (status) => request('/review-tasks' + query({ status })),
  updateTask: (taskId, status) => request(`/review-tasks/${taskId}`, json('PATCH', { status })),
  trend: (courseId) => request('/workbench/trend' + query({ courseId })),
  highFrequencyErrors: (courseId, lessonId) =>
    request('/workbench/high-frequency-errors' + query({ courseId, lessonId })),
  search: (kw, limit) => request('/workbench/search' + query({ kw, limit }))
}
