<script setup>
import { ref, computed, onMounted } from 'vue'
import { api } from '../api'

const courses = ref([])
const selectedCourse = ref('')
const keyword = ref('')
const lessons = ref([])
const selectedLessonId = ref(null)
const segments = ref([])
const overview = ref(null)
const diagnostics = ref(null)

const loadingOverview = ref(true)
const loadingLessons = ref(false)
const loadingDetail = ref(false)
const extractingId = ref(null)
const error = ref('')
const toast = ref('')
const toastError = ref(false)
let toastTimer = null

const errorStats = computed(() =>
  diagnostics.value ? Object.entries(diagnostics.value.errorTypeStats || {}) : [])

const errorTypeLabel = {
  TERM_MISS: '术语识别缺失',
  CONCEPT_CONFUSE: '概念混淆',
  CALC_ERROR: '推导计算偏差',
  NONE: '无明显错因'
}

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
  diagnostics.value = null
  await Promise.all([loadOverview(selectedCourse.value), loadLessons()])
}

async function selectLesson(id) {
  selectedLessonId.value = id
  loadingDetail.value = true
  error.value = ''
  try {
    const [seg, diag] = await Promise.all([api.segments(id), api.diagnostics(id)])
    segments.value = seg
    diagnostics.value = diag
  } catch (e) {
    fail(e)
  } finally {
    loadingDetail.value = false
  }
}

async function extract(segmentId) {
  extractingId.value = segmentId
  error.value = ''
  try {
    const result = await api.extract(segmentId)
    notify('归因完成，当前模式：' + (result.mode === 'rule' ? '规则解析' : '大模型解析'))
    diagnostics.value = await api.diagnostics(selectedLessonId.value)
  } catch (e) {
    fail(e)
  } finally {
    extractingId.value = null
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

onMounted(async () => {
  try {
    courses.value = await api.courses()
  } catch (e) {
    fail(e)
  }
  await Promise.all([loadOverview(''), loadLessons()])
})
</script>

<template>
  <div class="app">
    <header class="topbar">
      <div>
        <span class="brand">课堂听诊</span>
        <span class="brand-sub">课堂转写稿学情诊断与复习推荐工作台</span>
      </div>
      <div class="topbar-spacer"></div>
      <span class="mode-tag">解析模式：{{ overview?.parseMode === 'llm' ? '大模型解析' : '规则解析' }}</span>
    </header>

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
          <div v-else-if="segments.length === 0" class="empty">该课时暂无转写稿数据</div>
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
          </div>
        </div>
      </section>

      <section class="column">
        <div class="column-head">诊断与复习 <small>数据来自后端接口</small></div>
        <div class="column-body">
          <div v-if="diagnostics">
            <div class="stat-row"><span>识别质量</span><span>{{ diagnostics.quality }}</span></div>
            <div class="stat-row"><span>识别错误率</span><span>{{ (diagnostics.wer * 100).toFixed(2) }}%</span></div>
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

    <div v-if="toast" class="toast" :class="{ error: toastError }">{{ toast }}</div>
  </div>
</template>
