<script setup>
import { ref, computed, onMounted } from 'vue'
import { api } from '../api'

const courses = ref([])
const knowledgePoints = ref([])
const selectedCourse = ref('')
const keyword = ref('')
const lessons = ref([])
const selectedLessonId = ref(null)
const segments = ref([])
const attributions = ref([])
const overview = ref(null)
const diagnostics = ref(null)

const loadingOverview = ref(true)
const loadingLessons = ref(false)
const loadingDetail = ref(false)
const extractingId = ref(null)
const extractingLesson = ref(false)
const submitting = ref(false)
const error = ref('')
const toast = ref('')
const toastError = ref(false)
let toastTimer = null

const modal = ref('')
const formError = ref('')
const createForm = ref({ courseId: '', title: '', lessonDate: '', wer: '' })
const importForm = ref({ text: '', mode: 'append' })
const reviewForm = ref({ id: null, pointId: '', errorType: '', pointName: '' })

const errorTypeLabel = {
  TERM_MISS: '术语识别缺失',
  CONCEPT_CONFUSE: '概念混淆',
  CALC_ERROR: '推导计算偏差',
  NONE: '无明显错因'
}
const errorTypes = Object.keys(errorTypeLabel)

const errorStats = computed(() =>
  diagnostics.value ? Object.entries(diagnostics.value.errorTypeStats || {}) : [])
const attributionMap = computed(() => {
  const map = new Map()
  for (const a of attributions.value) {
    if (!map.has(a.segmentId)) map.set(a.segmentId, [])
    map.get(a.segmentId).push(a)
  }
  return map
})
const importLines = computed(() =>
  importForm.value.text.split('\n').map(s => s.trim()).filter(Boolean))
const selectedLessonTitle = computed(() =>
  lessons.value.find(l => l.id === selectedLessonId.value)?.title || '')

function notify(message, isError = false) {
  toast.value = message
  toastError.value = isError
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.value = '' }, 3200)
}

function fail(e) {
  error.value = e.message || '请求失败'
  notify(e.message || '请求失败', true)
}

function openModal(name) {
  formError.value = ''
  modal.value = name
}

function closeModal() {
  if (submitting.value) return
  modal.value = ''
}

async function loadOverview(courseId) {
  loadingOverview.value = true
  try {
    overview.value = await api.overview(courseId)
  } catch (e) {
    fail(e)
  } finally {
    loadingOverview.value = false
  }
}

async function loadLessons() {
  loadingLessons.value = true
  try {
    lessons.value = await api.lessons(selectedCourse.value, keyword.value.trim())
  } catch (e) {
    fail(e)
  } finally {
    loadingLessons.value = false
  }
}

async function onCourseChange() {
  selectedLessonId.value = null
  segments.value = []
  attributions.value = []
  diagnostics.value = null
  await Promise.all([loadOverview(selectedCourse.value), loadLessons()])
}

async function selectLesson(id) {
  selectedLessonId.value = id
  loadingDetail.value = true
  error.value = ''
  try {
    const [seg, diag, attr] = await Promise.all([
      api.segments(id), api.diagnostics(id), api.attributions(id)
    ])
    segments.value = seg
    diagnostics.value = diag
    attributions.value = attr
  } catch (e) {
    fail(e)
  } finally {
    loadingDetail.value = false
  }
}

async function refreshDetail() {
  if (!selectedLessonId.value) return
  const [seg, diag, attr] = await Promise.all([
    api.segments(selectedLessonId.value),
    api.diagnostics(selectedLessonId.value),
    api.attributions(selectedLessonId.value)
  ])
  segments.value = seg
  diagnostics.value = diag
  attributions.value = attr
}

async function extract(segmentId) {
  extractingId.value = segmentId
  error.value = ''
  try {
    const result = await api.extract(segmentId)
    notify('归因完成，当前模式：' + (result.mode === 'rule' ? '规则解析' : '大模型解析'))
    await refreshDetail()
  } catch (e) {
    fail(e)
  } finally {
    extractingId.value = null
  }
}

async function extractLesson() {
  if (!selectedLessonId.value) return
  extractingLesson.value = true
  error.value = ''
  try {
    const result = await api.extractLesson(selectedLessonId.value)
    notify(`已解析 ${result.segmentCount} 段，生成 ${result.attributionCount} 条归因`)
    await refreshDetail()
  } catch (e) {
    fail(e)
  } finally {
    extractingLesson.value = false
  }
}

async function finishTask(taskId) {
  error.value = ''
  try {
    await api.updateTask(taskId, 'DONE')
    notify('复习任务已标记完成')
    await loadOverview(selectedCourse.value)
  } catch (e) {
    fail(e)
  }
}

function openCreate() {
  createForm.value = {
    courseId: selectedCourse.value || '', title: '', lessonDate: '', wer: ''
  }
  openModal('create')
}

async function submitCreate() {
  formError.value = ''
  if (!createForm.value.courseId) return (formError.value = '请选择课程')
  if (!createForm.value.title.trim()) return (formError.value = '请填写课时标题')
  submitting.value = true
  try {
    const payload = {
      courseId: Number(createForm.value.courseId),
      title: createForm.value.title.trim(),
      lessonDate: createForm.value.lessonDate || undefined
    }
    if (createForm.value.wer !== '') payload.wer = Number(createForm.value.wer)
    const lesson = await api.createLesson(payload)
    modal.value = ''
    notify(`课时「${lesson.title}」已创建`)
    await Promise.all([loadLessons(), loadOverview(selectedCourse.value)])
  } catch (e) {
    formError.value = e.message || '创建失败'
  } finally {
    submitting.value = false
  }
}

function openImport() {
  importForm.value = { text: '', mode: 'append' }
  openModal('import')
}

async function submitImport() {
  formError.value = ''
  const lines = importLines.value
  if (lines.length === 0) return (formError.value = '请粘贴至少一行转写稿内容')
  if (lines.length > 200) return (formError.value = '单次最多导入 200 段')
  if (lines.some(s => s.length > 1000)) return (formError.value = '单行内容不能超过 1000 字')
  submitting.value = true
  try {
    const result = await api.importSegments(selectedLessonId.value, {
      mode: importForm.value.mode,
      items: lines.map(content => ({ content }))
    })
    modal.value = ''
    notify(`已导入 ${result.imported} 段，当前共 ${result.segmentCount} 段`)
    await Promise.all([refreshDetail(), loadLessons(), loadOverview(selectedCourse.value)])
  } catch (e) {
    formError.value = e.message || '导入失败'
  } finally {
    submitting.value = false
  }
}

function openReview(attr) {
  reviewForm.value = {
    id: attr.id,
    pointId: String(attr.pointId),
    errorType: attr.errorType,
    pointName: attr.pointName
  }
  openModal('review')
}

async function submitReview() {
  formError.value = ''
  if (!reviewForm.value.pointId) return (formError.value = '请选择知识点')
  submitting.value = true
  try {
    await api.review(reviewForm.value.id, {
      pointId: Number(reviewForm.value.pointId),
      errorType: reviewForm.value.errorType
    })
    modal.value = ''
    notify('复核结果已保存，掌握度可据此重算')
    await refreshDetail()
  } catch (e) {
    formError.value = e.message || '保存失败'
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    const [c, p] = await Promise.all([api.courses(), api.knowledgePoints()])
    courses.value = c
    knowledgePoints.value = p
  } catch (e) {
    fail(e)
  }
  await Promise.all([loadOverview(''), loadLessons()])
})
</script>

<template>
  <div class="page">
    <section class="metrics">
      <div class="metric">
        <div class="metric-label">转写稿分段</div>
        <div class="metric-value">{{ overview?.segmentTotal ?? '—' }}</div>
        <div class="metric-hint">来自 transcript_segment 表</div>
      </div>
      <div class="metric">
        <div class="metric-label">知识点</div>
        <div class="metric-value">{{ overview?.pointTotal ?? '—' }}</div>
        <div class="metric-hint">来自 knowledge_point 表</div>
      </div>
      <div class="metric">
        <div class="metric-label">掌握度低于 60 的知识点</div>
        <div class="metric-value">{{ overview?.weakCount ?? '—' }}</div>
        <div class="metric-hint">聚合 mastery_record 计算</div>
      </div>
      <div class="metric">
        <div class="metric-label">平均识别错误率</div>
        <div class="metric-value">{{ overview?.avgWer != null ? (overview.avgWer * 100).toFixed(2) + '%' : '—' }}</div>
        <div class="metric-hint">按当前筛选课时计算</div>
      </div>
    </section>

    <div v-if="error" class="error-box">{{ error }}</div>

    <div class="filters">
      <label for="course">课程</label>
      <select id="course" v-model="selectedCourse" @change="onCourseChange">
        <option value="">全部课程</option>
        <option v-for="c in courses" :key="c.id" :value="c.id">{{ c.name }} · {{ c.term }}</option>
      </select>
      <label for="kw">课时关键词</label>
      <input id="kw" type="text" v-model="keyword" placeholder="输入标题关键字" @keyup.enter="loadLessons" />
      <button class="btn" @click="loadLessons" :disabled="loadingLessons">
        {{ loadingLessons ? '查询中' : '查询' }}
      </button>
      <span style="font-size:12px;color:var(--muted)">共 {{ lessons.length }} 个课时</span>
    </div>

    <div class="toolbar">
      <button class="btn" @click="openCreate">新增课时</button>
      <button class="btn" :disabled="!selectedLessonId" @click="openImport">批量导入转写稿</button>
      <button class="btn primary" :disabled="!selectedLessonId || extractingLesson" @click="extractLesson">
        {{ extractingLesson ? '解析中…' : '解析本课时归因' }}
      </button>
      <span class="spacer"></span>
      <span class="hint">
        解析模式：{{ overview?.parseMode === 'llm' ? '大模型解析' : '规则解析' }}
        <template v-if="selectedLessonTitle"> · 当前课时：{{ selectedLessonTitle }}</template>
      </span>
    </div>

    <main class="layout">
      <section class="column">
        <div class="column-head">课时列表 <small>点击查看详情</small></div>
        <div class="column-body">
          <div v-if="loadingLessons" class="loading">正在加载课时…</div>
          <div v-else-if="lessons.length === 0" class="empty">没有符合条件的课时，换个关键词试试</div>
          <div v-for="l in lessons" :key="l.id" class="list-item"
               :class="{ active: l.id === selectedLessonId }" @click="selectLesson(l.id)">
            <div class="item-title">{{ l.title }}</div>
            <div class="item-meta">{{ l.courseName }} · {{ l.lessonDate }} · {{ l.segmentCount }} 段</div>
            <div class="item-meta">识别错误率 {{ (l.wer * 100).toFixed(2) }}%</div>
          </div>
        </div>
      </section>

      <section class="column">
        <div class="column-head">
          转写稿与知识点归因
          <small v-if="diagnostics">归因 {{ diagnostics.attributionTotal }} 条 · 已复核 {{ diagnostics.reviewedCount }} 条</small>
        </div>
        <div class="column-body">
          <div v-if="loadingDetail" class="loading">正在加载转写稿…</div>
          <div v-else-if="!selectedLessonId" class="empty">从左侧选择一个课时，查看转写稿分段与归因结果</div>
          <div v-else-if="segments.length === 0" class="empty">该课时暂无转写稿，可用上方「批量导入转写稿」添加</div>
          <div v-for="s in segments" :key="s.id" class="segment">
            <div class="segment-head">
              <span>第 {{ s.seq }} 段</span>
              <span>{{ s.speaker }}</span>
              <span>{{ (s.startMs / 1000).toFixed(0) }} 秒</span>
              <span style="flex:1"></span>
              <button class="btn small" :disabled="extractingId === s.id" @click="extract(s.id)">
                {{ extractingId === s.id ? '解析中' : '解析归因' }}
              </button>
            </div>
            <div class="segment-content">{{ s.content }}</div>
            <div class="seg-tags">
              <template v-if="(attributionMap.get(s.id) || []).length">
                <button v-for="a in attributionMap.get(s.id)" :key="a.id"
                        class="tag-btn" :class="{ warn: a.errorType !== 'NONE', neutral: a.errorType === 'NONE' }"
                        :title="'置信度 ' + a.confidence" @click="openReview(a)">
                  {{ a.pointName }} · {{ errorTypeLabel[a.errorType] || a.errorType }}
                </button>
                <span v-if="attributionMap.get(s.id).some(a => a.reviewed === 1)" class="reviewed-mark">含已复核</span>
              </template>
              <span v-else class="item-meta">暂无归因，点击「解析归因」生成</span>
            </div>
          </div>
        </div>
      </section>

      <section class="column">
        <div class="column-head">诊断与复习 <small>数据来自后端接口</small></div>
        <div class="column-body">
          <div v-if="diagnostics">
            <div class="stat-row"><span>识别质量</span><span>{{ diagnostics.quality }}</span></div>
            <div class="stat-row"><span>识别错误率</span><span>{{ (diagnostics.wer * 100).toFixed(2) }}%</span></div>
            <div class="stat-row"><span>术语识别率</span><span>{{ (diagnostics.termRecognitionRate * 100).toFixed(1) }}%</span></div>
            <div class="stat-row"><span>归因复核率</span><span>{{ (diagnostics.reviewRate * 100).toFixed(1) }}%</span></div>
            <div class="stat-row" v-for="([k, v]) in errorStats" :key="k">
              <span>{{ errorTypeLabel[k] || k }}</span><span>{{ v }} 条</span>
            </div>
          </div>
          <div v-else class="empty">选择课时后显示识别质量诊断</div>

          <h3 style="font-size:13px;margin:20px 0 10px;font-weight:600">知识点掌握度</h3>
          <div v-if="overview?.mastery?.length">
            <div class="bar-row" v-for="m in overview.mastery" :key="m.id">
              <div class="bar-label"><span>{{ m.pointName }}</span><span>{{ m.score.toFixed(1) }}</span></div>
              <div class="bar-track">
                <div class="bar-fill" :class="{ low: m.score < 60 }" :style="{ width: m.score + '%' }"></div>
              </div>
            </div>
          </div>
          <div v-else class="empty">选择具体课程后显示掌握度</div>

          <h3 style="font-size:13px;margin:20px 0 10px;font-weight:600">待复习任务</h3>
          <div v-if="overview?.tasks?.length">
            <div class="task" v-for="t in overview.tasks" :key="t.id">
              <div class="task-reason">{{ t.reason }}</div>
              <div class="task-foot">
                <span class="priority">优先级 {{ t.priority }}</span>
                <button class="btn small" @click="finishTask(t.id)">标记完成</button>
              </div>
            </div>
          </div>
          <div v-else class="empty">当前没有待复习任务</div>
        </div>
      </section>
    </main>

    <!-- 新增课时 -->
    <div v-if="modal === 'create'" class="modal-mask" @click.self="closeModal">
      <div class="modal">
        <div class="modal-head">新增课时 <button class="close" @click="closeModal">×</button></div>
        <div class="modal-body">
          <div class="field">
            <label>所属课程</label>
            <select v-model="createForm.courseId">
              <option value="">请选择</option>
              <option v-for="c in courses" :key="c.id" :value="c.id">{{ c.name }} · {{ c.term }}</option>
            </select>
          </div>
          <div class="field">
            <label>课时标题</label>
            <input type="text" v-model="createForm.title" placeholder="例如：Spring Boot 分层" />
          </div>
          <div class="field">
            <label>上课日期</label>
            <input type="date" v-model="createForm.lessonDate" />
            <div class="form-hint">留空则使用当天日期</div>
          </div>
          <div class="field">
            <label>识别错误率（可选，0–1 之间的小数）</label>
            <input type="number" step="0.0001" min="0" max="1" v-model="createForm.wer" placeholder="例如 0.05" />
          </div>
          <div v-if="formError" class="form-error">{{ formError }}</div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="closeModal">取消</button>
          <button class="btn primary" :disabled="submitting" @click="submitCreate">
            {{ submitting ? '提交中' : '创建课时' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 批量导入 -->
    <div v-if="modal === 'import'" class="modal-mask" @click.self="closeModal">
      <div class="modal">
        <div class="modal-head">批量导入转写稿 <button class="close" @click="closeModal">×</button></div>
        <div class="modal-body">
          <div class="field">
            <label>导入方式</label>
            <select v-model="importForm.mode">
              <option value="append">追加到现有分段之后</option>
              <option value="replace">覆盖本课时原有分段（会同时清除已有归因）</option>
            </select>
          </div>
          <div class="field">
            <label>转写稿内容（每行一段）</label>
            <textarea v-model="importForm.text" placeholder="这节课讲的是…，先看它的定义和适用条件"></textarea>
            <div class="form-hint">已识别 {{ importLines.length }} 段，单次最多 200 段，单段不超过 1000 字</div>
          </div>
          <div v-if="formError" class="form-error">{{ formError }}</div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="closeModal">取消</button>
          <button class="btn primary" :disabled="submitting" @click="submitImport">
            {{ submitting ? '导入中' : '确认导入' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 人工复核 -->
    <div v-if="modal === 'review'" class="modal-mask" @click.self="closeModal">
      <div class="modal">
        <div class="modal-head">人工复核归因 <button class="close" @click="closeModal">×</button></div>
        <div class="modal-body">
          <div class="result-line">原归因：{{ reviewForm.pointName }} · {{ errorTypeLabel[reviewForm.errorType] || reviewForm.errorType }}</div>
          <div class="field">
            <label>修正为知识点</label>
            <select v-model="reviewForm.pointId">
              <option value="">请选择</option>
              <option v-for="p in knowledgePoints" :key="p.id" :value="String(p.id)">{{ p.name }}（{{ p.category }}）</option>
            </select>
          </div>
          <div class="field">
            <label>错因类型</label>
            <select v-model="reviewForm.errorType">
              <option v-for="t in errorTypes" :key="t" :value="t">{{ errorTypeLabel[t] }}</option>
            </select>
          </div>
          <div class="form-hint">保存后该条归因标记为已复核，可在「诊断与复习」页重算掌握度。</div>
          <div v-if="formError" class="form-error">{{ formError }}</div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="closeModal">取消</button>
          <button class="btn primary" :disabled="submitting" @click="submitReview">
            {{ submitting ? '保存中' : '保存复核结果' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="toast" class="toast" :class="{ error: toastError }">{{ toast }}</div>
  </div>
</template>
