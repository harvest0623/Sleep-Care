<template>
    <div class="page daily-page">
        <div class="page-head">
            <div class="date-switch">
                <button class="arrow-btn" @click="shift(-1)"><AppIcon name="left" :size="18" /></button>
                <div class="date-text">
                    <div class="row gap-8">
                        <strong>{{ dateLabel.main }}</strong>
                        <span class="week">{{ dateLabel.week }}</span>
                        <span v-if="isToday" class="today-badge">今天</span>
                    </div>
                    <span class="source">数据来源：{{ record?.source === 2 ? '手动补录' : '夜栖手环 + 手动补录' }}</span>
                </div>
                <button class="arrow-btn" @click="shift(1)"><AppIcon name="right" :size="18" /></button>
                <button class="today-btn" @click="goLatest">最新</button>
            </div>
            <div class="row gap-12">
                <button class="btn btn-ghost" @click="exportPdf">
                    <AppIcon name="download" :size="15" />导出 PDF
                </button>
                <button class="btn btn-ghost" @click="shareOpen = true">
                    <AppIcon name="share" :size="15" />分享日报
                </button>
                <button class="btn btn-primary" @click="editRecord">
                    <AppIcon name="edit" :size="14" />{{ record ? '编辑记录' : '补录记录' }}
                </button>
            </div>
        </div>

        <section v-if="record" class="report-cover">
            <span class="cover-glow glow-a" aria-hidden="true" />
            <span class="cover-glow glow-b" aria-hidden="true" />
            <span class="cover-stars" aria-hidden="true" />
            <div class="cover-body">
                <div class="cover-main">
                    <div class="cover-eyebrow">
                        <span class="dot" />SLEEP REPORT · {{ dateLabel.full }}
                    </div>
                    <h1 class="cover-title">{{ headline }}<span class="accent">。</span></h1>
                    <p class="cover-sub">{{ coverSub }}</p>
                    <div class="cover-metrics">
                        <div v-for="item in coverMetrics" :key="item.label" class="cover-metric">
                            <span>{{ item.label }}</span>
                            <b>{{ item.value }}</b>
                        </div>
                    </div>
                </div>
                <div class="cover-score">
                    <svg viewBox="0 0 150 150" class="cover-ring" aria-hidden="true">
                        <defs>
                            <linearGradient id="coverRingGrad" x1="0" y1="0" x2="1" y2="1">
                                <stop offset="0%" stop-color="#B9B8F5" />
                                <stop offset="100%" stop-color="#7B79F2" />
                            </linearGradient>
                        </defs>
                        <circle cx="75" cy="75" r="64" class="ring-track" />
                        <circle
                            cx="75" cy="75" r="64"
                            class="ring-value"
                            :style="{ strokeDasharray: ringCircumference, strokeDashoffset: ringOffset }"
                            transform="rotate(-90 75 75)"
                        />
                    </svg>
                    <div class="cover-ring-center">
                        <b>{{ record.score }}</b>
                        <span>睡眠评分</span>
                        <em>{{ record.scoreLevel }}</em>
                    </div>
                </div>
            </div>
            <div class="cover-foot">
                <span class="cover-foot-note">
                    <AppIcon name="sparkle" :size="13" />
                    {{ rankText }}
                </span>
                <button class="cover-share" @click="shareOpen = true">
                    <AppIcon name="share" :size="13" />生成日报卡片
                </button>
            </div>
        </section>

        <section v-else class="report-cover cover-empty">
            <div class="cover-main">
                <div class="cover-eyebrow"><span class="dot" />SLEEP REPORT · {{ dateLabel.full }}</div>
                <h1 class="cover-title">这一晚还没有记录<span class="accent">。</span></h1>
                <p class="cover-sub">补录入睡与起床时间，夜栖会为你生成完整的睡眠日报。</p>
                <button class="btn btn-primary" @click="editRecord">补录这一晚</button>
            </div>
        </section>

        <div class="report-grid">
            <aside class="rail">
                <section class="card nights-card">
                    <div class="rail-head">
                        <span class="card-caption">近 7 晚</span>
                        <span class="rail-sub">点击切换</span>
                    </div>
                    <button
                        v-for="item in nights"
                        :key="item.date"
                        class="night-item"
                        :class="{ active: item.date === currentDate }"
                        @click="selectDate(item.date)"
                    >
                        <span class="night-bar" :style="{ background: nightBarColor(item) }" />
                        <span class="night-text">
                            <span class="night-date" :class="{ active: item.date === currentDate }">{{ shortDate(item.date) }}</span>
                            <span class="night-meta">{{ item.score ? `${item.hours}h · ${item.score} 分` : '无记录' }}</span>
                        </span>
                        <AppIcon v-if="item.score" name="right" :size="15" class="muted-2" />
                    </button>
                </section>

                <section class="card heat-card">
                    <div class="rail-head">
                        <span class="card-caption">近 4 周节律</span>
                        <span class="rail-sub">颜色越深越好</span>
                    </div>
                    <div class="heat-grid">
                        <span
                            v-for="cell in heatmap"
                            :key="cell.date"
                            class="heat-cell"
                            :class="[heatClass(cell), { future: cell.future, active: cell.date === currentDate }]"
                            :title="cell.label"
                            @click="!cell.future && selectDate(cell.date)"
                        />
                    </div>
                    <div class="heat-legend">
                        <span>少</span>
                        <i class="heat-cell" />
                        <i class="heat-cell lv1" />
                        <i class="heat-cell lv2" />
                        <i class="heat-cell lv3" />
                        <i class="heat-cell lv4" />
                        <span>好</span>
                    </div>
                </section>

                <section class="card weekly-card">
                    <div class="rail-head">
                        <span class="card-caption">本周概览</span>
                        <span class="rail-sub">近 7 晚</span>
                    </div>
                    <div class="mini-stats">
                        <div>
                            <span>平均评分</span>
                            <b>{{ weeklyOverview.avgScore }}<em>分</em></b>
                        </div>
                        <div>
                            <span>平均时长</span>
                            <b>{{ weeklyOverview.avgHours }}<em>h</em></b>
                        </div>
                        <div>
                            <span>7h 达标率</span>
                            <b>{{ weeklyOverview.targetRate }}<em>%</em></b>
                        </div>
                        <div>
                            <span>≥7h 晚数</span>
                            <b>{{ weeklyOverview.onTarget }}<em>/{{ weeklyOverview.validCount }}</em></b>
                        </div>
                    </div>
                    <button v-if="weeklyOverview.best" class="best-night" @click="selectDate(weeklyOverview.best.date)">
                        <span class="best-label">最佳一晚</span>
                        <span class="best-main">{{ weeklyOverview.best.label }} · {{ weeklyOverview.best.score }} 分</span>
                        <AppIcon name="right" :size="13" class="muted-2" />
                    </button>
                </section>

                <section class="card rhythm-card">
                    <div class="rail-head">
                        <span class="card-caption">作息规律</span>
                        <span class="rhythm-tag">{{ rhythm.type }}</span>
                    </div>
                    <div class="rhythm-row"><span>整体就寝</span><b>{{ rhythm.avgBed }}</b></div>
                    <div class="rhythm-row"><span>工作日</span><b>{{ rhythm.weekday }}</b></div>
                    <div class="rhythm-row"><span>周末</span><b>{{ rhythm.weekend }}</b></div>
                    <div class="rhythm-foot">
                        <span>就寝波动 ±{{ bedStd }} 分钟</span>
                        <div class="rhythm-track"><span :style="{ width: `${bedStdPercent}%` }" /></div>
                    </div>
                </section>

                <section class="card month-card">
                    <div class="rail-head">
                        <span class="card-caption">近 30 天</span>
                        <span class="rail-sub">持续记录</span>
                    </div>
                    <div class="month-grid">
                        <div><b>{{ monthStats.count }}</b><span>记录晚数</span></div>
                        <div><b>{{ monthStats.avgScore }}</b><span>平均评分</span></div>
                        <div><b>{{ monthStats.streak }}</b><span>连续天数</span></div>
                    </div>
                    <p v-if="monthStats.best" class="month-note">最佳 {{ monthStats.best.label }} · {{ monthStats.best.score }} 分</p>
                </section>

                <section class="card efficiency-card">
                    <div class="rail-head">
                        <span class="card-caption">睡眠效率</span>
                        <span class="rail-sub">近 7 晚</span>
                    </div>
                    <div class="eff-bars">
                        <div v-for="item in efficiencyTrend" :key="item.date" class="eff-col" :title="`${shortDate(item.date)} · ${item.eff || 0}%`">
                            <span class="eff-bar"><i :style="{ height: `${item.height}%` }" /></span>
                            <em>{{ item.label }}</em>
                        </div>
                    </div>
                    <div class="eff-foot">
                        <span>平均 {{ avg.efficiency }}%</span>
                        <span>最佳 {{ efficiencyBest }}%</span>
                    </div>
                </section>

                <section class="card goal-card">
                    <div class="rail-head">
                        <span class="card-caption">睡眠目标</span>
                        <span class="rail-sub">近 7 晚</span>
                    </div>
                    <div class="goal-list">
                        <div v-for="goal in sleepGoals" :key="goal.name" class="goal-row">
                            <div class="goal-top">
                                <span>{{ goal.name }}</span>
                                <b>{{ goal.hit }}/{{ goal.total }}</b>
                            </div>
                            <div class="goal-track"><span :style="{ width: `${goal.percent}%` }" /></div>
                            <em>{{ goal.hint }}</em>
                        </div>
                    </div>
                </section>
            </aside>

            <main class="main-col">
                <template v-if="record">
                    <section class="card breakdown-card">
                        <div class="section-head">
                            <div class="row gap-8">
                                <span class="block-icon"><AppIcon name="chart" :size="15" /></span>
                                <span class="card-caption">评分构成</span>
                                <span class="breakdown-total">满分 100</span>
                            </div>
                            <span v-if="scoreDelta !== null" class="delta-tag" :class="{ good: scoreDelta >= 0 }">
                                <AppIcon :name="scoreDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                                较前晚 {{ scoreDelta >= 0 ? '+' : '' }}{{ scoreDelta }} 分
                            </span>
                        </div>
                        <div class="breakdown-list">
                            <div v-for="item in breakdown" :key="item.name" class="breakdown-row">
                                <div class="breakdown-label">
                                    <span>{{ item.name }}</span>
                                    <em>{{ item.hint }}</em>
                                </div>
                                <div class="breakdown-track">
                                    <span class="breakdown-fill" :style="{ width: `${(item.earned / item.max) * 100}%` }" />
                                </div>
                                <span class="breakdown-score">{{ item.earned }}<i>/{{ item.max }}</i></span>
                            </div>
                        </div>
                    </section>

                    <section class="card kpi-card">
                        <div class="section-head">
                            <span class="card-caption">关键指标</span>
                            <span class="rail-sub">与近 7 晚均值对比</span>
                        </div>
                        <div class="kpi-grid">
                            <div class="kpi-item">
                                <span class="kpi-label">入睡时间</span>
                                <strong>{{ record.bedTime }}</strong>
                                <span class="kpi-sub" :class="deltaTone(bedDelta)">{{ bedDeltaText }}</span>
                            </div>
                            <div class="kpi-item">
                                <span class="kpi-label">起床时间</span>
                                <strong>{{ record.wakeTime }}</strong>
                                <span class="kpi-sub muted">睡眠窗口 {{ duration(spanMinutes(record.bedTime, record.wakeTime)) }}</span>
                            </div>
                            <div class="kpi-item">
                                <span class="kpi-label">总时长</span>
                                <strong>{{ record.durationLabel }}</strong>
                                <span class="kpi-sub" :class="deltaTone(hoursDelta)">{{ hoursDeltaText }}</span>
                            </div>
                            <div class="kpi-item">
                                <span class="kpi-label">入睡耗时</span>
                                <strong>{{ record.latencyMinutes ?? '—' }}<em v-if="record.latencyMinutes"> 分钟</em></strong>
                                <span class="kpi-sub" :class="record.latencyMinutes > 30 ? 'warn' : 'good'">
                                    {{ record.latencyMinutes > 30 ? '偏慢，建议提前上床' : '正常范围（<30 分钟）' }}
                                </span>
                            </div>
                            <div class="kpi-item">
                                <span class="kpi-label">夜醒次数</span>
                                <strong>{{ record.wakeCount ?? 0 }}<em> 次</em></strong>
                                <span class="kpi-sub" :class="record.wakeCount >= 3 ? 'warn' : 'good'">均值 {{ avg.wake }} 次</span>
                            </div>
                            <div class="kpi-item">
                                <span class="kpi-label">有效睡眠</span>
                                <strong>{{ efficiency }}<em>%</em></strong>
                                <span class="kpi-sub muted">清醒 {{ duration(record.awakeMinutes) }}</span>
                            </div>
                            <div class="kpi-item">
                                <span class="kpi-label">平均心率</span>
                                <strong>{{ record.avgHeartRate ?? '—' }}<em v-if="record.avgHeartRate"> bpm</em></strong>
                                <span class="kpi-sub" :class="record.avgHeartRate ? 'good' : 'muted'">
                                    {{ record.avgHeartRate ? '夜间静息参考 60 bpm' : '未接入心率设备' }}
                                </span>
                            </div>
                            <div class="kpi-item">
                                <span class="kpi-label">就寝波动</span>
                                <strong>±{{ bedStd }}<em> 分钟</em></strong>
                                <span class="kpi-sub" :class="bedStd <= 30 ? 'good' : 'warn'">
                                    {{ bedStd <= 30 ? '作息比较规律' : '就寝时间有波动' }}
                                </span>
                            </div>
                        </div>
                    </section>

                    <section class="card stage-card">
                        <div class="section-head">
                            <span class="card-caption">睡眠阶段</span>
                            <span class="rail-sub">深睡越多，恢复越充分</span>
                        </div>
                        <StageBar
                            :deep="record.deepMinutes"
                            :light="record.lightMinutes"
                            :rem="record.remMinutes"
                            :awake="record.awakeMinutes"
                            :height="12"
                            style="margin-top: 16px"
                        />
                        <div class="stage-grid">
                            <div v-for="item in stageItems" :key="item.name" class="stage-item">
                                <span class="stage-name"><i :style="{ background: item.dot }" />{{ item.name }}</span>
                                <strong>{{ duration(item.minutes) }}</strong>
                                <span class="stage-pct">{{ item.pct }}%</span>
                                <span class="stage-ideal" :class="item.ok ? 'good' : 'warn'">{{ item.idealText }}</span>
                            </div>
                        </div>
                        <div class="timeline-wrap">
                            <SleepTimeline
                                :bed-time="record.bedTime"
                                :wake-time="record.wakeTime"
                                :deep="record.deepMinutes"
                                :light="record.lightMinutes"
                                :rem="record.remMinutes"
                                :awake="record.awakeMinutes"
                            />
                        </div>
                        <div v-if="cycleInfo" class="cycle-area">
                            <div class="cycle-head">
                                <span>睡眠周期</span>
                                <span class="rail-sub">约 90 分钟 / 周期 · 昨夜 {{ cycleInfo.cycles }} 个</span>
                            </div>
                            <div class="cycle-blocks">
                                <span
                                    v-for="index in 5"
                                    :key="index"
                                    class="cycle-block"
                                    :class="{ full: index <= cycleInfo.complete }"
                                >
                                    <i
                                        v-if="index <= cycleInfo.complete"
                                        style="width: 100%"
                                    />
                                    <i v-else-if="index === cycleInfo.complete + 1" :style="{ width: `${cycleInfo.partialPct}%` }" />
                                </span>
                            </div>
                            <p class="cycle-note">
                                完成 {{ cycleInfo.complete }} 个完整周期
                                <template v-if="cycleInfo.partialMinutes > 0">，第 {{ cycleInfo.complete + 1 }} 个周期进行到 {{ cycleInfo.partialMinutes }} 分钟</template>。
                                在周期末醒来更清爽，{{ cycleInfo.idealWake }} 左右是较合适的起床窗口。
                            </p>
                        </div>
                    </section>

                    <section class="card insight-card">
                        <div class="section-head">
                            <div class="row gap-8">
                                <span class="block-icon warm"><AppIcon name="sparkle" :size="15" /></span>
                                <span class="card-caption">睡眠洞察</span>
                            </div>
                            <button class="link" @click="router.push('/sleep/trend')">
                                查看趋势<AppIcon name="right" :size="13" />
                            </button>
                        </div>
                        <div class="insight-grid">
                            <div v-for="item in insights" :key="item.title" class="insight-item" :class="item.tone">
                                <span class="insight-icon"><AppIcon :name="item.icon" :size="15" /></span>
                                <div class="insight-text">
                                    <strong>{{ item.title }}</strong>
                                    <p>{{ item.text }}</p>
                                </div>
                            </div>
                        </div>
                    </section>

                    <section v-if="daily?.morningCheckin" class="card morning-card">
                        <div class="section-head">
                            <div class="row gap-8">
                                <span class="block-icon sun"><AppIcon name="sun" :size="15" /></span>
                                <span class="card-caption">次晨状态</span>
                            </div>
                            <span class="rail-sub">醒来后的身体感受</span>
                        </div>
                        <div class="morning-body">
                            <div class="morning-meter">
                                <span class="meter-label">精神状态 · {{ energyLabels[daily.morningCheckin.energy] || '—' }}</span>
                                <div class="meter-bar">
                                    <i v-for="n in 5" :key="n" :class="{ on: n <= (daily.morningCheckin.energy || 0) }" />
                                </div>
                            </div>
                            <div class="morning-meter">
                                <span class="meter-label">心情 · {{ moodLabels[daily.morningCheckin.mood] || '—' }}</span>
                                <div class="meter-bar mood">
                                    <i v-for="n in 5" :key="n" :class="{ on: n <= (daily.morningCheckin.mood || 0) }" />
                                </div>
                            </div>
                        </div>
                        <p v-if="daily.morningCheckin.note" class="morning-note">「{{ daily.morningCheckin.note }}」</p>
                    </section>

                    <section class="card detail-card">
                        <div class="section-head">
                            <span class="card-caption">睡眠明细</span>
                            <span class="rail-sub">均值为近 7 晚数据</span>
                        </div>
                        <div class="detail-head">
                            <span class="col-name">指标</span>
                            <span class="col-value">昨夜</span>
                            <span class="col-value">7 日均值</span>
                            <span class="col-eval">评价</span>
                        </div>
                        <div v-for="row in detailRows" :key="row.name" class="detail-row">
                            <span class="col-name">{{ row.name }}</span>
                            <span class="col-value" :class="{ faded: row.value === '—' }">{{ row.value }}</span>
                            <span class="col-value muted">{{ row.avg }}</span>
                            <span class="col-eval" :style="{ color: row.color }">{{ row.evalText }}</span>
                        </div>
                    </section>

                    <section class="card trend-card">
                        <div class="section-head">
                            <span class="card-caption">近 7 晚评分趋势</span>
                            <button class="link" @click="router.push('/sleep/trend')">
                                趋势分析<AppIcon name="right" :size="13" />
                            </button>
                        </div>
                        <div class="trend-chart">
                            <svg viewBox="0 0 640 150" class="trend-svg" role="img" aria-label="近 7 晚睡眠评分趋势">
                                <defs>
                                    <linearGradient id="trendFill" x1="0" y1="0" x2="0" y2="1">
                                        <stop offset="0%" stop-color="#7a78e8" stop-opacity="0.35" />
                                        <stop offset="100%" stop-color="#7a78e8" stop-opacity="0" />
                                    </linearGradient>
                                </defs>
                                <line x1="18" y1="120" x2="622" y2="120" class="trend-axis" />
                                <path :d="trendArea" fill="url(#trendFill)" />
                                <path :d="trendLine" class="trend-line" />
                                <g v-for="point in trendPoints" :key="point.date">
                                    <template v-if="point.has">
                                        <circle :cx="point.x" :cy="point.y" r="4" class="trend-dot" />
                                        <text :x="point.x" :y="point.y - 10" text-anchor="middle" class="trend-value">{{ point.score }}</text>
                                    </template>
                                    <text :x="point.x" y="140" text-anchor="middle" class="trend-label">{{ point.label }}</text>
                                </g>
                            </svg>
                        </div>
                        <div class="trend-foot">
                            <span>周均 <b>{{ weeklyOverview.avgScore }}</b> 分</span>
                            <span>最高 <b>{{ trendSummary.best }}</b> 分</span>
                            <span>最低 <b>{{ trendSummary.worst }}</b> 分</span>
                        </div>
                    </section>
                </template>

                <section v-else class="card empty-card">
                    <span class="empty-orb"><AppIcon name="moon" :size="24" /></span>
                    <h3>这一天还没有睡眠记录</h3>
                    <p>可能昨晚没有佩戴手环，或者数据还没同步。补录入睡与起床时间，同样能生成完整的睡眠日报。</p>
                    <div class="empty-actions">
                        <button class="btn btn-primary" @click="editRecord">补录这一晚</button>
                        <button
                            v-if="latestDate && latestDate !== currentDate"
                            class="btn btn-ghost"
                            @click="selectDate(latestDate)"
                        >
                            查看最近一晚
                        </button>
                    </div>
                    <div class="empty-tips">
                        <div><AppIcon name="clock" :size="13" /><span>睡眠时长与阶段</span></div>
                        <div><AppIcon name="chart" :size="13" /><span>评分构成与趋势</span></div>
                        <div><AppIcon name="sparkle" :size="13" /><span>个性化睡眠建议</span></div>
                    </div>
                </section>
            </main>

            <aside class="side-col">
                <section class="night-plan">
                    <div class="np-head">
                        <span class="np-tag"><AppIcon name="moon" :size="13" />今晚睡眠计划</span>
                        <span class="np-cycles">{{ bedtimePlan.cycles }} 个周期</span>
                    </div>
                    <div v-if="!countdown.passed" class="np-countdown">
                        <span>距离建议就寝还有</span>
                        <b>{{ countdown.hours }}<em>时</em>{{ countdown.minutes }}<em>分</em></b>
                    </div>
                    <div v-else class="np-countdown passed">已到建议就寝时间</div>
                    <div class="np-rows">
                        <div><span>建议上床</span><b>{{ bedtimePlan.bed }}</b></div>
                        <div><span>预计起床</span><b>{{ bedtimePlan.wake }}</b></div>
                        <div><span>目标时长</span><b>{{ bedtimePlan.hours }}h</b></div>
                    </div>
                    <p class="np-hint">{{ bedtimePlan.hint }}</p>
                    <button class="np-btn" @click="router.push('/sounds')">
                        <AppIcon name="play" :size="12" />播放睡前音频
                    </button>
                </section>

                <section v-if="rituals.items?.length" class="card ritual-card">
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="block-icon"><AppIcon name="moon" :size="14" /></span>
                            <span class="card-caption">睡前仪式</span>
                        </div>
                        <span class="rail-sub">{{ rituals.doneCount || 0 }}/{{ rituals.total || rituals.items.length }}</span>
                    </div>
                    <div class="ritual-progress"><span :style="{ width: `${rituals.progress || 0}%` }" /></div>
                    <button
                        v-for="item in rituals.items"
                        :key="item.key"
                        class="ritual-item"
                        :class="{ done: item.done }"
                        :disabled="ritualSaving === item.key"
                        @click="toggleRitual(item.key)"
                    >
                        <span class="ritual-check"><AppIcon :name="item.done ? 'check' : 'circle'" :size="13" /></span>
                        <span class="ritual-title">{{ item.title }}</span>
                        <AppIcon :name="item.icon" :size="14" class="muted-2" />
                    </button>
                    <p class="ritual-hint">完成全部仪式，身体会更快进入睡眠状态。</p>
                </section>

                <section class="card tip-card">
                    <div class="section-head">
                        <span class="card-caption">今晚可以试试</span>
                        <button class="link" @click="router.push('/sounds')">
                            听音频<AppIcon name="right" :size="13" />
                        </button>
                    </div>
                    <div v-for="(tip, index) in tips" :key="tip.title" class="tip-item">
                        <span class="tip-index">{{ index + 1 }}</span>
                        <div class="tip-text">
                            <strong>{{ tip.title }}</strong>
                            <span>{{ tip.desc }}</span>
                        </div>
                    </div>
                </section>

                <section v-if="sleepDebt > 0" class="card debt-card">
                    <div class="section-head">
                        <span class="card-caption">近 7 晚睡眠债</span>
                        <span class="tag" :class="sleepDebt > 5 ? 'tag-warn' : 'tag-success'">{{ sleepDebt > 5 ? '需要补觉' : '可控' }}</span>
                    </div>
                    <div class="debt-value"><b>{{ sleepDebt }}</b><em>小时</em></div>
                    <div class="debt-track"><span :style="{ width: `${Math.min(100, (sleepDebt / 12) * 100)}%` }" /></div>
                    <p class="debt-hint">按每晚 8 小时目标计算，缺口不会自动消失，周末分两次补更有效。</p>
                </section>

                <section class="card audio-card">
                    <div class="section-head">
                        <span class="card-caption">匹配音频</span>
                        <span class="rail-sub">根据昨晚睡眠推荐</span>
                    </div>
                    <button v-for="sound in sounds" :key="sound.id" class="audio-item" @click="router.push(`/player/${sound.id}?play=1`)">
                        <span class="audio-cover" :style="{ background: sound.coverColor }">
                            <AppIcon name="wave" :size="16" />
                        </span>
                        <span class="audio-info">
                            <span class="audio-title">{{ sound.title }}</span>
                            <span class="audio-sub">{{ sound.category }} · {{ sound.durationLabel }}</span>
                        </span>
                        <AppIcon name="play" :size="17" class="brand-text" />
                    </button>
                </section>

                <section v-if="articles.length" class="card knowledge-card">
                    <div class="section-head">
                        <span class="card-caption">睡眠知识</span>
                        <button class="link" @click="router.push('/articles')">
                            全部<AppIcon name="right" :size="13" />
                        </button>
                    </div>
                    <button v-for="article in articles" :key="article.id" class="knowledge-item" @click="router.push(`/articles/${article.id}`)">
                        <span class="knowledge-cover" :style="{ background: article.coverColor || 'linear-gradient(135deg,#3C3A8F,#7A78E8)' }">
                            <AppIcon name="book" :size="15" />
                        </span>
                        <span class="knowledge-text">
                            <strong>{{ article.title }}</strong>
                            <span>{{ article.category }} · {{ article.readMinutes }} 分钟阅读</span>
                        </span>
                    </button>
                </section>

                <section v-if="plan" class="plan-box">
                    <div class="row gap-6">
                        <AppIcon name="target" :size="13" style="color: #A5A3F5" />
                        <span class="box-tag">进行中的计划</span>
                    </div>
                    <h4>{{ plan.title }}</h4>
                    <p>第 {{ plan.currentDay }}/{{ plan.days }} 天 · 连续打卡 {{ plan.checkinDates?.length || 0 }} 天</p>
                    <div class="box-progress"><span :style="{ width: `${plan.progress}%` }" /></div>
                    <button class="box-btn" @click="router.push('/plans')">去完成任务</button>
                </section>

                <section class="card expert-card">
                    <div class="expert-head">
                        <span class="expert-avatar">夜</span>
                        <div class="expert-meta">
                            <strong>夜栖睡眠研究院</strong>
                            <em>基于这一晚的数据</em>
                        </div>
                    </div>
                    <p class="expert-quote">“{{ expertText }}”</p>
                    <button class="link" @click="router.push('/therapists')">
                        找助眠师聊聊<AppIcon name="right" :size="13" />
                    </button>
                </section>
            </aside>
        </div>

        <SleepRecordDialog v-model:open="recordOpen" :initial="record" @saved="load" />

        <teleport to="body">
            <transition name="fade">
                <div v-if="shareOpen" class="share-mask" @click.self="shareOpen = false">
                    <div class="share-panel">
                        <div class="share-head">
                            <div>
                                <h3>分享睡眠日报</h3>
                                <p>把这一晚的恢复状态保存下来</p>
                            </div>
                            <button class="share-close" @click="shareOpen = false"><AppIcon name="close" :size="18" /></button>
                        </div>
                        <div v-if="record" class="poster">
                            <div class="poster-top">
                                <span class="poster-brand"><i />夜栖 · 睡眠日报</span>
                                <span class="poster-date">{{ dateLabel.full }}</span>
                            </div>
                            <div class="poster-score">
                                <b>{{ record.score }}</b>
                                <span>/ 100 · {{ record.scoreLevel }}</span>
                            </div>
                            <p class="poster-headline">{{ headline }}</p>
                            <div class="poster-stats">
                                <div v-for="item in coverMetrics.slice(0, 3)" :key="item.label">
                                    <span>{{ item.label }}</span>
                                    <b>{{ item.value }}</b>
                                </div>
                            </div>
                            <div class="poster-foot">
                                <span>{{ coverSub }}</span>
                                <span>夜栖 · 好好睡觉</span>
                            </div>
                        </div>
                        <div class="share-actions">
                            <button class="btn btn-ghost" @click="shareOpen = false">关闭</button>
                            <button class="btn btn-ghost" @click="exportPdf"><AppIcon name="download" :size="14" />导出 PDF</button>
                            <button class="btn btn-primary" @click="copyShare"><AppIcon name="share" :size="14" />复制日报文案</button>
                        </div>
                    </div>
                </div>
            </transition>
        </teleport>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import StageBar from '../components/StageBar.vue'
import SleepTimeline from '../components/SleepTimeline.vue'
import SleepRecordDialog from '../components/SleepRecordDialog.vue'
import { contentApi, planApi, sleepApi, workspaceApi } from '../api'
import { toast } from '../utils/toast'

const route = useRoute()
const router = useRouter()

const daily = ref<any>(null)
const allRecords = ref<any[]>([])
const plan = ref<any>(null)
const sounds = ref<any[]>([])
const rituals = ref<any>({ items: [], doneCount: 0, total: 0, progress: 0 })
const articles = ref<any[]>([])
const ritualSaving = ref('')
const currentDate = ref('')
const recordOpen = ref(false)
const shareOpen = ref(false)
const nowTick = ref(Date.now())
let nowTimer: number | undefined

const record = computed(() => daily.value?.record || null)
const previous = computed(() => daily.value?.previous || null)
const scoreDelta = computed(() => (record.value && previous.value ? record.value.score - previous.value.score : null))
const isToday = computed(() => currentDate.value === todayString())

const energyLabels = ['', '很低', '偏低', '一般', '不错', '充沛']
const moodLabels = ['', '低落', '平静', '一般', '愉快', '很好']

function parseDate(value: string) {
    const [year, month, day] = value.split('-').map(Number)
    return new Date(year, month - 1, day)
}

function formatDate(date: Date) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function addDays(date: Date, delta: number) {
    const next = new Date(date)
    next.setDate(next.getDate() + delta)
    return next
}

function todayString() {
    return formatDate(new Date())
}

function duration(minutes: number) {
    const value = Math.max(0, Math.round(minutes || 0))
    return `${Math.floor(value / 60)}h${String(value % 60).padStart(2, '0')}m`
}

function shortDate(date: string) {
    const value = parseDate(date)
    return `${value.getMonth() + 1} 月 ${value.getDate()} 日`
}

const dateLabel = computed(() => {
    const date = currentDate.value ? parseDate(currentDate.value) : new Date()
    return {
        main: `${date.getMonth() + 1} 月 ${date.getDate()} 日`,
        week: `周${'日一二三四五六'[date.getDay()]}`,
        full: `${date.getFullYear()} 年 ${date.getMonth() + 1} 月 ${date.getDate()} 日 · 周${'日一二三四五六'[date.getDay()]}`
    }
})

const nights = computed(() => {
    if (!currentDate.value) return []
    const map = new Map(allRecords.value.map((item) => [item.date, item]))
    const base = parseDate(currentDate.value)
    return Array.from({ length: 7 }, (_, index) => {
        const date = addDays(base, index - 6)
        const key = formatDate(date)
        const item: any = map.get(key)
        return { date: key, score: item?.score || 0, hours: item?.hours || 0 }
    })
})

const window7 = computed(() => {
    if (!currentDate.value) return []
    const end = parseDate(currentDate.value)
    const start = addDays(end, -6)
    return allRecords.value.filter((item) => {
        const date = parseDate(item.date)
        return date >= start && date <= end
    })
})

function efficiencyOf(item: any) {
    const total = item?.totalMinutes || 0
    if (!total) return 0
    return Math.round(((total - (item.awakeMinutes || 0)) * 100) / total)
}

const avg = computed(() => {
    const valid = window7.value.filter((item) => item.score > 0)
    const pick = (key: string) => {
        if (!valid.length) return 0
        return valid.reduce((sum, item) => sum + (Number(item[key]) || 0), 0) / valid.length
    }
    return {
        latency: Math.round(pick('latencyMinutes')),
        wake: Number(pick('wakeCount').toFixed(1)),
        hours: Number(pick('hours').toFixed(1)),
        score: Math.round(pick('score')),
        deepRate: Math.round(pick('deepRate')),
        efficiency: Math.round(valid.reduce((sum, item) => sum + efficiencyOf(item), 0) / (valid.length || 1))
    }
})

const efficiency = computed(() => efficiencyOf(record.value))

function clockMinutes(value: string) {
    const [hour, minute] = value.split(':').map(Number)
    const total = hour * 60 + minute
    return hour < 12 ? total + 24 * 60 : total
}

function spanMinutes(bed: string, wake: string) {
    if (!bed || !wake) return 0
    const start = bed.split(':').reduce((total, part, index) => total + Number(part) * (index === 0 ? 60 : 1), 0)
    let end = wake.split(':').reduce((total, part, index) => total + Number(part) * (index === 0 ? 60 : 1), 0)
    if (end <= start) end += 24 * 60
    return end - start
}

const bedStd = computed(() => {
    const list = window7.value.filter((item) => item.bedTime).map((item) => clockMinutes(item.bedTime))
    if (list.length < 2) return 0
    const mean = list.reduce((sum, value) => sum + value, 0) / list.length
    const variance = list.reduce((sum, value) => sum + Math.pow(value - mean, 2), 0) / list.length
    return Math.round(Math.sqrt(variance))
})

const bedDelta = computed(() => {
    const list = window7.value.filter((item) => item.bedTime)
    if (!record.value?.bedTime || list.length < 2) return null
    const mean = list.reduce((sum, item) => sum + clockMinutes(item.bedTime), 0) / list.length
    return Math.round(clockMinutes(record.value.bedTime) - mean)
})

const hoursDelta = computed(() => {
    if (!record.value) return null
    return Number((record.value.hours - avg.value.hours).toFixed(1))
})

function deltaTone(value: number | null) {
    if (value === null || value === 0) return 'muted'
    return value > 0 ? 'warn' : 'good'
}

const bedDeltaText = computed(() => {
    if (bedDelta.value === null) return '记录不足，无法对比'
    if (bedDelta.value === 0) return '与近 7 晚一致'
    return `${bedDelta.value > 0 ? '晚' : '早'} ${Math.abs(bedDelta.value)} 分钟`
})

const hoursDeltaText = computed(() => {
    if (hoursDelta.value === null) return '—'
    if (hoursDelta.value === 0) return '与均值持平'
    return `较均值 ${hoursDelta.value > 0 ? '+' : ''}${hoursDelta.value} 小时`
})

const sleepDebt = computed(() => {
    const valid = window7.value.filter((item) => item.score > 0)
    if (!valid.length) return 0
    const actual = valid.reduce((sum, item) => sum + item.hours, 0)
    return Math.max(0, Number((8 * valid.length - actual).toFixed(1)))
})

const ringCircumference = Number((2 * Math.PI * 64).toFixed(1))
const ringOffset = computed(() => ringCircumference * (1 - Math.min(100, Math.max(0, record.value?.score || 0)) / 100))

const rank = computed(() => {
    const scores = allRecords.value.filter((item) => item.score > 0).map((item) => item.score)
    if (!record.value) return 0
    return scores.filter((value) => value > record.value.score).length + 1
})
const rankText = computed(() => {
    const total = allRecords.value.filter((item) => item.score > 0).length
    if (!record.value || total === 0) return '睡眠评分'
    if (rank.value === 1) return `近 ${total} 晚中最好的一晚`
    return `近 ${total} 晚中排第 ${rank.value}`
})

const headline = computed(() => {
    if (!record.value) return '今晚好好休息'
    const score = record.value.score || 0
    if (score >= 85) return '一夜好眠，恢复满分'
    if (score >= 75) return '睡得不错，节奏在线'
    if (score >= 60) return '睡眠一般，今晚微调'
    return '昨晚有点辛苦，今晚早点睡'
})

const coverSub = computed(() => {
    if (!record.value) return ''
    const diff = record.value.score - avg.value.score
    const parts: string[] = []
    if (window7.value.filter((item) => item.score > 0).length >= 2) {
        parts.push(`评分${diff >= 0 ? '高于' : '低于'}近 7 晚均值 ${Math.abs(diff)} 分`)
    }
    const deepRate = record.value.deepRate || 0
    parts.push(deepRate >= 20 ? `深睡占比 ${deepRate}%，修复充分` : `深睡占比 ${deepRate}%，略低于理想区间`)
    if (record.value.latencyMinutes) {
        parts.push(`入睡用时 ${record.value.latencyMinutes} 分钟`)
    }
    return `${parts.join('，')}。`
})

const coverMetrics = computed(() => {
    if (!record.value) return []
    return [
        { label: '睡眠时长', value: record.value.durationLabel },
        { label: '深睡', value: duration(record.value.deepMinutes) },
        { label: '入睡耗时', value: `${record.value.latencyMinutes ?? 0} 分钟` },
        { label: '有效睡眠', value: `${efficiency.value}%` }
    ]
})

const breakdown = computed(() => {
    if (!record.value) return []
    const total = record.value.totalMinutes || 0
    const deepRate = record.value.deepRate || 0
    const durationScore = Math.min(1, total / 480) * 45
    const deepScore = Math.min(1, deepRate / 22) * 30
    const latencyPenalty = record.value.latencyMinutes == null ? 0 : Math.min(15, record.value.latencyMinutes / 4)
    const wakePenalty = record.value.wakeCount == null ? 0 : Math.min(10, record.value.wakeCount * 2.5)
    const awakePenalty = Math.min(10, (record.value.awakeMinutes || 0) / 12)
    const steady = Math.max(0, 25 - latencyPenalty - wakePenalty - awakePenalty)
    return [
        { name: '睡眠时长', earned: Math.round(durationScore), max: 45, hint: `${record.value.durationLabel} · 目标 8 小时` },
        { name: '深睡质量', earned: Math.round(deepScore), max: 30, hint: `深睡占比 ${deepRate}% · 理想 22%` },
        {
            name: '入睡与安稳',
            earned: Math.round(steady),
            max: 25,
            hint: `入睡 ${record.value.latencyMinutes ?? '—'} 分钟 · 夜醒 ${record.value.wakeCount ?? 0} 次`
        }
    ]
})

const stageItems = computed(() => {
    if (!record.value) return []
    const total = record.value.totalMinutes || 1
    const config = [
        { name: '深睡', minutes: record.value.deepMinutes, dot: '#3C3A8F', min: 15, max: 25, idealText: '理想 15–25%' },
        { name: '浅睡', minutes: record.value.lightMinutes, dot: '#7A78E8', min: 45, max: 60, idealText: '理想 45–60%' },
        { name: 'REM', minutes: record.value.remMinutes, dot: '#B9B8F5', min: 20, max: 25, idealText: '理想 20–25%' },
        { name: '清醒', minutes: record.value.awakeMinutes, dot: '#C7C7CC', min: 0, max: 8, idealText: '理想 < 8%' }
    ]
    return config.map((item) => {
        const pct = Math.round(((item.minutes || 0) * 100) / total)
        return { ...item, pct, ok: pct >= item.min && pct <= item.max }
    })
})

const insights = computed(() => {
    if (!record.value) return []
    const list: Array<{ icon: string; tone: string; title: string; text: string }> = []
    const deepRate = record.value.deepRate || 0
    const latency = record.value.latencyMinutes || 0
    const wake = record.value.wakeCount || 0
    const diff = record.value.score - avg.value.score

    list.push(
        deepRate >= 20
            ? { icon: 'moon', tone: 'good', title: '深睡修复到位', text: `深睡 ${duration(record.value.deepMinutes)}，占比 ${deepRate}%，身体修复和记忆巩固都在正常节奏。` }
            : { icon: 'moon', tone: 'warn', title: '深睡还可以更深', text: `深睡占比 ${deepRate}%，低于理想 22%。固定起床时间、睡前调暗灯光会有帮助。` }
    )
    if (latency <= 20) {
        list.push({ icon: 'clock', tone: 'good', title: '入睡很快', text: `躺下 ${latency} 分钟就睡着了，说明睡前放松节奏有效，继续保持。` })
    } else if (latency <= 30) {
        list.push({ icon: 'clock', tone: 'neutral', title: '入睡稍慢', text: `躺了 ${latency} 分钟才入睡，睡前 10 分钟试试 4-7-8 呼吸。` })
    } else {
        list.push({ icon: 'clock', tone: 'warn', title: '入睡偏慢', text: `入睡耗时 ${latency} 分钟，建议提前 20 分钟上床，并远离屏幕。` })
    }
    list.push(
        wake <= 1
            ? { icon: 'wave', tone: 'good', title: '夜间很安稳', text: `整夜仅夜醒 ${wake} 次，睡眠连续性不错。` }
            : { icon: 'wave', tone: 'warn', title: '夜间有中断', text: `夜醒 ${wake} 次，可能和体感温度或环境噪声有关，试试连续白噪音。` }
    )
    list.push({
        icon: 'chart',
        tone: diff >= 0 ? 'good' : 'warn',
        title: '周内对比',
        text: window7.value.filter((item) => item.score > 0).length >= 2
            ? `本晚评分${diff >= 0 ? '高于' : '低于'}近 7 晚均值 ${Math.abs(diff)} 分，睡眠债约 ${sleepDebt.value} 小时。`
            : '再记录几晚，就能看到你的周内变化。'
    })
    return list
})

const detailRows = computed(() => {
    if (!record.value) return []
    const latency = record.value.latencyMinutes || 0
    const wake = record.value.wakeCount || 0
    const deepRate = record.value.deepRate || 0
    return [
        {
            name: '入睡耗时',
            value: `${latency} 分钟`,
            avg: `${avg.value.latency} 分钟`,
            evalText: latency > 30 ? '偏慢，建议提前上床' : '正常范围',
            color: latency > 30 ? '#B26A00' : '#248A3D'
        },
        {
            name: '夜醒次数',
            value: `${wake} 次`,
            avg: `${avg.value.wake} 次`,
            evalText: wake >= 3 ? '偏多，注意夜间环境' : '正常范围',
            color: wake >= 3 ? '#B26A00' : '#248A3D'
        },
        {
            name: '深睡占比',
            value: `${deepRate}%`,
            avg: `${avg.value.deepRate}%`,
            evalText: deepRate >= 20 ? '处于理想区间' : '略低于理想区间',
            color: deepRate >= 20 ? '#248A3D' : '#B26A00'
        },
        {
            name: '有效睡眠',
            value: `${efficiency.value}%`,
            avg: `${avg.value.efficiency}%`,
            evalText: efficiency.value >= 90 ? '连续性很好' : '有提升空间',
            color: efficiency.value >= 90 ? '#248A3D' : '#B26A00'
        },
        {
            name: '平均心率',
            value: record.value.avgHeartRate ? `${record.value.avgHeartRate} bpm` : '—',
            avg: '60 bpm',
            evalText: record.value.avgHeartRate ? (record.value.avgHeartRate <= 62 ? '优于静息均值' : '略高于静息均值') : '未接入心率设备',
            color: record.value.avgHeartRate ? '#248A3D' : '#C7C7CC'
        }
    ]
})

const heatmap = computed(() => {
    if (!currentDate.value) return []
    const map = new Map(allRecords.value.map((item) => [item.date, item]))
    const end = parseDate(currentDate.value)
    const start = addDays(end, -27)
    const today = parseDate(todayString())
    return Array.from({ length: 28 }, (_, index) => {
        const date = addDays(start, index)
        const key = formatDate(date)
        const item: any = map.get(key)
        return {
            date: key,
            score: item?.score || 0,
            future: date > today,
            label: `${date.getMonth() + 1} 月 ${date.getDate()} 日${item ? ` · ${item.score} 分` : ' · 无记录'}`
        }
    })
})

function heatClass(cell: any) {
    if (cell.future) return 'empty'
    if (!cell.score) return 'empty'
    if (cell.score >= 85) return 'lv4'
    if (cell.score >= 75) return 'lv3'
    if (cell.score >= 60) return 'lv2'
    return 'lv1'
}

function formatClock(value: number) {
    const total = ((Math.round(value) % 1440) + 1440) % 1440
    return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`
}

const weeklyOverview = computed(() => {
    const valid = window7.value.filter((item) => item.score > 0)
    const best = valid.slice().sort((a, b) => b.score - a.score)[0] || null
    const onTarget = valid.filter((item) => item.hours >= 7).length
    return {
        avgScore: valid.length ? Math.round(valid.reduce((sum, item) => sum + item.score, 0) / valid.length) : 0,
        avgHours: avg.value.hours,
        onTarget,
        validCount: valid.length,
        targetRate: valid.length ? Math.round((onTarget * 100) / valid.length) : 0,
        best: best ? { date: best.date, label: shortDate(best.date), score: best.score } : null
    }
})

const rhythm = computed(() => {
    const valid = window7.value.filter((item) => item.score > 0 && item.bedTime)
    const avgOf = (list: any[]) =>
        list.length ? list.reduce((sum, item) => sum + clockMinutes(item.bedTime), 0) / list.length : null
    const weekdayList = valid.filter((item) => {
        const day = parseDate(item.date).getDay()
        return day >= 1 && day <= 5
    })
    const weekendList = valid.filter((item) => {
        const day = parseDate(item.date).getDay()
        return day === 0 || day === 6
    })
    const avgBed = avgOf(valid)
    const normalized = avgBed === null ? null : avgBed >= 1440 ? avgBed - 1440 : avgBed
    let type = '记录不足'
    if (normalized !== null) {
        if (normalized < 23 * 60) type = '早睡型'
        else if (normalized <= 24 * 60 + 30) type = '规律型'
        else type = '夜猫型'
    }
    const weekday = avgOf(weekdayList)
    const weekend = avgOf(weekendList)
    return {
        type,
        avgBed: avgBed === null ? '—' : formatClock(avgBed),
        weekday: weekday === null ? '—' : formatClock(weekday),
        weekend: weekend === null ? '—' : formatClock(weekend)
    }
})

const bedStdPercent = computed(() => Math.min(100, Math.max(6, (bedStd.value / 120) * 100)))

const sleepGoals = computed(() => {
    const valid = window7.value.filter((item) => item.score > 0)
    const total = valid.length
    const percent = (hit: number) => (total ? Math.round((hit * 100) / total) : 0)
    const durationHit = valid.filter((item) => item.hours >= 7).length
    const deepHit = valid.filter((item) => (item.deepRate || 0) >= 20).length
    const bedHit = valid.filter((item) => item.bedTime && clockMinutes(item.bedTime) <= 23 * 60 + 30).length
    return [
        { name: '时长 ≥ 7 小时', hit: durationHit, total, percent: percent(durationHit), hint: '整晚睡眠达到 7 小时' },
        { name: '深睡 ≥ 20%', hit: deepHit, total, percent: percent(deepHit), hint: '深睡处于理想区间' },
        { name: '23:30 前入睡', hit: bedHit, total, percent: percent(bedHit), hint: '稳定就寝有助节律' }
    ]
})

const trendPoints = computed(() => {
    if (!currentDate.value) return []
    const items = nights.value
    const width = 640
    const height = 150
    const padX = 18
    const padTop = 20
    const innerW = width - padX * 2
    const innerH = 120 - padTop
    const scores = items.filter((item) => item.score > 0).map((item) => item.score)
    const min = scores.length ? Math.max(0, Math.min(...scores) - 6) : 0
    const max = scores.length ? Math.min(100, Math.max(...scores) + 6) : 100
    const span = Math.max(1, max - min)
    return items.map((item, index) => {
        const date = parseDate(item.date)
        return {
            date: item.date,
            score: item.score,
            has: item.score > 0,
            x: Math.round(padX + (innerW * index) / Math.max(1, items.length - 1)),
            y: Math.round(padTop + innerH - (item.score ? ((item.score - min) / span) * innerH : 0)),
            label: `${date.getMonth() + 1}/${date.getDate()}`
        }
    })
})

const trendLine = computed(() => {
    const points = trendPoints.value.filter((point) => point.has)
    return points.map((point, index) => `${index === 0 ? 'M' : 'L'}${point.x},${point.y}`).join(' ')
})

const trendArea = computed(() => {
    const points = trendPoints.value.filter((point) => point.has)
    if (!points.length) return ''
    return `${trendLine.value} L${points[points.length - 1].x},120 L${points[0].x},120 Z`
})

const trendSummary = computed(() => {
    const valid = window7.value.filter((item) => item.score > 0)
    return {
        best: valid.length ? Math.max(...valid.map((item) => item.score)) : 0,
        worst: valid.length ? Math.min(...valid.map((item) => item.score)) : 0
    }
})

const latestDate = computed(() =>
    allRecords.value
        .filter((item) => item.score > 0 && item.date <= todayString())
        .map((item) => item.date)
        .sort()
        .pop() || ''
)

const monthStats = computed(() => {
    if (!currentDate.value) return { count: 0, avgScore: 0, streak: 0, best: null as any }
    const end = parseDate(currentDate.value)
    const start = addDays(end, -29)
    const list = allRecords.value.filter((item) => {
        const date = parseDate(item.date)
        return item.score > 0 && date >= start && date <= end
    })
    const best = list.slice().sort((a, b) => b.score - a.score)[0] || null
    const dates = new Set(allRecords.value.filter((item) => item.score > 0).map((item) => item.date))
    let cursor = parseDate(currentDate.value)
    let streak = 0
    while (dates.has(formatDate(cursor))) {
        streak += 1
        cursor = addDays(cursor, -1)
    }
    return {
        count: list.length,
        avgScore: list.length ? Math.round(list.reduce((sum, item) => sum + item.score, 0) / list.length) : 0,
        streak,
        best: best ? { label: shortDate(best.date), score: best.score } : null
    }
})

function toClockMinute(value: string) {
    const [hour, minute] = value.split(':').map(Number)
    return hour * 60 + minute
}

const cycleInfo = computed(() => {
    if (!record.value) return null
    const total = record.value.totalMinutes || 0
    const cycles = total / 90
    const complete = Math.min(5, Math.floor(cycles))
    const partialMinutes = Math.round(total - complete * 90)
    const partialPct = Math.min(100, Math.round((partialMinutes / 90) * 100))
    const idealWake = ((toClockMinute(record.value.bedTime) + (complete + 1) * 90) % 1440 + 1440) % 1440
    return {
        cycles: cycles.toFixed(1),
        complete,
        partialMinutes,
        partialPct,
        idealWake: formatClock(idealWake)
    }
})

const efficiencyTrend = computed(() =>
    nights.value.map((item) => {
        const full: any = allRecords.value.find((row) => row.date === item.date)
        const eff = full ? efficiencyOf(full) : 0
        const date = parseDate(item.date)
        return {
            date: item.date,
            label: '日一二三四五六'[date.getDay()],
            eff,
            height: eff ? Math.max(10, Math.min(100, ((eff - 70) / 30) * 100)) : 0
        }
    })
)

const efficiencyBest = computed(() => Math.max(0, ...efficiencyTrend.value.map((item) => item.eff)))

const averageWake = computed(() => {
    const list = window7.value.filter((item) => item.score > 0 && item.wakeTime)
    if (!list.length) return record.value?.wakeTime || '07:00'
    const total = list.reduce((sum, item) => sum + toClockMinute(item.wakeTime), 0) / list.length
    return formatClock(Math.round(total / 5) * 5)
})

const bedtimePlan = computed(() => {
    const wake = averageWake.value
    const latency = record.value?.latencyMinutes || 20
    const cycles = 5
    const totalCycle = cycles * 90
    const bed = (((toClockMinute(wake) - totalCycle - latency) % 1440) + 1440) % 1440
    return {
        wake,
        latency,
        cycles,
        hours: (totalCycle / 60).toFixed(1),
        bed: formatClock(bed),
        bedMinutes: bed,
        hint: `按近 7 晚平均起床 ${wake} 与入睡耗时 ${latency} 分钟推算，完成 ${cycles} 个完整周期。`
    }
})

const countdown = computed(() => {
    const now = new Date(nowTick.value)
    const nowMinute = now.getHours() * 60 + now.getMinutes()
    const bed = bedtimePlan.value.bedMinutes
    let diff = 0
    let passed = false
    if (nowMinute <= bed) {
        diff = bed - nowMinute
    } else if (nowMinute < 6 * 60 || (nowMinute >= 18 * 60 && nowMinute - bed <= 90)) {
        passed = true
    } else {
        diff = 1440 - nowMinute + bed
    }
    return { passed, hours: Math.floor(diff / 60), minutes: diff % 60 }
})

const expertText = computed(() => {
    if (!record.value) return '先补录一晚数据，我就能给出更具体的建议。'
    const deepRate = record.value.deepRate || 0
    const latency = record.value.latencyMinutes || 0
    const wake = record.value.wakeCount || 0
    if (deepRate < 20) {
        return '深睡占比偏低时，优先固定起床时间，比强行早睡更有效。连续 5 晚固定起床，再回来看深睡变化。'
    }
    if (latency > 30) {
        return '入睡超过 30 分钟，建议睡前 30 分钟做 3 组 4-7-8 呼吸，并把屏幕亮度调到最低。'
    }
    if (wake >= 2) {
        return '夜醒偏多，先排查卧室温度与噪声，再考虑睡前减少饮水，通常比补充剂更直接。'
    }
    return '昨晚睡眠结构稳定，接下来两周的重点是保持固定起床时间，让深睡比例继续积累。'
})

async function toggleRitual(key: string) {
    if (ritualSaving.value) return
    ritualSaving.value = key
    try {
        rituals.value = await workspaceApi.toggleRitual(key)
        toast.success('睡前仪式已更新')
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        ritualSaving.value = ''
    }
}

function nightBarColor(item: any) {
    if (!item.score) return '#E5E5EA'
    if (item.score >= 85) return '#3C3A8F'
    if (item.score >= 75) return '#7A78E8'
    if (item.score >= 60) return '#B9B8F5'
    return '#E5E5EA'
}

const tips = computed(() => {
    const list = daily.value?.tips || []
    const titles = ['调整卧室环境', '提前 20 分钟上床', '睡前舒缓音频']
    const fallback = ['2 次夜醒均发生在体感偏热之后', '入睡耗时偏长，建议 23:00 前熄灯', '白噪音有助于缩短入睡潜伏期']
    return titles.map((title, index) => ({ title, desc: list[index] || fallback[index] }))
})

function shift(delta: number) {
    const date = addDays(parseDate(currentDate.value), delta)
    const next = formatDate(date)
    if (next > todayString()) {
        toast.info('已经是最新的一天了')
        return
    }
    selectDate(next)
}

function goLatest() {
    selectDate(latestDate.value || todayString())
}

function selectDate(date: string) {
    currentDate.value = date
    router.replace({ path: '/sleep/daily', query: { date } })
    load()
}

function editRecord() {
    recordOpen.value = true
}

function exportPdf() {
    toast.info('已打开打印窗口，可选择「另存为 PDF」')
    window.setTimeout(() => window.print(), 200)
}

const shareText = computed(() => {
    if (!record.value) return ''
    return [
        `【夜栖睡眠日报】${dateLabel.value.full}`,
        `睡眠评分：${record.value.score} 分（${record.value.scoreLevel}）`,
        `睡眠时长：${record.value.durationLabel} · 深睡 ${duration(record.value.deepMinutes)}`,
        `入睡 ${record.value.bedTime} · 起床 ${record.value.wakeTime} · 夜醒 ${record.value.wakeCount ?? 0} 次`,
        `${headline.value}。${coverSub.value}`
    ].join('\n')
})

async function copyShare() {
    try {
        await navigator.clipboard.writeText(shareText.value)
        toast.success('日报文案已复制')
    } catch (error) {
        toast.error('复制失败，请手动选择文本')
    }
}

async function load() {
    try {
        const [detail, records, myPlan, soundList, ritualData, articleList] = await Promise.all([
            sleepApi.daily(currentDate.value),
            sleepApi.records(),
            planApi.mine(),
            contentApi.sounds({ sort: '热点', category: '全部' }),
            workspaceApi.rituals().catch(() => null),
            contentApi.articles().catch(() => [])
        ])
        daily.value = detail
        allRecords.value = records || []
        plan.value = myPlan
        sounds.value = (soundList || []).slice(0, 2)
        rituals.value = ritualData || { items: [], doneCount: 0, total: 0, progress: 0 }
        articles.value = (Array.isArray(articleList) ? articleList : []).slice(0, 2)
    } catch (error: any) {
        toast.error(error.message)
    }
}

onMounted(async () => {
    const queryDate = route.query.date as string
    if (queryDate) {
        currentDate.value = queryDate
    } else {
        const records = await sleepApi.records().catch(() => [])
        allRecords.value = records || []
        currentDate.value = latestDate.value || todayString()
    }
    load()
    nowTimer = window.setInterval(() => {
        nowTick.value = Date.now()
    }, 60000)
})

onUnmounted(() => {
    if (nowTimer) window.clearInterval(nowTimer)
})

watch(
    () => route.query.date,
    (value) => {
        if (value && value !== currentDate.value) {
            currentDate.value = String(value)
            load()
        }
    }
)
</script>

<style scoped>
.date-switch {
    display: flex;
    align-items: center;
    gap: 12px;
}

.arrow-btn {
    width: 32px;
    height: 32px;
    border-radius: 9px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    justify-content: center;
}

.arrow-btn:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.date-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.date-text strong {
    font-size: 20px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.week {
    color: var(--muted);
    font-size: 14px;
}

.today-badge {
    height: 20px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
}

.source {
    color: var(--muted-2);
    font-size: 11px;
}

.today-btn {
    height: 32px;
    padding: 0 12px;
    border-radius: 9px;
    background: var(--fill);
    font-size: 12px;
}

/* ---------- 封面 ---------- */
.report-cover {
    position: relative;
    overflow: hidden;
    margin-bottom: 20px;
    padding: 28px 30px 18px;
    border-radius: 22px;
    color: var(--hero-text);
    background: linear-gradient(120deg, var(--hero-from), var(--hero-mid) 55%, var(--hero-to));
    box-shadow: 0 18px 44px rgba(23, 20, 47, 0.28);
}

.cover-glow {
    position: absolute;
    border-radius: 999px;
    filter: blur(10px);
    pointer-events: none;
}

.glow-a {
    width: 320px;
    height: 320px;
    top: -160px;
    right: 80px;
    background: radial-gradient(circle, rgba(123, 121, 242, 0.55), transparent 70%);
}

.glow-b {
    width: 260px;
    height: 260px;
    bottom: -170px;
    left: -60px;
    background: radial-gradient(circle, rgba(165, 163, 245, 0.32), transparent 70%);
}

.cover-stars {
    position: absolute;
    inset: 0;
    background-image: radial-gradient(rgba(255, 255, 255, 0.5) 1px, transparent 1px);
    background-size: 46px 46px;
    opacity: 0.14;
    pointer-events: none;
}

.cover-body {
    position: relative;
    display: flex;
    align-items: center;
    gap: 28px;
}

.cover-main {
    flex: 1;
    min-width: 0;
}

.cover-eyebrow {
    display: flex;
    align-items: center;
    gap: 8px;
    max-width: 100%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-size: 11px;
    letter-spacing: 0.1em;
    color: var(--hero-muted);
    text-transform: uppercase;
}

.cover-eyebrow .dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: #8f8cf6;
    box-shadow: 0 0 12px rgba(143, 140, 246, 0.9);
}

.cover-title {
    margin-top: 12px;
    font-size: 28px;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.cover-title .accent {
    color: #b9b8f5;
}

.cover-sub {
    margin-top: 8px;
    max-width: 560px;
    color: var(--hero-muted);
    font-size: 13px;
    line-height: 1.7;
}

.cover-metrics {
    display: flex;
    flex-wrap: wrap;
    gap: 16px 32px;
    margin-top: 22px;
}

.cover-metric {
    display: flex;
    flex: 0 0 auto;
    flex-direction: column;
    gap: 3px;
}

.cover-metric span {
    font-size: 11px;
    color: var(--hero-muted);
    white-space: nowrap;
}

.cover-metric b {
    font-size: 18px;
    font-weight: 600;
    white-space: nowrap;
}

.cover-score {
    position: relative;
    width: 150px;
    height: 150px;
    flex-shrink: 0;
}

.cover-ring {
    width: 150px;
    height: 150px;
}

.ring-track {
    fill: none;
    stroke: rgba(255, 255, 255, 0.13);
    stroke-width: 8;
}

.ring-value {
    fill: none;
    stroke: url(#coverRingGrad);
    stroke-width: 8;
    stroke-linecap: round;
    transition: stroke-dashoffset 0.8s ease;
}

.cover-ring-center {
    position: absolute;
    inset: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;
}

.cover-ring-center b {
    font-size: 40px;
    font-weight: 600;
    line-height: 1;
    letter-spacing: -0.03em;
}

.cover-ring-center span {
    font-size: 11px;
    color: var(--hero-muted);
}

.cover-ring-center em {
    margin-top: 4px;
    padding: 1px 8px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.12);
    color: #d8d7ff;
    font-size: 10px;
    font-style: normal;
}

.cover-foot {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 20px;
    padding-top: 14px;
    border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.cover-foot-note {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--hero-muted);
    font-size: 11px;
}

.cover-share {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    height: 30px;
    padding: 0 14px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid rgba(255, 255, 255, 0.16);
    color: #f7f6ff;
    font-size: 12px;
    transition: background 0.15s;
}

.cover-share:hover {
    background: rgba(255, 255, 255, 0.18);
}

.cover-empty .cover-main {
    padding: 22px 0 30px;
}

.cover-empty .btn {
    margin-top: 20px;
}

/* ---------- 布局 ---------- */
.report-grid {
    display: grid;
    grid-template-columns: 212px minmax(0, 1fr) 292px;
    gap: 20px;
    align-items: flex-start;
}

.rail,
.main-col,
.side-col {
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.rail-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 10px;
}

.rail-sub {
    color: var(--muted-2);
    font-size: 10px;
}

.card-caption {
    color: var(--muted);
    font-size: 13px;
    font-weight: 600;
}

.block-icon {
    width: 26px;
    height: 26px;
    border-radius: 8px;
    background: var(--brand-soft);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.block-icon.warm {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.block-icon.sun {
    background: rgba(255, 149, 0, 0.12);
    color: #c27400;
}

/* ---------- 最近夜晚 ---------- */
.nights-card,
.heat-card {
    padding: 16px 12px;
    border-radius: 18px;
}

.nights-card {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.night-item {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 9px 8px;
    border-radius: 10px;
    text-align: left;
}

.night-item:hover {
    background: var(--fill-2);
}

.night-item.active {
    background: var(--brand-soft);
}

.night-bar {
    width: 3px;
    height: 30px;
    border-radius: 999px;
}

.night-text {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
}

.night-date {
    font-size: 12px;
}

.night-date.active {
    color: var(--brand);
    font-weight: 600;
}

.night-meta {
    font-size: 10px;
    color: var(--muted);
}

.night-item.active .night-meta {
    color: var(--brand);
}

/* ---------- 热力图 ---------- */
.heat-grid {
    display: grid;
    grid-template-columns: repeat(7, 1fr);
    gap: 4px;
    max-width: 196px;
}

.heat-cell {
    aspect-ratio: 1;
    border-radius: 4px;
    background: var(--fill);
    display: block;
    transition: transform 0.12s;
}

.heat-cell.lv1 {
    background: #d9d8fa;
}

.heat-cell.lv2 {
    background: #b3b1f3;
}

.heat-cell.lv3 {
    background: #8583ec;
}

.heat-cell.lv4 {
    background: #5e5ce6;
}

.heat-cell.empty {
    background: var(--fill);
}

.heat-cell.future {
    background: transparent;
    border: 1px dashed var(--line);
}

.heat-grid .heat-cell:not(.future) {
    cursor: pointer;
}

.heat-grid .heat-cell:not(.future):hover {
    transform: scale(1.12);
}

.heat-cell.active {
    outline: 2px solid var(--ink);
    outline-offset: 1px;
}

.heat-legend {
    display: flex;
    align-items: center;
    gap: 4px;
    margin-top: 10px;
    color: var(--muted-2);
    font-size: 10px;
}

.heat-legend .heat-cell {
    width: 10px;
    height: 10px;
    aspect-ratio: auto;
    cursor: default;
}

/* ---------- 左侧补充卡片 ---------- */
.weekly-card,
.rhythm-card,
.month-card {
    padding: 16px;
    border-radius: 18px;
}

.mini-stats {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
    margin-top: 12px;
}

.mini-stats > div {
    display: flex;
    flex-direction: column;
    gap: 2px;
    padding: 10px;
    border-radius: 10px;
    background: var(--fill-2);
}

.mini-stats span {
    color: var(--muted);
    font-size: 10px;
}

.mini-stats b {
    font-size: 16px;
    font-weight: 600;
}

.mini-stats em {
    margin-left: 1px;
    color: var(--muted);
    font-size: 10px;
    font-style: normal;
    font-weight: 400;
}

.best-night {
    width: 100%;
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 2px 6px;
    margin-top: 10px;
    padding: 9px 10px;
    border-radius: 10px;
    background: var(--brand-soft);
    text-align: left;
}

.best-night:hover {
    background: var(--brand-soft-2);
}

.best-label {
    flex: 0 0 100%;
    color: var(--brand);
    font-size: 10px;
}

.best-main {
    flex: 1;
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
    white-space: nowrap;
}

.rhythm-tag {
    padding: 2px 8px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    font-weight: 600;
}

.rhythm-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8px 0;
    border-bottom: 1px solid var(--line-2);
    font-size: 11px;
}

.rhythm-row span {
    color: var(--muted);
}

.rhythm-row b {
    font-size: 12px;
    font-weight: 600;
}

.rhythm-foot {
    display: flex;
    flex-direction: column;
    gap: 6px;
    margin-top: 10px;
}

.rhythm-foot > span {
    color: var(--muted);
    font-size: 10px;
}

.rhythm-track {
    height: 5px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.rhythm-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #8583ec, #5e5ce6);
}

.month-grid {
    display: flex;
    gap: 8px;
    margin-top: 12px;
}

.month-grid > div {
    flex: 1;
    padding: 10px 4px;
    border-radius: 10px;
    background: var(--fill-2);
    text-align: center;
}

.month-grid b {
    display: block;
    font-size: 18px;
    font-weight: 600;
}

.month-grid span {
    color: var(--muted);
    font-size: 10px;
}

.month-note {
    margin-top: 10px;
    color: var(--muted);
    font-size: 10px;
}

.efficiency-card {
    padding: 16px;
    border-radius: 18px;
}

.eff-bars {
    display: flex;
    align-items: flex-end;
    gap: 6px;
    height: 84px;
    margin-top: 14px;
}

.eff-col {
    flex: 1;
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
    gap: 5px;
}

.eff-bar {
    width: 100%;
    max-width: 16px;
    height: 58px;
    border-radius: 4px;
    background: var(--fill);
    display: flex;
    align-items: flex-end;
    overflow: hidden;
}

.eff-bar i {
    display: block;
    width: 100%;
    border-radius: 4px;
    background: linear-gradient(180deg, #8583ec, #5e5ce6);
}

.eff-col em {
    color: var(--muted-2);
    font-size: 9px;
    font-style: normal;
}

.eff-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 10px;
    padding-top: 10px;
    border-top: 1px solid var(--line-2);
    color: var(--muted);
    font-size: 10px;
}

.goal-card {
    padding: 16px;
    border-radius: 18px;
}

.goal-list {
    display: flex;
    flex-direction: column;
    gap: 14px;
    margin-top: 14px;
}

.goal-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 11px;
}

.goal-top span {
    color: var(--muted);
}

.goal-top b {
    color: var(--ink);
    font-weight: 600;
}

.goal-track {
    height: 5px;
    margin-top: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.goal-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #8583ec, #5e5ce6);
}

.goal-row em {
    display: block;
    margin-top: 5px;
    color: var(--muted-2);
    font-size: 9px;
    font-style: normal;
}

.trend-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.trend-chart {
    margin-top: 8px;
}

.trend-svg {
    width: 100%;
    height: auto;
    display: block;
}

.trend-axis {
    stroke: var(--line);
    stroke-width: 1;
    stroke-dasharray: 4 4;
}

.trend-line {
    fill: none;
    stroke: #7a78e8;
    stroke-width: 2.5;
    stroke-linecap: round;
    stroke-linejoin: round;
}

.trend-dot {
    fill: var(--card);
    stroke: #5e5ce6;
    stroke-width: 2.5;
}

.trend-value {
    fill: var(--ink-2);
    font-size: 10px;
    font-weight: 600;
}

.trend-label {
    fill: var(--muted-2);
    font-size: 9px;
}

.trend-foot {
    display: flex;
    gap: 24px;
    margin-top: 6px;
    padding-top: 12px;
    border-top: 1px solid var(--line-2);
    color: var(--muted);
    font-size: 11px;
}

.trend-foot b {
    margin: 0 2px;
    color: var(--ink);
    font-size: 13px;
    font-weight: 600;
}

/* ---------- 评分构成 ---------- */
.breakdown-card,
.kpi-card,
.stage-card,
.insight-card,
.morning-card,
.detail-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.breakdown-total {
    color: var(--muted-2);
    font-size: 10px;
}

.breakdown-list {
    display: flex;
    flex-direction: column;
    gap: 14px;
    margin-top: 18px;
}

.breakdown-row {
    display: flex;
    align-items: center;
    gap: 14px;
}

.breakdown-label {
    width: 168px;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.breakdown-label span {
    font-size: 12px;
    font-weight: 600;
}

.breakdown-label em {
    color: var(--muted-2);
    font-size: 10px;
    font-style: normal;
}

.breakdown-track {
    flex: 1;
    height: 8px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.breakdown-fill {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #8583ec, #5e5ce6);
    transition: width 0.6s ease;
}

.breakdown-score {
    width: 52px;
    text-align: right;
    font-size: 13px;
    font-weight: 600;
}

.breakdown-score i {
    color: var(--muted-2);
    font-size: 10px;
    font-style: normal;
    font-weight: 400;
}

.delta-tag {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--warn-deep);
    font-size: 11px;
}

.delta-tag.good {
    color: var(--success-deep);
}

/* ---------- 指标宫格 ---------- */
.kpi-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 14px;
    margin-top: 16px;
}

.kpi-item {
    display: flex;
    flex-direction: column;
    gap: 3px;
    padding: 12px 14px;
    border-radius: 12px;
    background: var(--fill-2);
}

.kpi-label {
    color: var(--muted);
    font-size: 11px;
}

.kpi-item strong {
    font-size: 19px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.kpi-item strong em {
    font-size: 12px;
    font-style: normal;
    font-weight: 400;
    color: var(--muted);
}

.kpi-sub {
    font-size: 10px;
    line-height: 1.5;
}

.kpi-sub.good {
    color: var(--success-deep);
}

.kpi-sub.warn {
    color: var(--warn-deep);
}

.kpi-sub.muted {
    color: var(--muted-2);
}

/* ---------- 睡眠阶段 ---------- */
.stage-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
    margin-top: 16px;
}

.stage-item {
    display: flex;
    flex-direction: column;
    gap: 2px;
    padding: 12px 14px;
    border-radius: 12px;
    background: var(--fill-2);
}

.stage-name {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.stage-name i {
    width: 7px;
    height: 7px;
    border-radius: 999px;
}

.stage-item strong {
    font-size: 17px;
    font-weight: 600;
}

.stage-pct {
    color: var(--ink-2);
    font-size: 11px;
}

.stage-ideal {
    font-size: 10px;
}

.stage-ideal.good {
    color: var(--success-deep);
}

.stage-ideal.warn {
    color: var(--warn-deep);
}

.timeline-wrap {
    padding-top: 18px;
}

.cycle-area {
    margin-top: 18px;
    padding-top: 16px;
    border-top: 1px solid var(--line-2);
}

.cycle-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.cycle-blocks {
    display: flex;
    gap: 6px;
    margin-top: 12px;
}

.cycle-block {
    flex: 1;
    height: 10px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.cycle-block i {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #8583ec, #5e5ce6);
}

.cycle-block.full i {
    background: linear-gradient(90deg, #5e5ce6, #3c3a8f);
}

.cycle-note {
    margin-top: 10px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

/* ---------- 洞察 ---------- */
.insight-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
    margin-top: 16px;
}

.insight-item {
    display: flex;
    gap: 10px;
    padding: 14px;
    border-radius: 12px;
    background: var(--fill-2);
    border-left: 3px solid var(--line);
}

.insight-item.good {
    border-left-color: var(--success);
}

.insight-item.warn {
    border-left-color: var(--warn);
}

.insight-item.neutral {
    border-left-color: var(--brand);
}

.insight-icon {
    width: 26px;
    height: 26px;
    border-radius: 8px;
    background: var(--card);
    color: var(--muted);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.insight-item.good .insight-icon {
    color: var(--success-deep);
}

.insight-item.warn .insight-icon {
    color: var(--warn-deep);
}

.insight-item.neutral .insight-icon {
    color: var(--brand);
}

.insight-text {
    display: flex;
    flex-direction: column;
    gap: 3px;
    min-width: 0;
}

.insight-text strong {
    font-size: 12px;
    font-weight: 600;
}

.insight-text p {
    color: var(--muted);
    font-size: 11px;
    line-height: 1.65;
}

/* ---------- 晨间状态 ---------- */
.morning-body {
    display: flex;
    gap: 32px;
    margin-top: 16px;
}

.morning-meter {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.meter-label {
    color: var(--muted);
    font-size: 11px;
}

.meter-bar {
    display: flex;
    gap: 6px;
}

.meter-bar i {
    flex: 1;
    height: 8px;
    border-radius: 999px;
    background: var(--fill);
}

.meter-bar i.on {
    background: #ffb340;
}

.meter-bar.mood i.on {
    background: #7a78e8;
}

.morning-note {
    margin-top: 14px;
    padding: 10px 12px;
    border-radius: 10px;
    background: var(--fill-2);
    color: var(--ink-2);
    font-size: 12px;
    line-height: 1.6;
}

/* ---------- 明细表 ---------- */
.detail-head,
.detail-row {
    display: flex;
    align-items: center;
    padding: 0 12px;
}

.detail-head {
    margin-top: 14px;
    height: 32px;
    border-radius: 8px;
    background: var(--fill-2);
    color: var(--muted);
    font-size: 11px;
    font-weight: 600;
}

.detail-row {
    height: 40px;
    border-bottom: 1px solid var(--line-2);
    font-size: 12px;
}

.detail-row:last-child {
    border-bottom: none;
}

.col-name {
    width: 150px;
}

.col-value {
    width: 120px;
}

.col-eval {
    flex: 1;
}

.faded {
    color: var(--muted-2);
}

/* ---------- 侧栏 ---------- */
.tip-card,
.audio-card,
.debt-card,
.ritual-card,
.knowledge-card {
    padding: 20px;
    border-radius: 18px;
}

.ritual-progress {
    height: 5px;
    margin: 12px 0 4px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.ritual-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
    transition: width 0.3s ease;
}

.ritual-item {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 9px 0;
    border-bottom: 1px solid var(--line-2);
    text-align: left;
}

.ritual-item:last-of-type {
    border-bottom: none;
}

.ritual-item:disabled {
    opacity: 0.5;
}

.ritual-check {
    width: 20px;
    height: 20px;
    border-radius: 999px;
    border: 1px solid var(--line);
    color: var(--muted-2);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.ritual-item.done .ritual-check {
    border-color: transparent;
    background: var(--success-soft);
    color: var(--success-deep);
}

.ritual-title {
    flex: 1;
    font-size: 12px;
}

.ritual-item.done .ritual-title {
    color: var(--muted);
    text-decoration: line-through;
}

.ritual-hint {
    margin-top: 10px;
    color: var(--muted-2);
    font-size: 10px;
    line-height: 1.6;
}

.knowledge-item {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 10px;
    padding-top: 14px;
    text-align: left;
}

.knowledge-cover {
    width: 42px;
    height: 42px;
    border-radius: 9px;
    color: rgba(255, 255, 255, 0.92);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.knowledge-text {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}

.knowledge-text strong {
    font-size: 12px;
    font-weight: 600;
    line-height: 1.4;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.knowledge-text span {
    color: var(--muted);
    font-size: 10px;
}

.tip-item {
    display: flex;
    gap: 10px;
    padding-top: 14px;
}

.tip-index {
    width: 20px;
    height: 20px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    margin-top: 1px;
}

.tip-text {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.tip-text strong {
    font-size: 12px;
    font-weight: 600;
}

.tip-text span {
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.debt-value {
    display: flex;
    align-items: baseline;
    gap: 4px;
    margin-top: 14px;
}

.debt-value b {
    font-size: 30px;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.debt-value em {
    color: var(--muted);
    font-size: 12px;
    font-style: normal;
}

.debt-track {
    margin-top: 10px;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.debt-track span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #ffb340, #ff9500);
}

.debt-hint {
    margin-top: 10px;
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.audio-item {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 12px;
    padding-top: 14px;
    text-align: left;
}

.audio-cover {
    width: 40px;
    height: 40px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
}

.audio-info {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 1px;
    min-width: 0;
}

.audio-title {
    font-size: 12px;
    font-weight: 600;
}

.audio-sub {
    font-size: 10px;
    color: var(--muted);
}

.night-plan {
    padding: 20px;
    border-radius: 20px;
    color: var(--hero-text);
    background: linear-gradient(145deg, var(--hero-from), var(--hero-mid) 60%, var(--hero-to));
    box-shadow: 0 12px 28px rgba(23, 20, 47, 0.24);
}

.np-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.np-tag {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: #d8d7ff;
    font-size: 11px;
    font-weight: 600;
}

.np-cycles {
    color: var(--hero-muted);
    font-size: 10px;
}

.np-countdown {
    display: flex;
    flex-direction: column;
    gap: 2px;
    margin-top: 16px;
}

.np-countdown > span {
    color: var(--hero-muted);
    font-size: 10px;
}

.np-countdown b {
    font-size: 28px;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.np-countdown b em {
    margin: 0 2px;
    color: var(--hero-muted);
    font-size: 11px;
    font-style: normal;
    font-weight: 400;
}

.np-countdown.passed {
    color: #b9b8f5;
    font-size: 20px;
    font-weight: 600;
}

.np-rows {
    display: flex;
    gap: 16px;
    margin-top: 16px;
    padding-top: 14px;
    border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.np-rows > div {
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.np-rows span {
    color: var(--hero-muted);
    font-size: 10px;
}

.np-rows b {
    font-size: 14px;
    font-weight: 600;
}

.np-hint {
    margin-top: 12px;
    color: var(--hero-muted);
    font-size: 10px;
    line-height: 1.6;
}

.np-btn {
    width: 100%;
    height: 34px;
    margin-top: 14px;
    border-radius: 10px;
    background: rgba(255, 255, 255, 0.12);
    border: 1px solid rgba(255, 255, 255, 0.16);
    color: #f7f6ff;
    font-size: 12px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
}

.np-btn:hover {
    background: rgba(255, 255, 255, 0.2);
}

.expert-card {
    padding: 20px;
    border-radius: 18px;
}

.expert-head {
    display: flex;
    align-items: center;
    gap: 10px;
}

.expert-avatar {
    width: 34px;
    height: 34px;
    border-radius: 999px;
    background: linear-gradient(135deg, #3c3a8f, #7a78e8);
    color: #fff;
    font-size: 13px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.expert-meta {
    display: flex;
    flex-direction: column;
    gap: 1px;
}

.expert-meta strong {
    font-size: 12px;
    font-weight: 600;
}

.expert-meta em {
    color: var(--muted-2);
    font-size: 10px;
    font-style: normal;
}

.expert-quote {
    margin-top: 12px;
    color: var(--ink-2);
    font-size: 11px;
    line-height: 1.7;
}

.expert-card .link {
    margin-top: 12px;
}

.plan-box {
    padding: 20px;
    border-radius: 18px;
    background: #0b0b10;
    color: #fff;
}

.box-tag {
    color: #a5a3f5;
    font-size: 10px;
}

.plan-box h4 {
    margin-top: 8px;
    font-size: 15px;
    font-weight: 600;
}

.plan-box p {
    margin-top: 4px;
    color: var(--muted);
    font-size: 11px;
}

.box-progress {
    margin-top: 12px;
    height: 4px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.12);
    overflow: hidden;
}

.box-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.box-btn {
    margin-top: 14px;
    width: 100%;
    height: 32px;
    border-radius: 9px;
    background: var(--brand);
    color: #fff;
    font-size: 12px;
    font-weight: 600;
}

.empty-card {
    min-height: 360px;
    padding: 48px 40px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    text-align: center;
}

.empty-orb {
    width: 52px;
    height: 52px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.empty-card h3 {
    margin-top: 16px;
    color: var(--ink);
    font-size: 17px;
    font-weight: 600;
}

.empty-card p {
    max-width: 380px;
    margin-top: 8px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.7;
}

.empty-actions {
    display: flex;
    gap: 10px;
    margin-top: 20px;
}

.empty-tips {
    width: 100%;
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 12px 24px;
    margin-top: 28px;
    padding-top: 20px;
    border-top: 1px solid var(--line-2);
}

.empty-tips > div {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.empty-tips svg {
    color: var(--brand);
}

/* ---------- 分享弹窗 ---------- */
.share-mask {
    position: fixed;
    inset: 0;
    z-index: 60;
    background: rgba(11, 11, 16, 0.5);
    backdrop-filter: blur(4px);
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 24px;
}

.share-panel {
    width: 460px;
    max-width: 100%;
    max-height: calc(100vh - 48px);
    overflow: auto;
    padding: 22px;
    border-radius: 20px;
    background: var(--card);
    box-shadow: var(--shadow-float);
}

.share-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    margin-bottom: 16px;
}

.share-head h3 {
    font-size: 16px;
    font-weight: 600;
}

.share-head p {
    margin-top: 4px;
    color: var(--muted);
    font-size: 11px;
}

.share-close {
    width: 28px;
    height: 28px;
    border-radius: 8px;
    color: var(--muted);
    display: flex;
    align-items: center;
    justify-content: center;
}

.share-close:hover {
    background: var(--fill);
}

.poster {
    padding: 22px;
    border-radius: 18px;
    color: var(--hero-text);
    background: linear-gradient(150deg, var(--hero-from), var(--hero-mid) 60%, var(--hero-to));
    position: relative;
    overflow: hidden;
}

.poster::after {
    content: '';
    position: absolute;
    width: 200px;
    height: 200px;
    right: -60px;
    top: -80px;
    border-radius: 999px;
    background: radial-gradient(circle, rgba(123, 121, 242, 0.5), transparent 70%);
}

.poster-top {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 10px;
    color: var(--hero-muted);
}

.poster-brand {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    letter-spacing: 0.06em;
}

.poster-brand i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: #b9b8f5;
}

.poster-score {
    position: relative;
    display: flex;
    align-items: baseline;
    gap: 8px;
    margin-top: 24px;
}

.poster-score b {
    font-size: 56px;
    font-weight: 600;
    line-height: 1;
    letter-spacing: -0.04em;
}

.poster-score span {
    color: var(--hero-muted);
    font-size: 12px;
}

.poster-headline {
    position: relative;
    margin-top: 10px;
    font-size: 18px;
    font-weight: 600;
}

.poster-stats {
    position: relative;
    display: flex;
    gap: 26px;
    margin-top: 22px;
    padding-top: 16px;
    border-top: 1px solid rgba(255, 255, 255, 0.12);
}

.poster-stats div {
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.poster-stats span {
    color: var(--hero-muted);
    font-size: 10px;
}

.poster-stats b {
    font-size: 15px;
    font-weight: 600;
}

.poster-foot {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-top: 20px;
    color: var(--hero-muted);
    font-size: 10px;
    line-height: 1.6;
}

.share-actions {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    margin-top: 16px;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1320px) {
    .report-grid {
        grid-template-columns: 196px minmax(0, 1fr) 264px;
    }

    .kpi-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 1120px) {
    .report-grid {
        grid-template-columns: minmax(0, 1fr);
    }

    .rail {
        order: 2;
        display: grid;
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .side-col {
        order: 3;
        display: grid;
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 820px) {
    .report-cover {
        padding: 22px 20px 14px;
    }

    .cover-body {
        flex-direction: column-reverse;
        align-items: flex-start;
        gap: 18px;
    }

    .cover-score {
        align-self: center;
    }

    .cover-title {
        font-size: 24px;
    }

    .cover-metrics {
        flex-wrap: wrap;
        gap: 20px 28px;
    }

    .cover-foot {
        flex-direction: column;
        align-items: flex-start;
        gap: 10px;
    }

    .rail,
    .side-col {
        grid-template-columns: minmax(0, 1fr);
    }

    .kpi-grid,
    .stage-grid,
    .insight-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .breakdown-row {
        flex-wrap: wrap;
    }

    .breakdown-label {
        width: 100%;
    }

    .morning-body {
        flex-direction: column;
        gap: 16px;
    }

    .col-name {
        width: 110px;
    }

    .col-value {
        width: 90px;
    }
}
</style>
