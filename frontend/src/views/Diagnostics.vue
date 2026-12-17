<script setup>
import { ref, computed, onMounted } from 'vue'
import { api } from '../api'

const courses = ref([])
const courseId = ref('')
const threshold = ref('75')
const overview = ref(null)
const trend = ref(null)
const errors = ref([])
const tasks = ref([])
const taskStatus = ref('TODO')
const searchKw = ref('')
const searchResult = ref(null)

const loadingTasks = ref(false)
const loadingTrend = ref(false)
const loadingErrors = ref(false)
const recomputing = ref(false)
const generating = ref(false)
const searching = ref(false)
const error = ref('')
const toast = ref('')
const toastError = ref(false)
const actionResult = ref('')
let toastTimer = null

const errorTypeLabel = {
  TERM_MISS: '术语识别缺失',
  CONCEPT_CONFUSE: '概念混淆',
  CALC_ERROR: '推导计算偏差',
  NONE: '无明显错因'
}

const chart = computed(() => {
  const points = trend.value?.points || []
  if (points.length < 2) return null
  const values = points.map(p => Number(p.wer || 0))
  const forecast = trend.value.forecast != null ? Number(trend.value.forecast) : null
  const all = forecast != null ? [...values, forecast] : values
  const maxV = Math.max(...all, 0.01) * 1.15
  const x = i => 30 + (560 * i) / Math.max(all.length - 1, 1)
  const y = v => 130 - (105 * v) / maxV
  const line = values.map((v, i) => `${i === 0 ? 'M' : 'L'}${x(i).toFixed(1)},${y(v).toFixed(1)}`).join(' ')
  const last = values.length - 1
  const forecastLine = forecast != null
    ? `M${x(last).toFixed(1)},${y(values[last]).toFixed(1)} L${x(last + 1).toFixed(1)},${y(forecast).toFixed(1)}`
    : ''
  return {
    line,
    forecastLine,
    dots: values.map((v, i) => ({ x: x(i), y: y(v), title: points[i].title })),
    forecastDot: forecast != null ? { x: x(last + 1), y: y(forecast) } : null,
    topLabel: (maxV * 100).toFixed(1) + '%'
  }
})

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

async function loadOverview() {
  try {
    overview.value = await api.overview(courseId.value)
  } catch (e) {
    fail(e)
  }
}

async function loadTasks() {
  loadingTasks.value = true
  try {
    tasks.value = await api.tasks(taskStatus.value)
  } catch (e) {
    fail(e)
  } finally {
    loadingTasks.value = false
  }
}

async function loadTrend() {
  loadingTrend.value = true
  try {
    trend.value = await api.trend(courseId.value)
  } catch (e) {
    fail(e)
  } finally {
    loadingTrend.value = false
  }
}

async function loadErrors() {
  loadingErrors.value = true
  try {
    const data = await api.highFrequencyErrors(courseId.value, null)
    errors.value = data.items
  } catch (e) {
    fail(e)
  } finally {
    loadingErrors.value = false
  }
}

async function loadAll() {
  await Promise.all([loadOverview(), loadTasks(), loadTrend(), loadErrors()])
}

async function onCourseChange() {
  actionResult.value = ''
  await loadAll()
}

async function recompute() {
  actionResult.value = ''
  recomputing.value = true
  error.value = ''
  try {
    const result = await api.recompute(courseId.value || undefined)
    actionResult.value = `掌握度重算完成，更新 ${result.updated} 条记录`
    notify(actionResult.value)
    await Promise.all([loadOverview(), loadTrend()])
  } catch (e) {
    fail(e)
  } finally {
    recomputing.value = false
  }
}

async function generate() {
  actionResult.value = ''
  const value = Number(threshold.value)
  if (!Number.isFinite(value) || value < 0 || value > 100) {
    error.value = '阈值需在 0–100 之间'
    return
  }
  if (!courseId.value) {
    error.value = '请先选择课程再生成复习任务'
    return
  }
  generating.value = true
  error.value = ''
  try {
    const result = await api.generateTasks(courseId.value, value)
    actionResult.value = `薄弱知识点 ${result.weakCount} 个，新建任务 ${result.created} 条，已有未完成任务跳过 ${result.skipped} 条`
    notify(actionResult.value)
    await Promise.all([loadTasks(), loadOverview()])
  } catch (e) {
    fail(e)
  } finally {
    generating.value = false
  }
}

async function changeTask(id, status) {
  error.value = ''
  try {
    await api.updateTask(id, status)
    notify(status === 'DONE' ? '已标记完成' : '已跳过该任务')
    await Promise.all([loadTasks(), loadOverview()])
  } catch (e) {
    fail(e)
  }
}

async function switchStatus(status) {
  taskStatus.value = status
  await loadTasks()
}

async function doSearch() {
  if (!searchKw.value.trim()) {
    error.value = '请输入检索关键词'
    searchResult.value = null
    return
  }
  searching.value = true
  error.value = ''
  try {
    searchResult.value = await api.search(searchKw.value.trim(), 3)
  } catch (e) {
    fail(e)
  } finally {
    searching.value = false
  }
}

onMounted(async () => {
  try {
    courses.value = await api.courses()
  } catch (e) {
    fail(e)
  }
  await loadAll()
})
</script>

<template>
  <div class="page">
    <div v-if="error" class="error-box">{{ error }}</div>

    <div class="toolbar">
      <label for="diag-course" class="hint">课程</label>
      <select id="diag-course" v-model="courseId" @change="onCourseChange">
        <option value="">全部课程</option>
        <option v-for="c in courses" :key="c.id" :value="c.id">{{ c.name }} · {{ c.term }}</option>
      </select>
      <label for="diag-threshold" class="hint">薄弱阈值</label>
      <input id="diag-threshold" type="number" min="0" max="100" v-model="threshold" style="width:90px" />
      <button class="btn" :disabled="recomputing" @click="recompute">
        {{ recomputing ? '重算中…' : '重算掌握度' }}
      </button>
      <button class="btn primary" :disabled="generating" @click="generate">
        {{ generating ? '生成中…' : '生成复习任务' }}
      </button>
      <span class="spacer"></span>
      <span class="hint">依据已落库的归因（含人工复核）计算</span>
    </div>

    <div v-if="actionResult" class="result-line" style="margin:12px 24px 0">{{ actionResult }}</div>

    <div class="diag-grid">
      <div>
        <section class="panel">
          <div class="panel-head">知识点掌握度 <small>来自 mastery_record，按分数升序</small></div>
          <div class="panel-body">
            <div v-if="overview?.mastery?.length">
              <div class="bar-row" v-for="m in overview.mastery" :key="m.id">
                <div class="bar-label">
                  <span>{{ m.pointName }}</span>
                  <span>{{ m.score.toFixed(1) }}（对 {{ m.correctCnt }} / 错 {{ m.errorCnt }}）</span>
                </div>
                <div class="bar-track">
                  <div class="bar-fill" :class="{ low: m.score < 60 }" :style="{ width: m.score + '%' }"></div>
                </div>
              </div>
            </div>
            <div v-else class="empty">选择具体课程后显示掌握度明细</div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">复习任务 <small>按优先级排序</small></div>
          <div class="panel-body">
            <div class="tabs">
              <button v-for="s in ['TODO', 'DONE', 'SKIPPED']" :key="s"
                      :class="{ active: taskStatus === s }" @click="switchStatus(s)">
                {{ s === 'TODO' ? '待办' : s === 'DONE' ? '已完成' : '已跳过' }}
              </button>
            </div>
            <div v-if="loadingTasks" class="loading">正在加载任务…</div>
            <div v-else-if="tasks.length === 0" class="empty">当前分类下没有任务</div>
            <div v-else>
              <div class="task" v-for="t in tasks" :key="t.id">
                <div class="task-reason">{{ t.reason }}</div>
                <div class="task-foot">
                  <span class="priority">优先级 {{ t.priority }} · {{ t.status }}</span>
                  <span v-if="t.status === 'TODO'">
                    <button class="btn small" @click="changeTask(t.id, 'SKIPPED')">跳过</button>
                    <button class="btn small" style="margin-left:6px" @click="changeTask(t.id, 'DONE')">完成</button>
                  </span>
                </div>
              </div>
            </div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">知识点检索 <small>按知识点展开真实转写稿片段</small></div>
          <div class="panel-body">
            <div style="display:flex;gap:8px">
              <input type="text" v-model="searchKw" placeholder="输入知识点名称或类别"
                     style="flex:1;border:1px solid var(--line);border-radius:var(--radius);padding:6px 10px;outline:none"
                     @keyup.enter="doSearch" />
              <button class="btn" :disabled="searching" @click="doSearch">
                {{ searching ? '检索中' : '检索' }}
              </button>
            </div>
            <div v-if="searchResult" style="margin-top:12px">
              <div class="form-hint">「{{ searchResult.keyword }}」匹配 {{ searchResult.pointCount }} 个知识点</div>
              <div v-if="searchResult.results.length === 0" class="empty">没有匹配的知识点</div>
              <div v-for="r in searchResult.results" :key="r.point.id" class="search-item">
                <div style="font-weight:500;font-size:13px">
                  {{ r.point.name }} <span class="form-hint" style="display:inline">· {{ r.point.category }} · 命中 {{ r.hitCount }} 段</span>
                </div>
                <div v-for="s in r.segments" :key="s.id" class="snippet">
                  课时 {{ s.lessonId }} 第 {{ s.seq }} 段：{{ s.content }}
                </div>
                <div v-if="r.segments.length === 0" class="form-hint">暂无关联转写稿片段</div>
              </div>
            </div>
            <div v-else class="empty">输入关键词后查看检索结果</div>
          </div>
        </section>
      </div>

      <div>
        <section class="panel">
          <div class="panel-head">识别质量趋势 <small>来自 lesson.wer，虚线为下一课时预测</small></div>
          <div class="panel-body">
            <div v-if="loadingTrend" class="loading">正在计算趋势…</div>
            <template v-else-if="chart">
              <div class="chart-wrap">
                <svg viewBox="0 0 620 150" preserveAspectRatio="none">
                  <line class="chart-axis" x1="30" y1="130" x2="600" y2="130" />
                  <line class="chart-axis" x1="30" y1="25" x2="30" y2="130" />
                  <text class="chart-label" x="2" y="30">{{ chart.topLabel }}</text>
                  <text class="chart-label" x="2" y="132">0</text>
                  <path :d="chart.line" class="chart-line" />
                  <path v-if="chart.forecastLine" :d="chart.forecastLine" class="chart-forecast" />
                  <circle v-for="(d, i) in chart.dots" :key="i" :cx="d.x" :cy="d.y" r="3" class="chart-dot">
                    <title>{{ d.title }}</title>
                  </circle>
                  <circle v-if="chart.forecastDot" :cx="chart.forecastDot.x" :cy="chart.forecastDot.y" r="3" fill="var(--warn)" />
                </svg>
              </div>
              <div class="stat-row"><span>课时数</span><span>{{ trend.points.length }}</span></div>
              <div class="stat-row"><span>预测下一课时错误率</span><span>{{ trend.forecast != null ? (trend.forecast * 100).toFixed(2) + '%' : '—' }}</span></div>
              <div class="stat-row"><span>趋势判断</span><span>{{ trend.trend }}</span></div>
            </template>
            <div v-else class="empty">课时不足，暂无趋势数据</div>
          </div>
        </section>

        <section class="panel">
          <div class="panel-head">高频错因 <small>按知识点与错因分组统计</small></div>
          <div class="panel-body">
            <div v-if="loadingErrors" class="loading">正在统计…</div>
            <div v-else-if="errors.length === 0" class="empty">当前范围内没有错因记录</div>
            <table v-else class="grid">
              <thead>
                <tr><th>知识点</th><th>错因</th><th>次数</th><th>平均置信度</th></tr>
              </thead>
              <tbody>
                <tr v-for="(e, i) in errors" :key="i">
                  <td>{{ e.pointName }}</td>
                  <td>{{ errorTypeLabel[e.errorType] || e.errorType }}</td>
                  <td>{{ e.cnt }}</td>
                  <td>{{ e.avgConfidence }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </div>
    </div>

    <div v-if="toast" class="toast" :class="{ error: toastError }">{{ toast }}</div>
  </div>
</template>
