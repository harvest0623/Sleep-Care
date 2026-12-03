<template>
    <div class="page workbench" :class="{ 'layout-editing': layoutEditing }">
        <section v-if="data" class="hero">
            <span class="hero-stars" aria-hidden="true"></span>
            <span class="hero-glow glow-a" aria-hidden="true"></span>
            <span class="hero-glow glow-b" aria-hidden="true"></span>
            <div class="hero-inner">
                <div class="hero-main">
                    <div class="hero-eyebrow">
                        <span class="hero-date"><i></i>{{ data.dateLabel }}</span>
                        <span class="hero-line"></span>
                        <span>{{ data.sleepTag }}</span>
                    </div>
                    <h1 class="hero-title">{{ greeting }}，{{ nickname }}<span class="hero-accent">。</span></h1>
                    <p class="hero-sub">{{ heroSub }}</p>
                    <div class="hero-actions">
                        <button class="hero-cta" @click="startSleep">
                            <span class="hero-cta-icon"><AppIcon name="play" :size="13" /></span>
                            {{ ctaLabel }}
                        </button>
                        <button class="hero-ghost" @click="recordOpen = true">
                            <AppIcon name="plus" :size="15" />补录睡眠
                        </button>
                        <button class="hero-ghost" @click="openMorning">
                            <AppIcon name="sun" :size="15" />{{ data.morningCheckin ? '晨间已打卡' : '晨间打卡' }}
                        </button>
                    </div>
                    <div class="hero-metrics">
                        <div class="hero-metric">
                            <span class="hm-label">本周平均时长</span>
                            <div class="hm-value"><b>{{ counters.avgHours }}</b><i>h</i></div>
                            <span class="hm-foot" :class="{ down: data.weekly.hoursDelta < 0 }">
                                <AppIcon :name="data.weekly.hoursDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="10" />
                                较上周 {{ Math.abs(data.weekly.hoursDelta) }}h
                            </span>
                        </div>
                        <div class="hero-metric">
                            <span class="hm-label">平均睡眠评分</span>
                            <div class="hm-value"><b>{{ counters.avgScore }}</b><i>分</i></div>
                            <span class="hm-foot">{{ data.weekly.scoreLevel }}</span>
                        </div>
                        <div class="hero-metric">
                            <span class="hm-label">连续记录</span>
                            <div class="hm-value"><b>{{ counters.streak }}</b><i>天</i></div>
                            <span class="hm-foot">已坚持 {{ data.streakDays }} 天</span>
                        </div>
                        <div class="hero-metric">
                            <span class="hm-label">今日任务</span>
                            <div class="hm-value">
                                <b>{{ data.plan ? data.plan.todayDone : 0 }}</b>
                                <i>/ {{ data.plan ? data.plan.todayTotal : 0 }}</i>
                            </div>
                            <span class="hm-foot">完成度 {{ taskPercent }}%</span>
                        </div>
                    </div>
                </div>
                <div class="hero-side">
                    <div class="hero-ring">
                        <svg viewBox="0 0 168 168" class="hero-ring-svg" aria-hidden="true">
                            <defs>
                                <linearGradient id="heroRingGradient" x1="0" y1="0" x2="1" y2="1">
                                    <stop offset="0%" stop-color="#B9B8F5" />
                                    <stop offset="100%" stop-color="#7B79F2" />
                                </linearGradient>
                            </defs>
                            <circle cx="84" cy="84" r="70" class="hero-ring-track" />
                            <circle cx="84" cy="84" r="70" class="hero-ring-bar" :style="{ strokeDashoffset: ringOffset }" />
                        </svg>
                        <div class="hero-ring-center">
                            <span class="hero-score">{{ counters.score }}</span>
                            <span class="hero-score-label">昨晚睡眠评分</span>
                            <span v-if="night" class="hero-score-tag">{{ night.scoreLevel }}</span>
                        </div>
                    </div>
                    <div class="hero-bedtime">
                        <div class="hb-head">
                            <AppIcon name="moon" :size="13" />
                            <span>建议就寝 {{ data.bedtime.remindTime }}</span>
                        </div>
                        <div v-if="!countdown.passed" class="hb-time">
                            <b>{{ countdown.h }}</b><em>时</em><b>{{ countdown.m }}</b><em>分</em>
                        </div>
                        <div v-else class="hb-time passed">已到就寝时间</div>
                        <p class="hb-hint">{{ bedtimeHint }}</p>
                    </div>
                </div>
            </div>
        </section>

        <section v-else class="hero hero-loading">
            <div class="hero-inner">
                <div class="hero-main">
                    <div class="hero-load-line" style="width: 168px"></div>
                    <div class="hero-load-line lg" style="width: 320px"></div>
                    <div class="hero-load-line" style="width: 420px; max-width: 100%"></div>
                </div>
                <div class="hero-side">
                    <div class="hero-ring-loading"></div>
                </div>
            </div>
        </section>

        <template v-if="data">
            <div class="bento-bar">
                <div class="bento-title">
                    <AppIcon name="grid" :size="14" class="brand-text" />
                    <span>今日工作台</span>
                    <span class="bento-sub">
                        {{ layoutEditing ? '拖动卡片排序，点右上角隐藏模块' : '卡片顺序可自定义 · 自动保存' }}
                    </span>
                </div>
                <div class="bento-actions">
                    <div v-if="layoutEditing && layout.hidden.length" class="hidden-chips">
                        <button v-for="key in layout.hidden" :key="key" class="hidden-chip" @click="toggleCard(key)">
                            <AppIcon name="plus" :size="11" />{{ CARD_META[key]?.label }}
                        </button>
                    </div>
                    <button class="bento-tool" :class="{ active: layoutEditing }" @click="toggleLayoutEdit">
                        <AppIcon :name="layoutEditing ? 'check' : 'settings'" :size="14" />
                        {{ layoutEditing ? '完成编辑' : '编辑布局' }}
                    </button>
                    <button v-if="layoutEditing" class="bento-tool" @click="resetLayout">恢复默认</button>
                </div>
            </div>

            <div class="bento">
            <div class="insight-grid">
                <section
                    v-show="!layout.hidden.includes('insight')"
                    class="card bento-card span-4 insight-card"
                    :class="{ dragging: dragKey === 'insight', 'drag-over': dragOverKey === 'insight' }"
                    :style="cardStyle('insight')"
                    :draggable="layoutEditing"
                    @dragstart="onDragStart('insight', $event)"
                    @dragover.prevent="onDragOver('insight')"
                    @drop.prevent="onDrop('insight')"
                    @dragend="onDragEnd"
                >
                    <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('insight')">
                        <AppIcon name="close" :size="12" />
                    </button>
                    <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="insight-badge"><AppIcon name="sparkle" :size="16" /></span>
                            <h3 class="card-title">睡眠洞察</h3>
                        </div>
                        <span class="tag" :class="data.regularity >= 70 ? 'tag-success' : data.regularity >= 50 ? 'tag-warn' : 'tag-gray'">
                            {{ data.regularityLabel }}
                        </span>
                    </div>
                    <div class="debt-block">
                        <div class="debt-head">
                            <span class="debt-label">近 7 天睡眠负债</span>
                            <span class="debt-level" :class="{ warn: data.sleepDebt.hours > 5 }">{{ data.sleepDebt.level }}</span>
                        </div>
                        <div class="debt-value">
                            <strong>{{ data.sleepDebt.hours }}</strong>
                            <span>小时</span>
                        </div>
                        <div class="debt-bar"><span :style="{ width: `${data.sleepDebt.percent}%` }" /></div>
                        <div class="debt-hint">目标 {{ data.sleepDebt.targetHours }}h · 已睡 {{ data.sleepDebt.actualHours }}h</div>
                    </div>
                    <div class="insight-split">
                        <div class="split-item">
                            <span class="split-label">建议就寝</span>
                            <strong>{{ data.bedtime.remindTime }}</strong>
                            <span class="split-hint">{{ bedtimeHint }}</span>
                        </div>
                        <div class="split-item">
                            <span class="split-label">规律性</span>
                            <strong>{{ data.regularity }}<i>分</i></strong>
                            <span class="split-hint">近 7 天入睡波动</span>
                        </div>
                    </div>
                    <button class="insight-tip" :class="data.insight.tone" @click="router.push(data.insight.path)">
                        <AppIcon name="bolt" :size="14" />
                        <span>{{ data.insight.text }}</span>
                        <AppIcon name="right" :size="14" />
                    </button>
                    <div class="milestone">
                        <div class="milestone-head">
                            <span class="milestone-streak"><AppIcon name="fire" :size="13" />连续记录 {{ data.streakDays }} 天</span>
                            <span class="muted">{{ data.milestone.next ? `距离 ${data.milestone.next} 天徽章` : '全部徽章已点亮' }}</span>
                        </div>
                        <div class="milestone-bar"><span :style="{ width: `${data.milestone.progress}%` }" /></div>
                    </div>
                </section>

                <section
                    v-show="!layout.hidden.includes('ritual')"
                    class="card bento-card span-4 ritual-card"
                    :class="{ dragging: dragKey === 'ritual', 'drag-over': dragOverKey === 'ritual' }"
                    :style="cardStyle('ritual')"
                    :draggable="layoutEditing"
                    @dragstart="onDragStart('ritual', $event)"
                    @dragover.prevent="onDragOver('ritual')"
                    @drop.prevent="onDrop('ritual')"
                    @dragend="onDragEnd"
                >
                    <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('ritual')">
                        <AppIcon name="close" :size="12" />
                    </button>
                    <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="insight-badge"><AppIcon name="moon" :size="16" /></span>
                            <h3 class="card-title">今日睡前仪式</h3>
                        </div>
                        <span class="muted" style="font-size: 11px">{{ data.rituals.doneCount }}/{{ data.rituals.total }}</span>
                    </div>
                    <div class="ritual-progress"><span :style="{ width: `${data.rituals.progress}%` }" /></div>
                    <ul class="ritual-list">
                        <li v-for="ritual in data.rituals.items" :key="ritual.key">
                            <button class="ritual-item" :class="{ done: ritual.done }" :disabled="ritualPending" @click="toggleRitual(ritual)">
                                <span class="ritual-check"><AppIcon :name="ritual.done ? 'check' : 'circle'" :size="13" /></span>
                                <AppIcon :name="ritual.icon" :size="15" class="ritual-icon" />
                                <span class="ritual-title">{{ ritual.title }}</span>
                            </button>
                        </li>
                    </ul>
                    <div class="morning-box">
                        <div class="row gap-8">
                            <AppIcon name="sun" :size="15" class="brand-text" />
                            <span class="morning-title">晨间状态</span>
                            <span v-if="data.morningCheckin" class="tag tag-success">已打卡</span>
                        </div>
                        <template v-if="data.morningCheckin">
                            <div class="morning-result">
                                <span>精神 <b>{{ energyLabel(data.morningCheckin.energy) }}</b></span>
                                <span>心情 <b>{{ moodLabel(data.morningCheckin.mood) }}</b></span>
                            </div>
                            <p v-if="data.morningCheckin.note" class="morning-note">{{ data.morningCheckin.note }}</p>
                            <button class="link link-muted" @click="openMorning">重新打卡</button>
                        </template>
                        <button v-else class="btn btn-soft btn-block morning-btn" @click="openMorning">
                            <AppIcon name="sun" :size="14" />30 秒记录今早状态
                        </button>
                    </div>
                </section>

                <section
                    v-show="!layout.hidden.includes('butler')"
                    class="card bento-card span-4 butler-card"
                    :class="{ dragging: dragKey === 'butler', 'drag-over': dragOverKey === 'butler' }"
                    :style="cardStyle('butler')"
                    :draggable="layoutEditing"
                    @dragstart="onDragStart('butler', $event)"
                    @dragover.prevent="onDragOver('butler')"
                    @drop.prevent="onDrop('butler')"
                    @dragend="onDragEnd"
                >
                    <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('butler')">
                        <AppIcon name="close" :size="12" />
                    </button>
                    <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="butler-badge"><AppIcon name="sparkle" :size="16" /></span>
                            <h3 class="card-title">智能睡眠管家</h3>
                        </div>
                        <span class="butler-online"><i></i>在线</span>
                    </div>
                    <div class="butler-bubble-row">
                        <span class="butler-avatar"><AppIcon name="moon" :size="14" /></span>
                        <p class="butler-bubble">{{ butlerGreeting }}</p>
                    </div>
                    <ul v-if="butlerTips.length" class="butler-tips">
                        <li v-for="tip in butlerTips" :key="tip.text" @click="runTip(tip)">
                            <span class="butler-tip-icon" :class="tip.tone">
                                <AppIcon :name="tip.icon" :size="13" />
                            </span>
                            <span class="butler-tip-text">{{ tip.text }}</span>
                            <AppIcon name="right" :size="12" class="muted-2" />
                        </li>
                    </ul>
                    <div class="butler-questions">
                        <button v-for="question in butlerQuestions" :key="question.key" @click="askButler(question)">
                            {{ question.label }}
                        </button>
                    </div>
                    <transition name="fade">
                        <div v-if="butlerAnswer" class="butler-answer">
                            <AppIcon name="sparkle" :size="13" />
                            <span>{{ butlerAnswer }}</span>
                            <button class="butler-answer-close" @click="butlerAnswer = ''">
                                <AppIcon name="close" :size="11" />
                            </button>
                        </div>
                    </transition>
                </section>

                <section
                    v-show="!layout.hidden.includes('weekly')"
                    class="card bento-card span-8 weekly-card"
                    :class="{ dragging: dragKey === 'weekly', 'drag-over': dragOverKey === 'weekly' }"
                    :style="cardStyle('weekly')"
                    :draggable="layoutEditing"
                    @dragstart="onDragStart('weekly', $event)"
                    @dragover.prevent="onDragOver('weekly')"
                    @drop.prevent="onDrop('weekly')"
                    @dragend="onDragEnd"
                >
                    <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('weekly')">
                        <AppIcon name="close" :size="12" />
                    </button>
                    <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="weekly-badge"><AppIcon name="calendar" :size="15" /></span>
                            <h3 class="section-title">睡眠周报</h3>
                            <span class="tag tag-gray">近 7 天</span>
                        </div>
                        <button class="link link-muted" @click="router.push('/sleep/trend')">
                            趋势分析<AppIcon name="right" :size="14" />
                        </button>
                    </div>
                    <div class="weekly-body">
                        <div class="weekly-summary">
                            <div class="weekly-score">
                                <b>{{ data.weekly.avgScore }}</b>
                                <span>{{ data.weekly.scoreLevel }}</span>
                            </div>
                            <div class="weekly-stats">
                                <span>
                                    <i>平均时长</i>
                                    <b>{{ data.weekly.avgHours }}h</b>
                                    <em :class="{ down: data.weekly.hoursDelta < 0 }">
                                        {{ data.weekly.hoursDelta >= 0 ? '+' : '' }}{{ data.weekly.hoursDelta }}h
                                    </em>
                                </span>
                                <span>
                                    <i>深睡占比</i>
                                    <b>{{ weeklyReport.deepRate }}%</b>
                                    <em>理想 20-25%</em>
                                </span>
                                <span>
                                    <i>记录天数</i>
                                    <b>{{ data.weekly.recordDays }}/7</b>
                                    <em>连续 {{ data.streakDays }} 天</em>
                                </span>
                            </div>
                            <div class="weekly-best">
                                <span v-if="weeklyReport.best">
                                    最佳 <b>{{ weeklyReport.best.date.slice(5).replace('-', '.') }}</b> · {{ weeklyReport.best.score }} 分
                                </span>
                                <span v-if="weeklyReport.worst">
                                    最低 <b>{{ weeklyReport.worst.date.slice(5).replace('-', '.') }}</b> · {{ weeklyReport.worst.score }} 分
                                </span>
                            </div>
                        </div>
                        <div class="weekly-chart">
                            <div class="weekly-bars">
                                <div v-for="day in data.trend7" :key="day.date" class="weekly-bar-col">
                                    <span class="weekly-bar-hours">{{ day.hours > 0 ? `${day.hours}h` : '—' }}</span>
                                    <div class="weekly-bar-track">
                                        <span
                                            class="weekly-bar"
                                            :style="{ height: `${barHeight(day)}%`, background: barColor(day) }"
                                        />
                                    </div>
                                    <span class="weekly-day">{{ day.label }}</span>
                                </div>
                            </div>
                        </div>
                    </div>
                </section>

                <section
                    v-show="!layout.hidden.includes('achievements')"
                    class="card bento-card span-4 achievements-card"
                    :class="{ dragging: dragKey === 'achievements', 'drag-over': dragOverKey === 'achievements' }"
                    :style="cardStyle('achievements')"
                    :draggable="layoutEditing"
                    @dragstart="onDragStart('achievements', $event)"
                    @dragover.prevent="onDragOver('achievements')"
                    @drop.prevent="onDrop('achievements')"
                    @dragend="onDragEnd"
                >
                    <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('achievements')">
                        <AppIcon name="close" :size="12" />
                    </button>
                    <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="achieve-badge"><AppIcon name="target" :size="15" /></span>
                            <h3 class="card-title">成就徽章</h3>
                        </div>
                        <span class="tag">{{ unlockedBadges.length }}/{{ badges.length }}</span>
                    </div>
                    <div class="badge-grid">
                        <div
                            v-for="badge in badges"
                            :key="badge.key"
                            class="badge-item"
                            :class="{ locked: !badge.unlocked }"
                            :title="`${badge.name} · ${badge.desc}（${badge.progress}%）`"
                        >
                            <span class="badge-medal"><AppIcon :name="badge.icon" :size="17" /></span>
                            <span class="badge-name">{{ badge.name }}</span>
                        </div>
                    </div>
                    <div v-if="nextBadge" class="badge-progress">
                        <div class="badge-progress-head">
                            <span>下一个：{{ nextBadge.name }}</span>
                            <span>{{ nextBadge.progress }}%</span>
                        </div>
                        <div class="badge-progress-bar"><span :style="{ width: `${nextBadge.progress}%` }" /></div>
                    </div>
                </section>

                <section
                    v-show="!layout.hidden.includes('todo')"
                    class="card bento-card span-5 todo-card"
                    :class="{ dragging: dragKey === 'todo', 'drag-over': dragOverKey === 'todo' }"
                    :style="cardStyle('todo')"
                    :draggable="layoutEditing"
                    @dragstart="onDragStart('todo', $event)"
                    @dragover.prevent="onDragOver('todo')"
                    @drop.prevent="onDrop('todo')"
                    @dragend="onDragEnd"
                >
                    <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('todo')">
                        <AppIcon name="close" :size="12" />
                    </button>
                    <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                    <div class="section-head">
                        <div class="row gap-8">
                            <span class="insight-badge"><AppIcon name="bell" :size="16" /></span>
                            <h3 class="card-title">服务待办</h3>
                        </div>
                        <span v-if="data.todos.total" class="todo-badge">{{ data.todos.total }}</span>
                    </div>
                    <button v-if="data.todos.nextAppointment" class="next-appointment" @click="router.push('/appointments')">
                        <span class="appointment-when">{{ data.todos.nextAppointment.whenLabel }}</span>
                        <span class="appointment-main">{{ data.todos.nextAppointment.therapistName }} · {{ data.todos.nextAppointment.timeSlot }}</span>
                        <AppIcon name="right" :size="15" />
                    </button>
                    <div v-if="data.todos.items.length" class="todo-list">
                        <button v-for="item in data.todos.items" :key="item.key" class="todo-row" @click="router.push(item.path)">
                            <span class="todo-icon"><AppIcon :name="item.icon" :size="15" /></span>
                            <span class="todo-main">
                                <span class="todo-title">{{ item.title }}</span>
                                <span class="todo-sub">{{ item.sub }}</span>
                            </span>
                            <span class="todo-count">{{ item.count }}</span>
                        </button>
                    </div>
                    <div v-else class="todo-empty">
                        <AppIcon name="checkCircle" :size="22" class="muted-2" />
                        <span>今天没有待处理事项</span>
                    </div>
                </section>
            </div>

            <div class="main-grid">
                <div class="left-col">
                    <section
                        v-show="!layout.hidden.includes('overview')"
                        class="card bento-card span-8 overview-card"
                        :class="{ dragging: dragKey === 'overview', 'drag-over': dragOverKey === 'overview' }"
                        :style="cardStyle('overview')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('overview', $event)"
                        @dragover.prevent="onDragOver('overview')"
                        @drop.prevent="onDrop('overview')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('overview')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head">
                            <div class="row gap-8">
                                <h3 class="section-title">昨晚睡眠概览</h3>
                                <span v-if="night" class="tag" :class="levelClass">{{ night.scoreLevel }}</span>
                            </div>
                            <button class="link" @click="router.push('/sleep/daily')">
                                查看日报<AppIcon name="right" :size="14" />
                            </button>
                        </div>
                        <div v-if="night" class="overview-body">
                            <div class="ring-side">
                                <ProgressRing :value="night.score" :color="ringColor" :value-color="ringColor" />
                                <span class="ring-note">较上周 {{ scoreDelta >= 0 ? '+' : '' }}{{ scoreDelta }} 分</span>
                            </div>
                            <div class="overview-data">
                                <div class="time-metrics">
                                    <div class="time-item">
                                        <span class="label">入睡时间</span>
                                        <strong>{{ night.bedTime }}</strong>
                                    </div>
                                    <div class="time-item">
                                        <span class="label">起床时间</span>
                                        <strong>{{ night.wakeTime }}</strong>
                                    </div>
                                    <div class="time-item">
                                        <span class="label">总时长</span>
                                        <strong>{{ night.durationLabel }}</strong>
                                    </div>
                                    <div class="time-item">
                                        <span class="label">夜醒次数</span>
                                        <strong>{{ night.wakeCount ?? 0 }} 次</strong>
                                    </div>
                                </div>
                                <div class="stage-section">
                                    <div class="stage-head">
                                        <span>睡眠阶段构成</span>
                                        <span class="stage-hint">深睡占比 {{ night.deepRate }}%（理想 20-25%）</span>
                                    </div>
                                    <StageBar
                                        :deep="night.deepMinutes"
                                        :light="night.lightMinutes"
                                        :rem="night.remMinutes"
                                        :awake="night.awakeMinutes"
                                        :height="10"
                                    />
                                    <div class="stage-legend">
                                        <span><i style="background: #3C3A8F" />深睡 {{ duration(night.deepMinutes) }}</span>
                                        <span><i style="background: #7A78E8" />浅睡 {{ duration(night.lightMinutes) }}</span>
                                        <span><i style="background: #B9B8F5" />REM {{ duration(night.remMinutes) }}</span>
                                        <span><i style="background: #E5E5EA" />清醒 {{ duration(night.awakeMinutes) }}</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                        <div v-else class="empty">
                            <AppIcon name="moon" :size="28" class="muted-2" />
                            <span>还没有昨晚的睡眠记录</span>
                            <button class="btn btn-soft" @click="recordOpen = true">立即补录</button>
                        </div>
                    </section>

                    <section
                        v-show="!layout.hidden.includes('chart')"
                        class="card bento-card span-7 chart-card"
                        :class="{ dragging: dragKey === 'chart', 'drag-over': dragOverKey === 'chart' }"
                        :style="cardStyle('chart')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('chart', $event)"
                        @dragover.prevent="onDragOver('chart')"
                        @drop.prevent="onDrop('chart')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('chart')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head">
                            <h3 class="section-title">近 7 日睡眠时长</h3>
                            <div class="row gap-16">
                                <span class="legend"><i class="line-brand" />本期</span>
                                <span class="legend"><i class="line-dash" />目标 7h</span>
                            </div>
                        </div>
                        <LineChart :data="data.trend7" :target="7" :height="176" />
                    </section>

                    <section
                        v-show="!layout.hidden.includes('prescription')"
                        class="card bento-card span-5 prescription-card"
                        :class="{ dragging: dragKey === 'prescription', 'drag-over': dragOverKey === 'prescription' }"
                        :style="cardStyle('prescription')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('prescription', $event)"
                        @dragover.prevent="onDragOver('prescription')"
                        @drop.prevent="onDrop('prescription')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('prescription')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head">
                            <div class="row gap-8">
                                <span class="prescription-badge"><AppIcon name="sparkle" :size="15" /></span>
                                <h3 class="card-title">今晚睡眠处方</h3>
                            </div>
                            <span class="prescription-count">{{ prescriptionDoneCount }}/{{ prescriptionSteps.length }}</span>
                        </div>
                        <p class="prescription-sub">为 {{ data.bedtime.remindTime }} 就寝定制，完成三步更易入睡</p>
                        <ul class="prescription-list">
                            <li v-for="step in prescriptionSteps" :key="step.key">
                                <button
                                    class="prescription-step"
                                    :class="{ done: isPrescriptionDone(step.key) }"
                                    @click="togglePrescription(step.key)"
                                >
                                    <span class="step-check">
                                        <AppIcon :name="isPrescriptionDone(step.key) ? 'check' : 'circle'" :size="13" />
                                    </span>
                                    <span class="step-time">{{ step.time }}</span>
                                    <span class="step-main">
                                        <b>{{ step.title }}</b>
                                        <i>{{ step.sub }}</i>
                                    </span>
                                    <AppIcon :name="step.icon" :size="16" class="step-icon" />
                                </button>
                            </li>
                        </ul>
                        <div class="prescription-foot">
                            <div class="prescription-progress"><span :style="{ width: `${prescriptionProgress}%` }" /></div>
                            <button class="btn btn-soft prescription-cta" @click="startSleep">
                                <AppIcon name="play" :size="13" />开始助眠
                            </button>
                        </div>
                    </section>

                    <section
                        v-show="!layout.hidden.includes('records')"
                        class="card bento-card span-7 records-card"
                        :class="{ dragging: dragKey === 'records', 'drag-over': dragOverKey === 'records' }"
                        :style="cardStyle('records')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('records', $event)"
                        @dragover.prevent="onDragOver('records')"
                        @drop.prevent="onDrop('records')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('records')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head">
                            <h3 class="section-title">最近睡眠记录</h3>
                            <button class="link link-muted" @click="router.push('/sleep/calendar')">
                                全部记录<AppIcon name="right" :size="14" />
                            </button>
                        </div>
                        <div class="record-head">
                            <span class="col-date">日期</span>
                            <span class="col-duration">时长</span>
                            <span class="col-bed">入睡</span>
                            <span class="col-score">评分</span>
                            <span class="col-stage">阶段构成</span>
                            <span class="col-action">详情</span>
                        </div>
                        <button
                            v-for="record in data.recent"
                            :key="record.id"
                            class="record-row"
                            @click="router.push(`/sleep/daily?date=${record.date}`)"
                        >
                            <span class="col-date">{{ record.dateLabel }}</span>
                            <span class="col-duration">{{ record.durationLabel }}</span>
                            <span class="col-bed">{{ record.bedTime }}</span>
                            <span class="col-score">
                                <b :style="{ color: scoreColor(record.score) }">{{ record.score }}</b>
                                <i class="level-dot" :style="{ background: levelDotColor(record.score) }" />
                            </span>
                            <span class="col-stage">
                                <StageBar
                                    :deep="record.deepMinutes"
                                    :light="record.lightMinutes"
                                    :rem="record.remMinutes"
                                    :awake="record.awakeMinutes"
                                    :height="8"
                                />
                            </span>
                            <span class="col-action">查看</span>
                        </button>
                    </section>
                </div>

                <aside class="right-col">
                    <section
                        v-show="!layout.hidden.includes('plan')"
                        class="card bento-card span-4 plan-card"
                        :class="{ dragging: dragKey === 'plan', 'drag-over': dragOverKey === 'plan' }"
                        :style="cardStyle('plan')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('plan', $event)"
                        @dragover.prevent="onDragOver('plan')"
                        @drop.prevent="onDrop('plan')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('plan')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head">
                            <div class="row gap-8">
                                <AppIcon name="target" :size="15" class="brand-text" />
                                <h3 class="card-title">今日计划</h3>
                            </div>
                            <span class="muted" style="font-size: 11px">
                                {{ data.plan ? `第 ${data.plan.currentDay}/${data.plan.days} 天` : '未加入计划' }}
                            </span>
                        </div>
                        <template v-if="data.plan">
                            <h4 class="plan-title">{{ data.plan.title }}</h4>
                            <div class="plan-progress">
                                <span :style="{ width: `${data.plan.progress}%` }" />
                            </div>
                            <ul class="task-list">
                                <li v-for="task in data.plan.todayTasks" :key="task.id">
                                    <AppIcon
                                        :name="task.done ? 'checkCircle' : 'circle'"
                                        :size="15"
                                        :class="task.done ? 'task-done' : 'task-todo'"
                                    />
                                    <span :class="{ done: task.done }">{{ task.title }}</span>
                                </li>
                            </ul>
                            <button class="btn btn-primary btn-block plan-btn" :disabled="planAllDone || checking" @click="checkinNext">
                                {{ planAllDone ? '今日已完成' : `打卡 · 还差 ${data.plan.todayTotal - data.plan.todayDone} 项` }}
                            </button>
                        </template>
                        <template v-else>
                            <p class="plan-empty">还没有进行中的计划，选一个适合你的节奏。</p>
                            <button class="btn btn-soft btn-block" @click="router.push('/plans')">去看看计划</button>
                        </template>
                    </section>

                    <section
                        v-show="!layout.hidden.includes('mood')"
                        class="card bento-card span-7 mood-card"
                        :class="{ dragging: dragKey === 'mood', 'drag-over': dragOverKey === 'mood' }"
                        :style="cardStyle('mood')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('mood', $event)"
                        @dragover.prevent="onDragOver('mood')"
                        @drop.prevent="onDrop('mood')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('mood')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head">
                            <div class="row gap-8">
                                <span class="mood-badge"><AppIcon name="heart" :size="15" /></span>
                                <h3 class="card-title">心情与睡眠</h3>
                            </div>
                            <span class="tag tag-gray">{{ moodSamples }} 组样本</span>
                        </div>
                        <template v-if="moodUnlocked && moodInsight">
                            <p class="mood-insight" :class="moodInsight.tone">
                                <AppIcon name="sparkle" :size="13" />
                                <span>{{ moodInsight.text }}</span>
                            </p>
                            <div class="mood-chart">
                                <div v-for="group in moodGroups" :key="group.level" class="mood-col">
                                    <span class="mood-score">{{ group.count ? group.avgScore : '—' }}</span>
                                    <div class="mood-bar-track">
                                        <span
                                            class="mood-bar"
                                            :class="`level-${group.level}`"
                                            :style="{ height: group.count ? `${Math.max(8, group.avgScore)}%` : '6%' }"
                                        />
                                    </div>
                                    <span class="mood-face">{{ group.label }}</span>
                                    <span class="mood-count">{{ group.count }} 次</span>
                                </div>
                            </div>
                            <p class="mood-foot">
                                心情与睡眠评分的相关系数 r = {{ moodCorrelation.toFixed(2) }}
                                <i>{{ moodCorrelation >= 0.3 ? '正相关' : moodCorrelation <= -0.3 ? '负相关' : '关联较弱' }}</i>
                            </p>
                        </template>
                        <div v-else class="mood-empty">
                            <div class="mood-empty-visual">
                                <span v-for="(height, index) in [34, 56, 46, 70, 88, 76, 94]" :key="index" :style="{ height: `${height}%` }" />
                            </div>
                            <div class="mood-empty-copy">
                                <p>再完成 {{ Math.max(0, 3 - moodSamples) }} 次晨间打卡，解锁心情与睡眠的关联分析</p>
                                <button class="btn btn-soft btn-sm" @click="openMorning">
                                    <AppIcon name="sun" :size="13" />立即打卡
                                </button>
                            </div>
                        </div>
                    </section>

                    <section
                        v-if="data.continueListening"
                        v-show="!layout.hidden.includes('continue')"
                        class="card bento-card span-5 continue-card"
                        :class="{ dragging: dragKey === 'continue', 'drag-over': dragOverKey === 'continue' }"
                        :style="cardStyle('continue')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('continue', $event)"
                        @dragover.prevent="onDragOver('continue')"
                        @drop.prevent="onDrop('continue')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('continue')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head">
                            <div class="row gap-8">
                                <AppIcon name="headphone" :size="15" class="brand-text" />
                                <h3 class="card-title">继续收听</h3>
                            </div>
                            <span class="muted" style="font-size: 11px">{{ data.continueListening.playedLabel }}</span>
                        </div>
                        <button class="continue-item" @click="router.push(`/player/${data.continueListening.id}?play=1`)">
                            <span class="continue-cover" :style="{ background: data.continueListening.coverColor }">
                                <AppIcon name="wave" :size="20" />
                            </span>
                            <span class="continue-main">
                                <span class="continue-title">{{ data.continueListening.title }}</span>
                                <span class="continue-sub">
                                    {{ data.continueListening.category }} · {{ data.continueListening.durationLabel }}
                                </span>
                            </span>
                            <span class="continue-play"><AppIcon name="play" :size="15" /></span>
                        </button>
                        <div v-if="data.mixes?.length" class="mix-row">
                            <button v-for="mix in data.mixes" :key="mix.id" class="mix-chip" @click="router.push('/mixer')">
                                <AppIcon name="grid" :size="12" />{{ mix.name }}
                            </button>
                        </div>
                    </section>

                    <section
                        v-show="!layout.hidden.includes('quick')"
                        class="card bento-card span-4 quick-card"
                        :class="{ dragging: dragKey === 'quick', 'drag-over': dragOverKey === 'quick' }"
                        :style="cardStyle('quick')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('quick', $event)"
                        @dragover.prevent="onDragOver('quick')"
                        @drop.prevent="onDrop('quick')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('quick')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <h3 class="card-title">快捷入口</h3>
                        <div class="quick-grid">
                            <button v-for="item in quickLinks" :key="item.label" class="quick-item" @click="router.push(item.path)">
                                <AppIcon :name="item.icon" :size="17" class="brand-text" />
                                <span>{{ item.label }}</span>
                            </button>
                        </div>
                    </section>

                    <section
                        v-show="!layout.hidden.includes('recommend')"
                        class="card bento-card span-8 recommend-card"
                        :class="{ dragging: dragKey === 'recommend', 'drag-over': dragOverKey === 'recommend' }"
                        :style="cardStyle('recommend')"
                        :draggable="layoutEditing"
                        @dragstart="onDragStart('recommend', $event)"
                        @dragover.prevent="onDragOver('recommend')"
                        @drop.prevent="onDrop('recommend')"
                        @dragend="onDragEnd"
                    >
                        <button v-if="layoutEditing" class="card-hide" title="隐藏模块" @click.stop="toggleCard('recommend')">
                            <AppIcon name="close" :size="12" />
                        </button>
                        <span v-if="layoutEditing" class="drag-handle"><AppIcon name="grid" :size="12" />拖动</span>
                        <div class="section-head" style="padding-bottom: 12px">
                            <h3 class="card-title">为你推荐</h3>
                            <button class="link link-muted" @click="refreshRecommend">
                                <AppIcon name="refresh" :size="12" />换一批
                            </button>
                        </div>
                        <div class="recommend-scroll">
                            <button
                                v-for="item in recommends"
                                :key="`${item.resultType}-${item.id}`"
                                class="recommend-card-item"
                                @click="openRecommend(item)"
                            >
                                <span class="recommend-cover-lg" :style="{ background: item.coverColor }">
                                    <AppIcon :name="item.resultType === 'sound' ? 'wave' : 'book'" :size="22" />
                                    <span v-if="item.resultType === 'sound'" class="recommend-play">
                                        <AppIcon name="play" :size="10" />
                                    </span>
                                </span>
                                <span class="recommend-title-lg">{{ item.title }}</span>
                                <span class="recommend-sub-lg">
                                    {{ item.resultType === 'sound' ? item.category : `文章 · ${item.readMinutes} 分钟` }}
                                </span>
                            </button>
                        </div>
                    </section>
                </aside>
            </div>
            </div>
        </template>

        <div class="dock">
            <button
                v-for="item in dockItems"
                :key="item.key"
                class="dock-item"
                :class="{ primary: item.primary }"
                @click="handleDock(item)"
            >
                <span class="dock-icon"><AppIcon :name="item.icon" :size="18" /></span>
                <span class="dock-label">{{ item.label }}</span>
            </button>
        </div>

        <SleepRecordDialog v-model:open="recordOpen" @saved="load" />

        <transition name="fade">
            <div v-if="morningOpen" class="modal-mask" @click.self="morningOpen = false">
                <div class="morning-dialog">
                    <div class="dialog-head">
                        <div>
                            <h3 class="dialog-title">晨间状态打卡</h3>
                            <p class="dialog-sub">花 30 秒记录今早的感受，帮我们理解睡眠与日间状态的关系。</p>
                        </div>
                        <button class="dialog-close" @click="morningOpen = false">
                            <AppIcon name="close" :size="16" />
                        </button>
                    </div>
                    <div class="dialog-field">
                        <span class="field-label">今早精神度</span>
                        <div class="scale-row">
                            <button
                                v-for="option in energyOptions"
                                :key="option.value"
                                class="scale-item"
                                :class="{ active: morningForm.energy === option.value }"
                                @click="morningForm.energy = option.value"
                            >
                                <b>{{ option.value }}</b>
                                <span>{{ option.label }}</span>
                            </button>
                        </div>
                    </div>
                    <div class="dialog-field">
                        <span class="field-label">今早心情</span>
                        <div class="scale-row">
                            <button
                                v-for="option in moodOptions"
                                :key="option.value"
                                class="scale-item"
                                :class="{ active: morningForm.mood === option.value }"
                                @click="morningForm.mood = option.value"
                            >
                                <b>{{ option.value }}</b>
                                <span>{{ option.label }}</span>
                            </button>
                        </div>
                    </div>
                    <div class="dialog-field">
                        <span class="field-label">补充一句（选填）</span>
                        <input
                            v-model="morningForm.note"
                            class="input"
                            maxlength="60"
                            placeholder="例如：今天醒来比较轻松"
                        />
                    </div>
                    <div class="dialog-actions">
                        <button class="btn btn-ghost" @click="morningOpen = false">取消</button>
                        <button class="btn btn-primary" :disabled="morningSaving" @click="saveMorning">
                            {{ morningSaving ? '记录中…' : '完成打卡' }}
                        </button>
                    </div>
                </div>
            </div>
        </transition>

        <AiAssistant />
    </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import AiAssistant from '../components/AiAssistant.vue'
import ProgressRing from '../components/ProgressRing.vue'
import LineChart from '../components/LineChart.vue'
import StageBar from '../components/StageBar.vue'
import SleepRecordDialog from '../components/SleepRecordDialog.vue'
import { planApi, sleepApi, workspaceApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const data = ref<any>(null)
const recordOpen = ref(false)
const checking = ref(false)
const recommendOffset = ref(0)
const ritualPending = ref(false)
const morningOpen = ref(false)
const morningSaving = ref(false)
const morningForm = reactive({ energy: 4, mood: 4, note: '' })

interface ButlerTip {
    icon: string
    tone: 'brand' | 'warn' | 'good'
    text: string
    path?: string
    action?: string
}

const dockItems = [
    { key: 'sleep', icon: 'play', label: '开始助眠', primary: true },
    { key: 'record', icon: 'plus', label: '补录睡眠', primary: false },
    { key: 'assessment', icon: 'clipboard', label: '睡眠测评', primary: false },
    { key: 'support', icon: 'headset', label: '联系客服', primary: false }
]

const butlerQuestions = [
    { key: 'bedtime', label: '今晚几点睡？' },
    { key: 'debt', label: '睡眠债怎么补？' },
    { key: 'deep', label: '如何提升深睡？' },
    { key: 'week', label: '本周表现如何？' }
]

const DEFAULT_ORDER = [
    'insight',
    'ritual',
    'butler',
    'weekly',
    'achievements',
    'overview',
    'plan',
    'prescription',
    'chart',
    'todo',
    'records',
    'mood',
    'continue',
    'quick',
    'recommend'
]

const CARD_META: Record<string, { label: string }> = {
    insight: { label: '睡眠洞察' },
    ritual: { label: '睡前仪式' },
    butler: { label: '智能管家' },
    weekly: { label: '睡眠周报' },
    achievements: { label: '成就徽章' },
    overview: { label: '昨晚概览' },
    plan: { label: '今日计划' },
    prescription: { label: '睡眠处方' },
    chart: { label: '7 日趋势' },
    todo: { label: '服务待办' },
    records: { label: '最近记录' },
    mood: { label: '心情与睡眠' },
    continue: { label: '继续收听' },
    quick: { label: '快捷入口' },
    recommend: { label: '为你推荐' }
}

const LAYOUT_KEY = 'sleep.workbench.layout.v3'
const layout = reactive<{ order: string[]; hidden: string[] }>({
    order: [...DEFAULT_ORDER],
    hidden: []
})
const layoutEditing = ref(false)
const dragKey = ref('')
const dragOverKey = ref('')

const counters = reactive({ score: 0, avgHours: 0, avgScore: 0, streak: 0 })
const clock = ref(Date.now())
const heroIn = ref(false)
const butlerAnswer = ref('')
const PRESCRIPTION_KEY = 'sleep.prescription'
const prescriptionDone = ref<string[]>([])
let counterFrame = 0
let clockTimer = 0

const energyOptions = [
    { value: 1, label: '很差' },
    { value: 2, label: '疲惫' },
    { value: 3, label: '一般' },
    { value: 4, label: '不错' },
    { value: 5, label: '充沛' }
]

const moodOptions = [
    { value: 1, label: '低落' },
    { value: 2, label: '焦虑' },
    { value: 3, label: '平静' },
    { value: 4, label: '放松' },
    { value: 5, label: '愉悦' }
]

const quickLinks = [
    { icon: 'clipboard', label: '睡眠测评', path: '/assessments' },
    { icon: 'user', label: '找助眠师', path: '/therapists' },
    { icon: 'cart', label: '助眠商城', path: '/shop' },
    { icon: 'community', label: '睡前社区', path: '/community' }
]

const greeting = computed(() => {
    const hour = new Date().getHours()
    if (hour < 6) return '夜深了'
    if (hour < 12) return '早上好'
    if (hour < 18) return '下午好'
    return '晚上好'
})

const night = computed(() => data.value?.lastNight || null)
const planAllDone = computed(() => {
    const plan = data.value?.plan
    return !plan || plan.todayTotal === 0 || plan.todayDone >= plan.todayTotal
})
const taskPercent = computed(() => {
    const plan = data.value?.plan
    if (!plan || plan.todayTotal === 0) return 0
    return Math.round((plan.todayDone * 100) / plan.todayTotal)
})
const scoreDelta = computed(() => {
    if (!night.value) return 0
    return night.value.score - (data.value?.weekly?.avgScore || 0)
})
const ringColor = computed(() => (night.value ? levelDotColor(night.value.score) : '#5E5CE6'))
const levelClass = computed(() => {
    const level = night.value?.scoreLevel
    if (level === '优秀' || level === '良好') return 'tag-success'
    if (level === '一般') return 'tag-warn'
    return 'tag-gray'
})
const recommends = computed(() => {
    const list = data.value?.recommends || []
    if (list.length <= 3) return list
    const start = recommendOffset.value % list.length
    return [...list.slice(start), ...list.slice(0, start)].slice(0, 3)
})
const bedtimeHint = computed(() => {
    const info = data.value?.bedtime
    if (!info) return ''
    if (info.phase === 'passed') return '已到就寝时间，尽快休息'
    const minutes = info.minutesToBed ?? 0
    if (minutes <= 0) return '就是现在，准备入睡'
    const hours = Math.floor(minutes / 60)
    const rest = minutes % 60
    return hours > 0 ? `还有 ${hours}h${String(rest).padStart(2, '0')}m` : `还有 ${rest} 分钟`
})

const nickname = computed(() => data.value?.user?.nickname || '小夜猫')

const heroSub = computed(() => {
    const d = data.value
    if (!d) return ''
    const parts: string[] = []
    if (night.value) parts.push(`昨夜深睡 ${night.value.deepRate}%`)
    parts.push(`建议 ${d.bedtime.remindTime} 就寝`)
    parts.push(`规律性 ${d.regularity} 分`)
    return parts.join(' · ')
})

const ctaLabel = computed(() => {
    const info = data.value?.bedtime
    if (!info) return '开始今晚助眠'
    if (info.phase === 'passed') return '立即开始助眠'
    if ((info.minutesToBed ?? 999) <= 60) return '准备入睡'
    return '开始今晚助眠'
})

const ringOffset = computed(() => {
    const circumference = 2 * Math.PI * 70
    if (!heroIn.value) return circumference
    const score = Math.min(100, Math.max(0, night.value?.score || 0))
    return circumference * (1 - score / 100)
})

const countdown = computed(() => {
    const info = data.value?.bedtime
    if (!info) return { h: '--', m: '--', passed: false }
    if (info.phase === 'passed') return { h: '', m: '', passed: true }
    let minutes = minutesUntil(info.remindTime)
    if (minutes < 0) minutes = info.minutesToBed || 0
    return {
        h: String(Math.floor(minutes / 60)).padStart(2, '0'),
        m: String(minutes % 60).padStart(2, '0'),
        passed: false
    }
})

const butlerGreeting = computed(() => {
    const d = data.value
    if (!d) return ''
    const hour = new Date(clock.value).getHours()
    const word = hour < 6 ? '夜深了' : hour < 12 ? '早上好' : hour < 18 ? '下午好' : '晚上好'
    if (d.sleepDebt.hours >= 5) {
        return `${word}。近 7 天睡眠负债 ${d.sleepDebt.hours}h，今晚建议提前 30 分钟入睡。`
    }
    if (!d.morningCheckin) {
        return `${word}。花 30 秒完成晨间打卡，我能更准确地理解你的睡眠。`
    }
    if (night.value) {
        return `${word}。昨晚评分 ${night.value.score} 分，${d.bedtime.remindTime} 前入睡会更稳。`
    }
    return `${word}。先补一条睡眠记录，我就能开始为你分析。`
})

const butlerTips = computed<ButlerTip[]>(() => {
    const d = data.value
    if (!d) return []
    const list: ButlerTip[] = []
    if (d.sleepDebt.hours > 2) {
        list.push({
            icon: 'moon',
            tone: 'warn',
            text: `今晚提前 30 分钟上床，优先偿还 ${d.sleepDebt.hours}h 睡眠负债`,
            path: '/sleep/trend'
        })
    }
    if (d.regularity < 70) {
        list.push({
            icon: 'clock',
            tone: 'brand',
            text: `入睡波动较大，固定 ${d.bedtime.remindTime} 就寝可提升规律性`,
            path: '/plans'
        })
    }
    if (!d.morningCheckin) {
        list.push({ icon: 'sun', tone: 'good', text: '完成晨间打卡，解锁睡眠与日间状态分析', action: 'morning' })
    }
    const ritualsLeft = d.rituals.total - d.rituals.doneCount
    if (ritualsLeft > 0) {
        list.push({ icon: 'checkCircle', tone: 'brand', text: `睡前仪式还剩 ${ritualsLeft} 项，完成后更易入睡` })
    }
    const deepRate = night.value?.deepRate ?? 0
    if (deepRate > 0 && deepRate < 20) {
        list.push({ icon: 'wave', tone: 'warn', text: '深睡占比偏低，睡前 1 小时减少屏幕蓝光', path: '/articles' })
    }
    if (d.todos.total > 0) {
        list.push({ icon: 'bell', tone: 'brand', text: `有 ${d.todos.total} 项服务待办，记得及时处理`, path: '/appointments' })
    }
    return list.slice(0, 3)
})

function minutesUntil(value: string) {
    const [hour, minute] = value.split(':').map(Number)
    if (Number.isNaN(hour) || Number.isNaN(minute)) return 0
    const now = new Date(clock.value)
    const target = new Date(now)
    target.setHours(hour, minute, 0, 0)
    let diff = Math.round((target.getTime() - now.getTime()) / 60000)
    if (diff < 0) diff += 24 * 60
    return diff
}

const weeklyReport = computed(() => {
    const days = data.value?.trend7 || []
    const valid = days.filter((day: any) => Number(day.score) > 0)
    const totalHours = valid.reduce((sum: number, day: any) => sum + Number(day.hours || 0), 0)
    const deepMinutes = valid.reduce((sum: number, day: any) => sum + Number(day.deep || 0), 0)
    const best = valid.slice().sort((a: any, b: any) => Number(b.score) - Number(a.score))[0] || null
    const worst = valid.slice().sort((a: any, b: any) => Number(a.score) - Number(b.score))[0] || null
    return {
        deepRate: totalHours > 0 ? Math.round((deepMinutes * 100) / (totalHours * 60)) : 0,
        best,
        worst
    }
})

function barHeight(day: any) {
    const hours = Number(day?.hours || 0)
    if (hours <= 0) return 4
    return Math.max(8, Math.round(Math.min(1, hours / 9) * 100))
}

function barColor(day: any) {
    const score = Number(day?.score || 0)
    if (!score) return 'var(--fill)'
    const color = scoreColor(score)
    return `linear-gradient(180deg, ${color} 0%, ${color}88 100%)`
}

const badges = computed(() => {
    const d = data.value
    if (!d) return []
    const valid = (d.trend7 || []).filter((day: any) => Number(day.score) > 0)
    const streak = Number(d.streakDays || 0)
    const earlyCount = valid.filter((day: any) => {
        const bed = Number(day.bedMinutes || 0)
        return bed > 6 * 60 && bed <= 23 * 60
    }).length
    const deepRate = night.value?.deepRate || 0
    const ritualDone = d.rituals.total > 0 && d.rituals.doneCount >= d.rituals.total
    return [
        {
            key: 'record',
            name: '记录新星',
            desc: '完成首次睡眠记录',
            icon: 'checkCircle',
            unlocked: d.recent.length > 0 || valid.length > 0,
            progress: d.recent.length > 0 ? 100 : 0
        },
        {
            key: 'streak7',
            name: '连续 7 天',
            desc: '连续记录 7 天',
            icon: 'fire',
            unlocked: streak >= 7,
            progress: Math.min(100, Math.round((streak * 100) / 7))
        },
        {
            key: 'streak30',
            name: '坚持 30 天',
            desc: '连续记录 30 天',
            icon: 'bolt',
            unlocked: streak >= 30,
            progress: Math.min(100, Math.round((streak * 100) / 30))
        },
        {
            key: 'early',
            name: '早睡达人',
            desc: '近 7 天有 3 天 23 点前入睡',
            icon: 'moon',
            unlocked: earlyCount >= 3,
            progress: Math.min(100, Math.round((earlyCount * 100) / 3))
        },
        {
            key: 'deep',
            name: '深睡达人',
            desc: '单晚深睡占比达到 20%',
            icon: 'wave',
            unlocked: deepRate >= 20,
            progress: Math.min(100, Math.round((deepRate * 100) / 20))
        },
        {
            key: 'regular',
            name: '规律之星',
            desc: '睡眠规律性达到 85 分',
            icon: 'target',
            unlocked: d.regularity >= 85,
            progress: Math.min(100, d.regularity)
        },
        {
            key: 'full',
            name: '周报全勤',
            desc: '一周记录满 7 天',
            icon: 'calendar',
            unlocked: d.weekly.recordDays >= 7,
            progress: Math.min(100, Math.round(((d.weekly.recordDays || 0) * 100) / 7))
        },
        {
            key: 'ritual',
            name: '仪式大师',
            desc: '完成今日全部睡前仪式',
            icon: 'sparkle',
            unlocked: ritualDone,
            progress: d.rituals.progress
        }
    ]
})

const unlockedBadges = computed(() => badges.value.filter((badge) => badge.unlocked))

const nextBadge = computed(
    () => badges.value.filter((badge) => !badge.unlocked).sort((a, b) => b.progress - a.progress)[0] || null
)

function shiftClock(value: string, minutes: number) {
    const [hour, minute] = (value || '22:30').split(':').map(Number)
    if (Number.isNaN(hour) || Number.isNaN(minute)) return value
    const total = (((hour * 60 + minute + minutes) % 1440) + 1440) % 1440
    return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`
}

const prescriptionSteps = computed(() => {
    const d = data.value
    if (!d) return []
    const latency = Number(d.bedtime.latencyMinutes || 0)
    const debt = Number(d.sleepDebt.hours || 0)
    const deepRate = night.value?.deepRate || 0
    return [
        {
            key: 'wind',
            time: shiftClock(d.bedtime.remindTime, -30),
            title: debt > 2 ? '提前 30 分钟放下手机' : '调暗灯光，放下手机',
            sub: `为 ${d.bedtime.remindTime} 就寝留出缓冲`,
            icon: 'moon'
        },
        {
            key: 'body',
            time: shiftClock(d.bedtime.remindTime, -10),
            title: latency > 30 ? '4-7-8 呼吸练习 3 组' : deepRate < 20 ? '温水泡脚或淋浴' : '拉伸放松 5 分钟',
            sub: latency > 30 ? '帮助缩短入睡时间' : '降低核心体温，加深睡眠',
            icon: latency > 30 ? 'wave' : 'heart'
        },
        {
            key: 'sound',
            time: d.bedtime.targetSleepTime,
            title: '播放 15 分钟白噪音',
            sub: `目标 ${d.bedtime.targetSleepTime} 前入睡`,
            icon: 'headphone'
        }
    ]
})

const prescriptionDoneCount = computed(
    () => prescriptionSteps.value.filter((step) => prescriptionDone.value.includes(step.key)).length
)

const prescriptionProgress = computed(() =>
    prescriptionSteps.value.length ? Math.round((prescriptionDoneCount.value * 100) / prescriptionSteps.value.length) : 0
)

function isPrescriptionDone(key: string) {
    return prescriptionDone.value.includes(key)
}

function todayKey() {
    const now = new Date()
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

function loadPrescription() {
    try {
        const raw = localStorage.getItem(PRESCRIPTION_KEY)
        if (!raw) return
        const saved = JSON.parse(raw)
        if (saved?.date === todayKey() && Array.isArray(saved.done)) {
            prescriptionDone.value = saved.done
        }
    } catch (error) {
        // 忽略损坏的本地数据
    }
}

function savePrescription() {
    try {
        localStorage.setItem(PRESCRIPTION_KEY, JSON.stringify({ date: todayKey(), done: prescriptionDone.value }))
    } catch (error) {
        // 忽略隐私模式下的存储异常
    }
}

function togglePrescription(key: string) {
    const index = prescriptionDone.value.indexOf(key)
    if (index >= 0) {
        prescriptionDone.value.splice(index, 1)
    } else {
        prescriptionDone.value.push(key)
    }
    savePrescription()
}

const moodPoints = computed(() =>
    (data.value?.moodTrend || []).filter((item: any) => Number(item.score) > 0 && Number(item.mood) > 0)
)

const moodSamples = computed(() => moodPoints.value.length)

const moodGroups = computed(() =>
    [1, 2, 3, 4, 5].map((level) => {
        const points = moodPoints.value.filter((item: any) => Number(item.mood) === level)
        const avgScore = points.length
            ? Math.round(points.reduce((sum: number, item: any) => sum + Number(item.score), 0) / points.length)
            : 0
        return { level, label: moodLabel(level), count: points.length, avgScore }
    })
)

const moodUnlocked = computed(() => moodSamples.value >= 3)

const moodCorrelation = computed(() => {
    const points = moodPoints.value
    const total = points.length
    if (total < 3) return 0
    const avgMood = points.reduce((sum: number, item: any) => sum + Number(item.mood), 0) / total
    const avgScore = points.reduce((sum: number, item: any) => sum + Number(item.score), 0) / total
    let covariance = 0
    let varianceMood = 0
    let varianceScore = 0
    points.forEach((item: any) => {
        const moodDiff = Number(item.mood) - avgMood
        const scoreDiff = Number(item.score) - avgScore
        covariance += moodDiff * scoreDiff
        varianceMood += moodDiff * moodDiff
        varianceScore += scoreDiff * scoreDiff
    })
    if (!varianceMood || !varianceScore) return 0
    return covariance / Math.sqrt(varianceMood * varianceScore)
})

const moodInsight = computed(() => {
    if (!moodUnlocked.value) return null
    const highGroups = moodGroups.value.filter((group) => group.level >= 4)
    const lowGroups = moodGroups.value.filter((group) => group.level <= 2)
    const highCount = highGroups.reduce((sum, group) => sum + group.count, 0)
    const lowCount = lowGroups.reduce((sum, group) => sum + group.count, 0)
    if (highCount > 0 && lowCount > 0) {
        const highAvg = highGroups.reduce((sum, group) => sum + group.avgScore * group.count, 0) / highCount
        const lowAvg = lowGroups.reduce((sum, group) => sum + group.avgScore * group.count, 0) / lowCount
        const diff = Math.round(highAvg - lowAvg)
        if (diff > 0) {
            return { tone: 'good', text: `心情放松的早晨，睡眠评分平均高 ${diff} 分` }
        }
        if (diff < 0) {
            return { tone: 'warn', text: '心情与睡眠评分的关联还不明显，继续记录更多样本' }
        }
        return { tone: 'neutral', text: '心情与睡眠评分基本持平' }
    }
    return { tone: 'neutral', text: `已积累 ${moodSamples.value} 组样本，继续记录能看到更清晰的趋势` }
})

function animateCounters() {
    cancelAnimationFrame(counterFrame)
    const d = data.value
    if (!d) return
    const targets = {
        score: night.value?.score || 0,
        avgHours: Number(d.weekly?.avgHours || 0),
        avgScore: Number(d.weekly?.avgScore || 0),
        streak: Number(d.streakDays || 0)
    }
    const start = performance.now()
    const duration = 900
    const step = (now: number) => {
        const progress = Math.min(1, (now - start) / duration)
        const eased = 1 - Math.pow(1 - progress, 3)
        counters.score = Math.round(targets.score * eased)
        counters.avgHours = Math.round(targets.avgHours * eased * 10) / 10
        counters.avgScore = Math.round(targets.avgScore * eased)
        counters.streak = Math.round(targets.streak * eased)
        if (progress < 1) {
            counterFrame = requestAnimationFrame(step)
        }
    }
    counterFrame = requestAnimationFrame(step)
}

function askButler(question: { key: string }) {
    butlerAnswer.value = butlerReply(question.key)
}

function butlerReply(key: string) {
    const d = data.value
    if (!d) return '等数据加载完成后我再回答你。'
    if (key === 'bedtime') {
        return `建议 ${d.bedtime.remindTime} 放下手机，预留 ${d.bedtime.latencyMinutes} 分钟入睡缓冲，目标 ${d.bedtime.targetSleepTime} 前睡着。`
    }
    if (key === 'debt') {
        return d.sleepDebt.hours > 0
            ? `近 7 天累计欠睡 ${d.sleepDebt.hours}h。今晚和明晚各提前 30 分钟，比一次睡太久更有效。`
            : '目前没有明显睡眠负债，保持固定作息即可。'
    }
    if (key === 'deep') {
        const deepRate = night.value?.deepRate ?? 0
        return deepRate < 20
            ? `昨晚深睡占比 ${deepRate}%，低于理想 20-25%。睡前热水澡、把室温降到 18-20℃ 会有帮助。`
            : `昨晚深睡占比 ${deepRate}%，状态不错。继续保持睡前 1 小时低刺激。`
    }
    return `本周平均 ${d.weekly.avgHours}h、评分 ${d.weekly.avgScore} 分，规律性 ${d.regularity} 分。${
        d.regularity >= 70 ? '整体节奏稳定，继续保持。' : '建议先固定入睡时间，这是提升评分最快的一步。'
    }`
}

function runTip(tip: ButlerTip) {
    if (tip.action === 'morning') {
        openMorning()
        return
    }
    if (tip.path) {
        router.push(tip.path)
    }
}

function handleDock(item: { key: string }) {
    if (item.key === 'sleep') {
        startSleep()
        return
    }
    if (item.key === 'record') {
        recordOpen.value = true
        return
    }
    if (item.key === 'assessment') {
        router.push('/assessments')
        return
    }
    router.push('/help')
}

function loadLayout() {
    try {
        const raw = localStorage.getItem(LAYOUT_KEY)
        if (!raw) return
        const saved = JSON.parse(raw)
        if (Array.isArray(saved.order)) {
            const valid = saved.order.filter((key: string) => DEFAULT_ORDER.includes(key))
            layout.order = [...valid, ...DEFAULT_ORDER.filter((key) => !valid.includes(key))]
        }
        if (Array.isArray(saved.hidden)) {
            layout.hidden = saved.hidden.filter((key: string) => DEFAULT_ORDER.includes(key))
        }
    } catch (error) {
        // 布局数据损坏时回退默认值
    }
}

function saveLayout() {
    try {
        localStorage.setItem(LAYOUT_KEY, JSON.stringify({ order: layout.order, hidden: layout.hidden }))
    } catch (error) {
        // 忽略隐私模式下的存储异常
    }
}

function cardStyle(key: string) {
    const index = Math.max(0, layout.order.indexOf(key))
    return {
        order: String(index),
        animationDelay: `${Math.min(index, 10) * 40}ms`
    }
}

function toggleLayoutEdit() {
    layoutEditing.value = !layoutEditing.value
    dragKey.value = ''
    dragOverKey.value = ''
}

function resetLayout() {
    layout.order = [...DEFAULT_ORDER]
    layout.hidden = []
    saveLayout()
    toast.success('已恢复默认布局')
}

function toggleCard(key: string) {
    const index = layout.hidden.indexOf(key)
    if (index >= 0) {
        layout.hidden.splice(index, 1)
    } else {
        layout.hidden.push(key)
    }
    saveLayout()
}

function onDragStart(key: string, event: DragEvent) {
    if (!layoutEditing.value) return
    dragKey.value = key
    if (event.dataTransfer) {
        event.dataTransfer.effectAllowed = 'move'
        event.dataTransfer.setData('text/plain', key)
    }
}

function onDragOver(key: string) {
    if (layoutEditing.value && dragKey.value && dragKey.value !== key) {
        dragOverKey.value = key
    }
}

function onDrop(key: string) {
    if (!layoutEditing.value || !dragKey.value || dragKey.value === key) {
        dragKey.value = ''
        dragOverKey.value = ''
        return
    }
    const from = layout.order.indexOf(dragKey.value)
    const to = layout.order.indexOf(key)
    if (from < 0 || to < 0) return
    const next = [...layout.order]
    next.splice(from, 1)
    next.splice(to, 0, dragKey.value)
    layout.order = next
    dragKey.value = ''
    dragOverKey.value = ''
    saveLayout()
}

function onDragEnd() {
    dragKey.value = ''
    dragOverKey.value = ''
}

function energyLabel(value: number) {
    return energyOptions.find((item) => item.value === value)?.label || '一般'
}

function moodLabel(value: number) {
    return moodOptions.find((item) => item.value === value)?.label || '平静'
}

function openMorning() {
    const current = data.value?.morningCheckin
    morningForm.energy = current?.energy || 4
    morningForm.mood = current?.mood || 4
    morningForm.note = current?.note || ''
    morningOpen.value = true
}

async function saveMorning() {
    morningSaving.value = true
    try {
        await workspaceApi.morningCheckin({
            energy: morningForm.energy,
            mood: morningForm.mood,
            note: morningForm.note.trim() || undefined
        })
        toast.success('晨间状态已记录')
        morningOpen.value = false
        await load(false)
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        morningSaving.value = false
    }
}

async function toggleRitual(item: any) {
    if (ritualPending.value) return
    ritualPending.value = true
    try {
        await workspaceApi.toggleRitual(item.key)
        await load(false)
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        ritualPending.value = false
    }
}

function duration(minutes: number) {
    return `${Math.floor(minutes / 60)}h${minutes % 60}m`
}

function scoreColor(score: number) {
    if (score >= 75) return '#5E5CE6'
    if (score >= 60) return '#B26A00'
    return '#FF3B30'
}

function levelDotColor(score: number) {
    if (score >= 85) return '#34C759'
    if (score >= 75) return '#5E5CE6'
    if (score >= 60) return '#FF9500'
    return '#FF3B30'
}

async function load(animate = true) {
    try {
        data.value = await sleepApi.home()
        if (animate) {
            animateCounters()
            await nextTick()
            requestAnimationFrame(() => {
                heroIn.value = true
            })
        }
    } catch (error: any) {
        toast.error(error.message)
    }
}

async function checkinNext() {
    const plan = data.value?.plan
    if (!plan) return
    const next = plan.todayTasks.find((task: any) => !task.done)
    if (!next) {
        toast.success('今天的任务已经全部完成')
        return
    }
    checking.value = true
    try {
        await planApi.checkin(next.id)
        toast.success('打卡成功，继续保持')
        await load(false)
    } catch (error: any) {
        toast.error(error.message)
    } finally {
        checking.value = false
    }
}

function startSleep() {
    const first = recommends.value.find((item: any) => item.resultType === 'sound')
    router.push(first ? `/player/${first.id}?play=1` : '/sounds')
}

function refreshRecommend() {
    if (!data.value?.recommends?.length) return
    recommendOffset.value = (recommendOffset.value + 1) % data.value.recommends.length
}

function openRecommend(item: any) {
    if (item.resultType === 'sound') {
        router.push(`/player/${item.id}?play=1`)
    } else {
        router.push(`/articles/${item.id}`)
    }
}

onMounted(() => {
    loadLayout()
    loadPrescription()
    clockTimer = window.setInterval(() => {
        clock.value = Date.now()
    }, 30000)
    load()
})

onBeforeUnmount(() => {
    cancelAnimationFrame(counterFrame)
    window.clearInterval(clockTimer)
})
</script>

<style scoped>
.metrics {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 16px;
    margin-bottom: 24px;
}

.metric-card {
    padding: 17px 20px;
    border-radius: 16px;
}

.metric-label-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--muted);
    font-size: 12px;
}

.metric-value-row {
    margin-top: 10px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 8px;
}

.metric-value {
    display: flex;
    align-items: baseline;
    gap: 6px;
}

.metric-value strong {
    font-size: 26px;
    font-weight: 600;
    line-height: 1.2;
    letter-spacing: -0.02em;
}

.metric-value span {
    color: var(--muted);
    font-size: 12px;
    white-space: nowrap;
}

.delta {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    color: var(--success-deep);
    font-size: 11px;
}

.delta.down {
    color: var(--danger);
}

.task-progress {
    flex: 1;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.task-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.main-grid {
    display: flex;
    gap: 20px;
    align-items: flex-start;
}

.left-col {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.right-col {
    width: 368px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    gap: 20px;
}

.overview-card {
    padding: 24px;
    border-radius: 18px;
}

.overview-body {
    display: flex;
    gap: 32px;
    padding-top: 20px;
}

.ring-side {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
}

.ring-note {
    font-size: 11px;
    color: var(--muted);
}

.overview-data {
    flex: 1;
    min-width: 0;
}

.time-metrics {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
}

.time-item {
    display: flex;
    flex-direction: column;
    gap: 3px;
}

.time-item .label {
    color: var(--muted);
    font-size: 11px;
}

.time-item strong {
    font-size: 20px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.stage-section {
    padding-top: 24px;
}

.stage-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    color: var(--muted);
    font-size: 11px;
    margin-bottom: 12px;
}

.stage-hint {
    color: var(--muted-2);
}

.stage-legend {
    display: flex;
    align-items: center;
    gap: 20px;
    padding-top: 12px;
    flex-wrap: wrap;
}

@media (max-width: 1360px) {
    .time-metrics {
        grid-template-columns: repeat(2, minmax(0, 1fr));
        row-gap: 16px;
    }
}

@media (max-width: 1100px) {
    .metrics {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 1180px) {
    .main-grid {
        flex-direction: column;
    }

    .right-col {
        width: 100%;
    }
}

.stage-legend span {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.stage-legend i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
}

.chart-card,
.records-card {
    padding: 20px 24px;
    border-radius: 18px;
}

.legend {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.legend i {
    display: inline-block;
}

.line-brand {
    width: 16px;
    height: 2px;
    background: var(--brand);
}

.line-dash {
    width: 16px;
    height: 1px;
    background: var(--muted-2);
}

.chart-card {
    padding-bottom: 16px;
}

.record-head,
.record-row {
    display: grid;
    grid-template-columns: minmax(76px, 1.5fr) minmax(46px, 0.9fr) minmax(42px, 0.8fr) minmax(34px, 0.6fr) minmax(56px, 1.1fr) 40px;
    align-items: center;
    column-gap: 8px;
    padding: 0 12px;
}

.record-head {
    margin-top: 12px;
    height: 36px;
    background: var(--fill-2);
    border-radius: 8px;
    color: var(--muted);
    font-size: 10.5px;
    font-weight: 600;
    white-space: nowrap;
}

.record-row {
    width: 100%;
    height: 52px;
    border-bottom: 1px solid var(--line-2);
    text-align: left;
    font-size: 13px;
}

.record-row:last-child {
    border-bottom: none;
}

.record-row:hover {
    background: var(--fill-2);
}

.col-date {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.col-duration,
.col-bed {
    white-space: nowrap;
}

.col-score {
    display: flex;
    align-items: center;
    gap: 6px;
}

.col-score b {
    font-weight: 600;
}

.level-dot {
    width: 6px;
    height: 6px;
    border-radius: 999px;
}

.col-stage {
    min-width: 0;
}

.col-action {
    color: var(--brand);
    font-size: 12px;
    text-align: right;
    white-space: nowrap;
}

.plan-card {
    padding: 20px;
    border-radius: 18px;
}

.plan-title {
    margin-top: 10px;
    font-size: 16px;
    font-weight: 600;
}

.plan-progress {
    margin-top: 12px;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.plan-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.task-list {
    margin-top: 16px;
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.task-list li {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 12px;
    color: var(--ink);
}

.task-list li span.done {
    color: var(--muted);
}

.task-done {
    color: var(--success);
}

.task-todo {
    color: var(--muted-2);
}

.plan-btn {
    margin-top: 16px;
}

.plan-empty {
    margin: 12px 0 14px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.quick-card,
.recommend-card {
    padding: 20px;
    border-radius: 18px;
}

.quick-grid {
    margin-top: 12px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
}

.quick-item {
    height: 64px;
    border-radius: 12px;
    border: 1px solid var(--line);
    background: var(--fill-2);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 6px;
    font-size: 11px;
    color: var(--ink);
}

.quick-item:hover {
    border-color: var(--brand);
    background: var(--brand-soft-2);
}

.insight-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 20px;
    margin-bottom: 24px;
}

.insight-card,
.ritual-card,
.todo-card {
    padding: 20px;
    border-radius: 18px;
    display: flex;
    flex-direction: column;
}

.insight-badge {
    width: 28px;
    height: 28px;
    border-radius: 9px;
    background: var(--brand-soft);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.debt-block {
    margin-top: 16px;
}

.debt-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 11px;
    color: var(--muted);
}

.debt-level {
    color: var(--success-deep);
    font-weight: 600;
}

.debt-level.warn {
    color: var(--warn-deep);
}

.debt-value {
    margin-top: 6px;
    display: flex;
    align-items: baseline;
    gap: 6px;
}

.debt-value strong {
    font-size: 34px;
    font-weight: 600;
    letter-spacing: -0.03em;
    line-height: 1.1;
}

.debt-value span {
    color: var(--muted);
    font-size: 12px;
}

.debt-bar {
    margin-top: 10px;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.debt-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #3C3A8F, #7A78E8);
}

.debt-hint {
    margin-top: 6px;
    color: var(--muted-2);
    font-size: 10px;
}

.insight-split {
    margin-top: 16px;
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
}

.split-item {
    padding: 10px 12px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line-2);
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.split-label {
    color: var(--muted);
    font-size: 10px;
}

.split-item strong {
    font-size: 18px;
    font-weight: 600;
}

.split-item strong i {
    margin-left: 2px;
    font-size: 10px;
    font-style: normal;
    font-weight: 400;
    color: var(--muted);
}

.split-hint {
    color: var(--muted-2);
    font-size: 10px;
}

.insight-tip {
    width: 100%;
    margin-top: 14px;
    padding: 10px 12px;
    border-radius: 12px;
    background: var(--brand-soft-2);
    color: var(--brand-dark);
    display: flex;
    align-items: center;
    gap: 8px;
    text-align: left;
    font-size: 11px;
    line-height: 1.5;
}

.insight-tip span {
    flex: 1;
}

.insight-tip.warn {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.insight-tip.good {
    background: var(--success-soft);
    color: var(--success-deep);
}

.milestone {
    margin-top: auto;
    padding-top: 14px;
}

.milestone-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 11px;
}

.milestone-streak {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    color: var(--ink-2);
    font-weight: 600;
}

.milestone-bar {
    margin-top: 8px;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.milestone-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #FF9500, #FFB340);
}

.ritual-progress {
    margin-top: 14px;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.ritual-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
    transition: width 0.25s ease;
}

.ritual-list {
    margin-top: 12px;
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.ritual-item {
    width: 100%;
    height: 38px;
    padding: 0 10px;
    border-radius: 10px;
    border: 1px solid var(--line);
    background: var(--card);
    display: flex;
    align-items: center;
    gap: 9px;
    font-size: 12px;
    color: var(--ink-2);
    text-align: left;
    transition: background 0.15s, border-color 0.15s;
}

.ritual-item:hover {
    border-color: var(--brand);
}

.ritual-item.done {
    background: var(--success-soft);
    border-color: transparent;
    color: var(--muted);
}

.ritual-check {
    width: 18px;
    height: 18px;
    border-radius: 999px;
    border: 1px solid var(--muted-2);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    color: transparent;
    flex-shrink: 0;
}

.ritual-item.done .ritual-check {
    background: var(--success);
    border-color: var(--success);
    color: #fff;
}

.ritual-icon {
    color: var(--muted);
}

.morning-box {
    margin-top: 14px;
    padding-top: 14px;
    border-top: 1px solid var(--line-2);
}

.morning-title {
    font-size: 12px;
    font-weight: 600;
}

.morning-result {
    margin-top: 8px;
    display: flex;
    gap: 18px;
    font-size: 11px;
    color: var(--muted);
}

.morning-result b {
    color: var(--ink);
    font-weight: 600;
}

.morning-note {
    margin-top: 6px;
    color: var(--ink-2);
    font-size: 11px;
    line-height: 1.5;
}

.morning-btn {
    margin-top: 10px;
    height: 34px;
}

.todo-badge {
    min-width: 22px;
    height: 22px;
    padding: 0 7px;
    border-radius: 999px;
    background: var(--brand);
    color: #fff;
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.next-appointment {
    width: 100%;
    margin-top: 14px;
    padding: 10px 12px;
    border-radius: 12px;
    background: linear-gradient(135deg, #3C3A8F, #7A78E8);
    color: #fff;
    display: flex;
    align-items: center;
    gap: 10px;
    text-align: left;
}

.appointment-when {
    padding: 2px 8px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.2);
    font-size: 10px;
    white-space: nowrap;
}

.appointment-main {
    flex: 1;
    font-size: 12px;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.next-appointment .app-icon {
    color: rgba(255, 255, 255, 0.8);
}

.todo-list {
    margin-top: 12px;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.todo-row {
    width: 100%;
    padding: 8px 10px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    gap: 10px;
    text-align: left;
}

.todo-row:hover {
    background: var(--fill-2);
}

.todo-icon {
    width: 30px;
    height: 30px;
    border-radius: 9px;
    background: var(--fill-2);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.todo-main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 1px;
}

.todo-title {
    font-size: 12px;
    font-weight: 600;
}

.todo-sub {
    font-size: 10px;
    color: var(--muted);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.todo-count {
    min-width: 20px;
    height: 20px;
    padding: 0 6px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.todo-empty {
    flex: 1;
    min-height: 140px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: var(--muted);
    font-size: 12px;
}

.continue-card {
    padding: 20px;
    border-radius: 18px;
}

.continue-item {
    width: 100%;
    margin-top: 12px;
    padding: 10px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line-2);
    display: flex;
    align-items: center;
    gap: 12px;
    text-align: left;
}

.continue-item:hover {
    border-color: var(--brand);
}

.continue-cover {
    width: 46px;
    height: 46px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
    flex-shrink: 0;
}

.continue-main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
}

.continue-title {
    font-size: 12px;
    font-weight: 600;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.continue-sub {
    font-size: 10px;
    color: var(--muted);
}

.continue-play {
    width: 32px;
    height: 32px;
    border-radius: 999px;
    background: var(--brand);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.mix-row {
    margin-top: 10px;
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
}

.mix-chip {
    height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 11px;
    display: inline-flex;
    align-items: center;
    gap: 4px;
}

.mix-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.recommend-scroll {
    display: flex;
    gap: 10px;
    overflow-x: auto;
    padding-bottom: 4px;
}

.recommend-card-item {
    flex: 0 0 132px;
    display: flex;
    flex-direction: column;
    gap: 5px;
    text-align: left;
}

.recommend-cover-lg {
    position: relative;
    height: 92px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: rgba(255, 255, 255, 0.92);
}

.recommend-play {
    position: absolute;
    right: 8px;
    bottom: 8px;
    width: 22px;
    height: 22px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.92);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.recommend-title-lg {
    font-size: 11px;
    font-weight: 600;
    line-height: 1.4;
    min-height: 30px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.recommend-sub-lg {
    font-size: 10px;
    color: var(--muted);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.modal-mask {
    position: fixed;
    inset: 0;
    z-index: 120;
    background: rgba(11, 11, 16, 0.45);
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 20px;
}

.morning-dialog {
    width: 520px;
    max-width: 100%;
    padding: 24px;
    border-radius: 20px;
    background: var(--card);
    box-shadow: var(--shadow-float);
}

.dialog-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
}

.dialog-title {
    font-size: 18px;
    font-weight: 600;
    letter-spacing: -0.01em;
}

.dialog-sub {
    margin-top: 6px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.dialog-close {
    width: 30px;
    height: 30px;
    border-radius: 999px;
    background: var(--fill);
    color: var(--muted);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.dialog-field {
    margin-top: 18px;
}

.scale-row {
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    gap: 8px;
    margin-top: 8px;
}

.scale-item {
    height: 56px;
    border-radius: 12px;
    border: 1px solid var(--line);
    background: var(--fill-2);
    color: var(--muted);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
    font-size: 10px;
}

.scale-item b {
    font-size: 15px;
    font-weight: 600;
    color: var(--ink);
}

.scale-item:hover {
    border-color: var(--brand);
}

.scale-item.active {
    border-color: var(--brand);
    background: var(--brand-soft);
    color: var(--brand);
}

.scale-item.active b {
    color: var(--brand);
}

.dialog-actions {
    margin-top: 22px;
    display: flex;
    justify-content: flex-end;
    gap: 10px;
}

/* ---------- 工作台 2.0：沉浸式 Hero 与 Bento 布局 ---------- */
.page.workbench {
    padding-bottom: 132px;
}

.hero {
    position: relative;
    overflow: hidden;
    margin-bottom: 22px;
    padding: 34px 36px;
    border-radius: 26px;
    color: var(--hero-text);
    background:
        radial-gradient(900px 420px at 8% -20%, rgba(129, 122, 255, 0.55), transparent 62%),
        radial-gradient(680px 380px at 100% 0%, rgba(94, 92, 230, 0.42), transparent 60%),
        linear-gradient(135deg, var(--hero-from) 0%, var(--hero-mid) 52%, var(--hero-to) 100%);
    box-shadow: 0 24px 60px rgba(38, 33, 88, 0.35);
    animation: heroIn 0.6s cubic-bezier(0.22, 0.8, 0.32, 1) both;
}

.hero-stars {
    position: absolute;
    inset: 0;
    pointer-events: none;
    opacity: 0.85;
    background-image:
        radial-gradient(1.6px 1.6px at 12% 24%, rgba(255, 255, 255, 0.9), transparent 60%),
        radial-gradient(1.2px 1.2px at 28% 68%, rgba(255, 255, 255, 0.55), transparent 60%),
        radial-gradient(1.8px 1.8px at 44% 18%, rgba(255, 255, 255, 0.75), transparent 60%),
        radial-gradient(1.2px 1.2px at 58% 78%, rgba(255, 255, 255, 0.45), transparent 60%),
        radial-gradient(1.4px 1.4px at 71% 32%, rgba(255, 255, 255, 0.7), transparent 60%),
        radial-gradient(1px 1px at 84% 62%, rgba(255, 255, 255, 0.5), transparent 60%),
        radial-gradient(1.6px 1.6px at 92% 22%, rgba(255, 255, 255, 0.6), transparent 60%);
}

.hero-glow {
    position: absolute;
    border-radius: 50%;
    filter: blur(64px);
    pointer-events: none;
}

.glow-a {
    width: 320px;
    height: 320px;
    top: -150px;
    right: 14%;
    background: #6c63ff;
    opacity: 0.7;
}

.glow-b {
    width: 240px;
    height: 240px;
    bottom: -170px;
    left: 6%;
    background: #ff7ac6;
    opacity: 0.24;
}

.hero-inner {
    position: relative;
    display: flex;
    align-items: stretch;
    justify-content: space-between;
    gap: 40px;
}

.hero-main {
    flex: 1;
    min-width: 0;
}

.hero-eyebrow {
    display: flex;
    align-items: center;
    gap: 10px;
    color: var(--hero-muted);
    font-size: 12px;
}

.hero-date {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    height: 26px;
    padding: 0 11px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid rgba(255, 255, 255, 0.14);
    color: var(--hero-text);
    font-weight: 500;
}

.hero-date i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: #5be59b;
    box-shadow: 0 0 0 4px rgba(91, 229, 155, 0.18);
}

.hero-line {
    width: 26px;
    height: 1px;
    background: rgba(255, 255, 255, 0.22);
}

.hero-title {
    margin-top: 16px;
    font-size: 34px;
    line-height: 1.18;
    font-weight: 600;
    letter-spacing: -0.02em;
    color: var(--hero-text);
}

.hero-accent {
    color: #a8a5ff;
}

.hero-sub {
    margin-top: 10px;
    font-size: 13px;
    color: var(--hero-muted);
}

.hero-actions {
    margin-top: 22px;
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
}

.hero-cta {
    height: 44px;
    padding: 0 20px;
    border-radius: 999px;
    background: #fff;
    color: #211e45;
    font-size: 13px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 9px;
    box-shadow: 0 12px 30px rgba(0, 0, 0, 0.25);
    transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.hero-cta:hover {
    transform: translateY(-1px);
    box-shadow: 0 16px 38px rgba(0, 0, 0, 0.32);
}

.hero-cta-icon {
    width: 24px;
    height: 24px;
    border-radius: 999px;
    background: linear-gradient(135deg, #6c6ae8, #9a98ff);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.hero-ghost {
    height: 40px;
    padding: 0 16px;
    border-radius: 999px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    background: rgba(255, 255, 255, 0.08);
    color: var(--hero-text);
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    gap: 7px;
    backdrop-filter: blur(10px);
    transition: background 0.18s ease, border-color 0.18s ease;
}

.hero-ghost:hover {
    background: rgba(255, 255, 255, 0.14);
    border-color: rgba(255, 255, 255, 0.32);
}

.hero-metrics {
    margin-top: 26px;
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
    max-width: 720px;
}

.hero-metric {
    padding: 12px 14px;
    border-radius: 14px;
    background: rgba(255, 255, 255, 0.07);
    border: 1px solid rgba(255, 255, 255, 0.1);
    backdrop-filter: blur(8px);
}

.hm-label {
    display: block;
    color: var(--hero-muted);
    font-size: 11px;
}

.hm-value {
    margin-top: 5px;
    display: flex;
    align-items: baseline;
    gap: 4px;
}

.hm-value b {
    font-size: 24px;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.hm-value i {
    font-style: normal;
    font-size: 11px;
    color: var(--hero-muted);
}

.hm-foot {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    margin-top: 2px;
    color: var(--hero-muted);
    font-size: 10px;
}

.hm-foot.down {
    color: #ffb4ae;
}

.hero-side {
    width: 300px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    gap: 12px;
}

.hero-ring {
    position: relative;
    width: 168px;
    height: 168px;
    align-self: center;
}

.hero-ring-svg {
    width: 100%;
    height: 100%;
    transform: rotate(-90deg);
}

.hero-ring-track {
    fill: none;
    stroke: rgba(255, 255, 255, 0.12);
    stroke-width: 9;
}

.hero-ring-bar {
    fill: none;
    stroke: url(#heroRingGradient);
    stroke-width: 9;
    stroke-linecap: round;
    stroke-dasharray: 439.8;
    transition: stroke-dashoffset 1.1s cubic-bezier(0.22, 0.8, 0.32, 1);
    filter: drop-shadow(0 0 6px rgba(154, 152, 255, 0.55));
}

.hero-ring-center {
    position: absolute;
    inset: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 2px;
}

.hero-score {
    font-size: 44px;
    font-weight: 600;
    line-height: 1;
    letter-spacing: -0.03em;
}

.hero-score-label {
    font-size: 11px;
    color: var(--hero-muted);
}

.hero-score-tag {
    margin-top: 5px;
    height: 20px;
    padding: 0 9px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.14);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
}

.hero-bedtime {
    padding: 12px 14px;
    border-radius: 14px;
    background: rgba(255, 255, 255, 0.07);
    border: 1px solid rgba(255, 255, 255, 0.1);
}

.hb-head {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--hero-muted);
    font-size: 11px;
}

.hb-time {
    margin-top: 6px;
    display: flex;
    align-items: baseline;
    gap: 5px;
}

.hb-time b {
    font-size: 26px;
    font-weight: 600;
    letter-spacing: -0.02em;
}

.hb-time em {
    font-style: normal;
    font-size: 11px;
    color: var(--hero-muted);
}

.hb-time.passed {
    padding: 4px 0;
    font-size: 15px;
    color: #ffd9a8;
}

.hb-hint {
    margin-top: 3px;
    color: var(--hero-muted);
    font-size: 10px;
}

.hero-loading {
    min-height: 260px;
    display: flex;
    align-items: center;
}

.hero-load-line {
    height: 14px;
    margin-bottom: 16px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.12);
}

.hero-load-line.lg {
    height: 34px;
}

.hero-ring-loading {
    width: 168px;
    height: 168px;
    align-self: center;
    border-radius: 999px;
    border: 9px solid rgba(255, 255, 255, 0.12);
}

.bento-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin: 4px 2px 14px;
    flex-wrap: wrap;
}

.bento-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 14px;
    font-weight: 600;
}

.bento-sub {
    color: var(--muted);
    font-size: 11px;
    font-weight: 400;
}

.bento-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
}

.bento-tool {
    height: 30px;
    padding: 0 12px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 11px;
    display: inline-flex;
    align-items: center;
    gap: 6px;
    transition: border-color 0.15s ease, color 0.15s ease, background 0.15s ease;
}

.bento-tool:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.bento-tool.active {
    background: var(--brand);
    border-color: var(--brand);
    color: #fff;
}

.hidden-chips {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
}

.hidden-chip {
    height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px dashed var(--muted-2);
    background: transparent;
    color: var(--muted);
    font-size: 10px;
    display: inline-flex;
    align-items: center;
    gap: 4px;
}

.hidden-chip:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.bento {
    display: grid;
    grid-template-columns: repeat(12, minmax(0, 1fr));
    gap: 20px;
    align-items: stretch;
}

.workbench .insight-grid,
.workbench .main-grid,
.workbench .left-col,
.workbench .right-col {
    display: contents;
}

.span-4 {
    grid-column: span 4;
}

.span-5 {
    grid-column: span 5;
}

.span-7 {
    grid-column: span 7;
}

.span-8 {
    grid-column: span 8;
}

.bento-card {
    position: relative;
    min-width: 0;
    animation: bentoRise 0.5s cubic-bezier(0.22, 0.8, 0.32, 1) backwards;
    transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

@media (hover: hover) {
    .bento .card.bento-card:hover {
        transform: translateY(-2px);
        border-color: var(--line);
        box-shadow: var(--shadow-float);
    }

    .layout-editing .bento .card.bento-card:hover {
        transform: none;
        box-shadow: var(--shadow-card);
    }
}

.layout-editing .bento-card {
    padding-top: 42px;
    outline: 1px dashed var(--brand);
    outline-offset: 3px;
    cursor: grab;
}

.layout-editing .bento-card:active {
    cursor: grabbing;
}

.bento-card.dragging {
    opacity: 0.5;
}

.bento-card.drag-over {
    outline: 2px solid var(--brand);
    box-shadow: 0 0 0 4px var(--brand-soft);
}

.card-hide {
    position: absolute;
    top: 10px;
    right: 10px;
    z-index: 5;
    width: 24px;
    height: 24px;
    border-radius: 999px;
    background: var(--danger-soft);
    color: var(--danger);
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.drag-handle {
    position: absolute;
    top: 10px;
    left: 10px;
    z-index: 5;
    height: 22px;
    padding: 0 8px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    font-size: 10px;
    font-weight: 600;
    display: inline-flex;
    align-items: center;
    gap: 4px;
}

.butler-card {
    padding: 20px;
    display: flex;
    flex-direction: column;
}

.butler-badge {
    width: 28px;
    height: 28px;
    border-radius: 9px;
    background: linear-gradient(135deg, #6c6ae8, #9a98ff);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 6px 16px rgba(94, 92, 230, 0.35);
}

.butler-online {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    color: var(--success-deep);
    font-size: 10px;
}

.butler-online i {
    width: 6px;
    height: 6px;
    border-radius: 999px;
    background: var(--success);
    box-shadow: 0 0 0 3px var(--success-soft);
}

.butler-bubble-row {
    margin-top: 14px;
    display: flex;
    align-items: flex-start;
    gap: 9px;
}

.butler-avatar {
    width: 26px;
    height: 26px;
    border-radius: 999px;
    background: var(--brand-soft);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.butler-bubble {
    flex: 1;
    padding: 10px 12px;
    border-radius: 4px 12px 12px 12px;
    background: var(--brand-soft-2);
    color: var(--ink-2);
    font-size: 11px;
    line-height: 1.6;
}

.butler-tips {
    margin-top: 10px;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.butler-tips li {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 7px 9px;
    border-radius: 10px;
    cursor: pointer;
    transition: background 0.15s ease;
}

.butler-tips li:hover {
    background: var(--fill-2);
}

.butler-tip-icon {
    width: 24px;
    height: 24px;
    border-radius: 8px;
    background: var(--brand-soft);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.butler-tip-icon.warn {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.butler-tip-icon.good {
    background: var(--success-soft);
    color: var(--success-deep);
}

.butler-tip-text {
    flex: 1;
    font-size: 11px;
    line-height: 1.5;
    color: var(--ink-2);
}

.butler-questions {
    margin-top: 10px;
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
}

.butler-questions button {
    height: 26px;
    padding: 0 10px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--ink-2);
    font-size: 10px;
    transition: border-color 0.15s ease, color 0.15s ease;
}

.butler-questions button:hover {
    border-color: var(--brand);
    color: var(--brand);
}

.butler-answer {
    margin-top: 10px;
    padding: 9px 10px;
    border-radius: 10px;
    background: var(--fill-2);
    border: 1px solid var(--line-2);
    color: var(--ink-2);
    font-size: 11px;
    line-height: 1.6;
    display: flex;
    align-items: flex-start;
    gap: 7px;
}

.butler-answer .app-icon {
    margin-top: 2px;
    color: var(--brand);
}

.butler-answer span {
    flex: 1;
}

.butler-answer-close {
    color: var(--muted);
    display: inline-flex;
}

.dock {
    position: fixed;
    right: 28px;
    bottom: 26px;
    z-index: 40;
    display: flex;
    align-items: center;
    gap: 4px;
    padding: 6px;
    border-radius: 999px;
    background: rgba(18, 18, 26, 0.78);
    border: 1px solid rgba(255, 255, 255, 0.12);
    box-shadow: 0 18px 44px rgba(8, 8, 16, 0.35);
    backdrop-filter: blur(16px);
}

.dock-item {
    position: relative;
    width: 42px;
    height: 42px;
    border-radius: 999px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #e8e8f4;
    transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.dock-item:hover {
    background: rgba(255, 255, 255, 0.12);
    transform: translateY(-2px);
}

.dock-item.primary {
    background: linear-gradient(135deg, #6c6ae8, #9a98ff);
    color: #fff;
    box-shadow: 0 8px 20px rgba(108, 106, 232, 0.45);
}

.dock-label {
    position: absolute;
    bottom: calc(100% + 12px);
    left: 50%;
    transform: translateX(-50%) translateY(4px);
    padding: 4px 9px;
    border-radius: 8px;
    background: rgba(14, 14, 20, 0.92);
    color: #fff;
    font-size: 10px;
    white-space: nowrap;
    opacity: 0;
    pointer-events: none;
    transition: opacity 0.16s ease, transform 0.16s ease;
}

.dock-item:hover .dock-label {
    opacity: 1;
    transform: translateX(-50%) translateY(0);
}

/* ---------- 睡眠周报 ---------- */
.weekly-card {
    padding: 20px;
}

.weekly-badge {
    width: 28px;
    height: 28px;
    border-radius: 9px;
    background: linear-gradient(135deg, #6c6ae8, #ff7ac6);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 6px 16px rgba(108, 106, 232, 0.3);
}

.weekly-body {
    margin-top: 14px;
    display: grid;
    grid-template-columns: minmax(0, 0.92fr) minmax(0, 1.08fr);
    gap: 20px;
    align-items: stretch;
}

.weekly-summary {
    display: flex;
    flex-direction: column;
}

.weekly-score {
    display: flex;
    align-items: baseline;
    gap: 8px;
}

.weekly-score b {
    font-size: 38px;
    line-height: 1;
    font-weight: 600;
    letter-spacing: -0.03em;
}

.weekly-score span {
    color: var(--muted);
    font-size: 12px;
}

.weekly-stats {
    margin-top: 12px;
    display: flex;
    flex-direction: column;
    gap: 7px;
}

.weekly-stats span {
    display: flex;
    align-items: baseline;
    gap: 7px;
    color: var(--muted);
    font-size: 11px;
}

.weekly-stats i {
    width: 52px;
    flex-shrink: 0;
    font-style: normal;
}

.weekly-stats b {
    color: var(--ink);
    font-size: 13px;
    font-weight: 600;
}

.weekly-stats em {
    font-style: normal;
    font-size: 10px;
    color: var(--muted-2);
}

.weekly-stats em.down {
    color: var(--danger);
}

.weekly-best {
    margin-top: auto;
    padding-top: 10px;
    border-top: 1px dashed var(--line);
    display: flex;
    flex-direction: column;
    gap: 3px;
    color: var(--muted);
    font-size: 10.5px;
}

.weekly-best b {
    color: var(--ink-2);
}

.weekly-chart {
    position: relative;
    display: flex;
    align-items: flex-end;
    padding-bottom: 2px;
}

.weekly-bars {
    flex: 1;
    height: 146px;
    display: grid;
    grid-template-columns: repeat(7, minmax(0, 1fr));
    gap: 7px;
}

.weekly-bar-col {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
    gap: 5px;
}

.weekly-bar-hours {
    color: var(--muted-2);
    font-size: 9.5px;
}

.weekly-bar-track {
    flex: 1;
    width: 100%;
    border-radius: 8px;
    background: var(--fill-2);
    display: flex;
    align-items: flex-end;
    overflow: hidden;
}

.weekly-bar {
    width: 100%;
    border-radius: 7px 7px 3px 3px;
    transition: height 0.6s cubic-bezier(0.22, 0.8, 0.32, 1);
}

.weekly-day {
    color: var(--muted);
    font-size: 10px;
}

/* ---------- 成就徽章 ---------- */
.achievements-card {
    padding: 20px;
    display: flex;
    flex-direction: column;
}

.achieve-badge {
    width: 28px;
    height: 28px;
    border-radius: 9px;
    background: linear-gradient(135deg, #ffb340, #ff7ac6);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.badge-grid {
    margin-top: 14px;
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px 6px;
}

.badge-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
}

.badge-medal {
    width: 38px;
    height: 38px;
    border-radius: 999px;
    background: linear-gradient(135deg, #6c6ae8, #9a98ff);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 6px 14px rgba(108, 106, 232, 0.32);
    transition: transform 0.18s ease;
}

.badge-item:hover .badge-medal {
    transform: translateY(-2px);
}

.badge-item.locked .badge-medal {
    background: var(--fill);
    color: var(--muted-2);
    box-shadow: none;
}

.badge-name {
    color: var(--ink-2);
    font-size: 9.5px;
    text-align: center;
    white-space: nowrap;
}

.badge-item.locked .badge-name {
    color: var(--muted-2);
}

.badge-progress {
    margin-top: auto;
    padding-top: 14px;
}

.badge-progress-head {
    display: flex;
    justify-content: space-between;
    color: var(--muted);
    font-size: 10px;
}

.badge-progress-bar {
    margin-top: 6px;
    height: 5px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.badge-progress-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #6c6ae8, #9a98ff);
    transition: width 0.4s ease;
}

/* ---------- 今晚睡眠处方 ---------- */
.prescription-card {
    padding: 20px;
    display: flex;
    flex-direction: column;
}

.prescription-badge {
    width: 28px;
    height: 28px;
    border-radius: 9px;
    background: var(--brand-soft);
    color: var(--brand);
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.prescription-count {
    color: var(--muted);
    font-size: 11px;
}

.prescription-sub {
    margin-top: 8px;
    color: var(--muted);
    font-size: 11px;
}

.prescription-list {
    margin-top: 12px;
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.prescription-step {
    width: 100%;
    padding: 9px 10px;
    border-radius: 11px;
    border: 1px solid transparent;
    background: var(--fill-2);
    display: flex;
    align-items: center;
    gap: 9px;
    text-align: left;
    transition: background 0.15s ease, border-color 0.15s ease, opacity 0.15s ease;
}

.prescription-step:hover {
    border-color: var(--line);
}

.prescription-step.done {
    opacity: 0.62;
}

.step-check {
    width: 20px;
    height: 20px;
    border-radius: 999px;
    border: 1px solid var(--line);
    background: var(--card);
    color: var(--muted-2);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.prescription-step.done .step-check {
    background: var(--success-soft);
    border-color: transparent;
    color: var(--success-deep);
}

.step-time {
    width: 38px;
    flex-shrink: 0;
    color: var(--brand);
    font-size: 11px;
    font-weight: 600;
}

.step-main {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 1px;
}

.step-main b {
    color: var(--ink);
    font-size: 12px;
    font-weight: 500;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.step-main i {
    color: var(--muted);
    font-size: 10px;
    font-style: normal;
}

.step-icon {
    color: var(--muted-2);
    flex-shrink: 0;
}

.prescription-foot {
    margin-top: auto;
    padding-top: 14px;
    display: flex;
    align-items: center;
    gap: 12px;
}

.prescription-progress {
    flex: 1;
    height: 6px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.prescription-progress span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: linear-gradient(90deg, #6c6ae8, #9a98ff);
    transition: width 0.3s ease;
}

.prescription-cta {
    height: 32px;
    padding: 0 14px;
    border-radius: 9px;
    font-size: 11px;
}

/* ---------- 心情与睡眠 ---------- */
.mood-card {
    padding: 20px;
    display: flex;
    flex-direction: column;
}

.mood-badge {
    width: 28px;
    height: 28px;
    border-radius: 9px;
    background: linear-gradient(135deg, #34c759, #5e5ce6);
    color: #fff;
    display: inline-flex;
    align-items: center;
    justify-content: center;
}

.mood-insight {
    margin-top: 12px;
    padding: 9px 11px;
    border-radius: 10px;
    background: var(--brand-soft-2);
    color: var(--ink-2);
    font-size: 11px;
    line-height: 1.5;
    display: flex;
    align-items: center;
    gap: 7px;
}

.mood-insight .app-icon {
    color: var(--brand);
}

.mood-insight.good {
    background: var(--success-soft);
    color: var(--success-deep);
}

.mood-insight.warn {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.mood-insight.good .app-icon,
.mood-insight.warn .app-icon {
    color: inherit;
}

.mood-chart {
    margin-top: 14px;
    height: 150px;
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    gap: 10px;
    align-items: end;
}

.mood-col {
    height: 100%;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
    gap: 5px;
}

.mood-score {
    color: var(--ink-2);
    font-size: 11px;
    font-weight: 600;
}

.mood-bar-track {
    flex: 1;
    width: 100%;
    max-width: 44px;
    border-radius: 10px;
    background: var(--fill-2);
    display: flex;
    align-items: flex-end;
    overflow: hidden;
}

.mood-bar {
    width: 100%;
    border-radius: 9px 9px 4px 4px;
    background: linear-gradient(180deg, #7b79f2, #5e5ce6);
    transition: height 0.6s cubic-bezier(0.22, 0.8, 0.32, 1);
}

.mood-bar.level-1 {
    background: linear-gradient(180deg, #c7c5ff, #7b79f2);
}

.mood-bar.level-2 {
    background: linear-gradient(180deg, #b9b8f5, #8e8cf0);
}

.mood-bar.level-4 {
    background: linear-gradient(180deg, #8ed9a6, #34c759);
}

.mood-bar.level-5 {
    background: linear-gradient(180deg, #5be59b, #34c759);
}

.mood-face {
    color: var(--ink-2);
    font-size: 10px;
}

.mood-count {
    color: var(--muted-2);
    font-size: 9px;
}

.mood-foot {
    margin-top: 10px;
    color: var(--muted);
    font-size: 10px;
}

.mood-foot i {
    margin-left: 4px;
    color: var(--brand);
    font-style: normal;
}

.mood-empty {
    margin-top: 14px;
    display: flex;
    align-items: center;
    gap: 18px;
}

.mood-empty-visual {
    width: 92px;
    height: 84px;
    padding: 0 4px;
    border-radius: 10px;
    background: var(--fill-2);
    display: flex;
    align-items: flex-end;
    gap: 4px;
}

.mood-empty-visual span {
    flex: 1;
    border-radius: 4px 4px 0 0;
    background: linear-gradient(180deg, var(--muted-2), var(--line));
    opacity: 0.6;
}

.mood-empty-copy p {
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.mood-empty-copy .btn {
    margin-top: 8px;
    height: 30px;
    padding: 0 12px;
    border-radius: 8px;
    font-size: 11px;
}

@keyframes heroIn {
    from {
        opacity: 0;
        transform: translateY(12px);
    }
    to {
        opacity: 1;
        transform: none;
    }
}

@keyframes bentoRise {
    from {
        opacity: 0;
        transform: translateY(14px);
    }
    to {
        opacity: 1;
        transform: none;
    }
}

@media (max-width: 1360px) {
    .insight-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .todo-card {
        grid-column: span 2;
    }

    .bento {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .span-4,
    .span-5,
    .span-7,
    .span-8 {
        grid-column: auto;
    }

    .bento .records-card {
        grid-column: 1 / -1;
    }

    .weekly-body {
        grid-template-columns: minmax(0, 1fr);
        gap: 14px;
    }

    .weekly-bars {
        height: 118px;
    }

    .hero-title {
        font-size: 30px;
    }

    .hero-side {
        width: 260px;
    }
}

@media (max-width: 1180px) {
    .insight-grid {
        grid-template-columns: minmax(0, 1fr);
    }

    .todo-card {
        grid-column: auto;
    }

    .hero-inner {
        flex-direction: column;
        gap: 24px;
    }

    .hero-side {
        width: 100%;
        flex-direction: row;
        align-items: center;
        justify-content: flex-start;
        gap: 20px;
    }

    .hero-ring {
        align-self: auto;
    }

    .hero-metrics {
        max-width: none;
    }
}

@media (max-width: 1366px) {
    .right-col {
        width: 330px;
    }
}

@media (max-width: 900px) {
    .bento {
        grid-template-columns: minmax(0, 1fr);
    }

    .hero {
        padding: 26px 22px;
        border-radius: 22px;
    }

    .hero-title {
        font-size: 26px;
    }

    .hero-metrics {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .hero-side {
        flex-direction: column;
        align-items: flex-start;
    }

    .bento-sub {
        display: none;
    }

    .dock {
        right: 16px;
        bottom: 16px;
    }
}

@media (max-width: 700px) {
    .record-head,
    .record-row {
        grid-template-columns: minmax(78px, 1.4fr) minmax(46px, 0.8fr) minmax(34px, 0.6fr) minmax(48px, 1fr) 36px;
        column-gap: 6px;
    }

    .col-bed {
        display: none;
    }

    .badge-grid {
        gap: 10px 4px;
    }

    .mood-empty {
        flex-direction: column;
        align-items: flex-start;
        gap: 12px;
    }
}
</style>
