<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">趋势分析</h1>
                <p class="page-sub">观察睡眠指标随时间的变化，识别可改善的环节</p>
            </div>
            <div class="row gap-10">
                <div class="period-switch">
                    <button
                        v-for="option in periods"
                        :key="option"
                        class="period-tab"
                        :class="{ active: period === option }"
                        @click="period = option"
                    >
                        {{ option }} 天
                    </button>
                </div>
                <button class="btn btn-ghost" @click="exportPdf">
                    <AppIcon name="download" :size="15" />导出报告
                </button>
            </div>
        </div>

        <div class="toolbar">
            <div class="tab-group">
                <button
                    v-for="tab in tabs"
                    :key="tab.key"
                    class="tab"
                    :class="{ active: metric === tab.key }"
                    @click="metric = tab.key"
                >
                    {{ tab.label }}
                </button>
            </div>
            <div class="sample-note">
                <AppIcon name="clock" :size="13" class="muted-2" />
                <span>样本 {{ validDays }} 天 · 更新于 {{ updatedAt }}</span>
            </div>
        </div>

        <div class="kpi-grid">
            <div class="card kpi">
                <div class="kpi-head">
                    <span>平均时长</span>
                    <AppIcon name="clock" :size="14" />
                </div>
                <strong class="kpi-value">{{ formatDuration(avgHours) }}</strong>
                <div class="kpi-foot">
                    <span class="kpi-delta" :class="hoursDelta >= 0 ? 'up' : 'down'">
                        <AppIcon :name="hoursDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(Math.round(hoursDelta * 60)) }} 分钟
                    </span>
                    <span>较上期</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>平均评分</span>
                    <AppIcon name="star" :size="14" />
                </div>
                <strong class="kpi-value">{{ avgScore }}</strong>
                <div class="kpi-foot">
                    <span class="kpi-delta" :class="scoreDelta >= 0 ? 'up' : 'down'">
                        <AppIcon :name="scoreDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(scoreDelta) }} 分
                    </span>
                    <span>较上期</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>睡眠效率</span>
                    <AppIcon name="target" :size="14" />
                </div>
                <strong class="kpi-value">{{ avgEfficiency }}<em>%</em></strong>
                <div class="kpi-foot">
                    <span class="kpi-delta" :class="efficiencyDelta >= 0 ? 'up' : 'down'">
                        <AppIcon :name="efficiencyDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(efficiencyDelta) }} 个百分点
                    </span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>深睡占比</span>
                    <AppIcon name="moon" :size="14" />
                </div>
                <strong class="kpi-value">{{ deepRateNow }}<em>%</em></strong>
                <div class="kpi-foot">
                    <span class="kpi-delta" :class="deepRateNow - deepRatePrev >= 0 ? 'up' : 'down'">
                        <AppIcon :name="deepRateNow - deepRatePrev >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(deepRateNow - deepRatePrev) }} 个百分点
                    </span>
                    <span>目标 ≥20%</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>作息规律度</span>
                    <AppIcon name="wave" :size="14" />
                </div>
                <strong class="kpi-value">{{ regularity }}</strong>
                <div class="kpi-foot">
                    <span class="kpi-delta" :class="regularityDelta >= 0 ? 'up' : 'down'">
                        <AppIcon :name="regularityDelta >= 0 ? 'arrowUp' : 'arrowDown'" :size="11" />
                        {{ Math.abs(regularityDelta) }} 分
                    </span>
                    <span>较上期</span>
                </div>
            </div>
            <div class="card kpi">
                <div class="kpi-head">
                    <span>7h 达标率</span>
                    <AppIcon name="check" :size="14" />
                </div>
                <strong class="kpi-value">{{ reachPercent }}<em>%</em></strong>
                <div class="kpi-foot">
                    <div class="kpi-bar"><span :style="{ width: `${reachPercent}%` }" /></div>
                    <span>{{ reachDays }}/{{ validDays }} 晚</span>
                </div>
            </div>
        </div>

        <section class="card panel chart-panel">
            <div class="panel-head">
                <div class="panel-title">
                    <h3>{{ currentTab.title }}</h3>
                    <p>近 {{ period }} 天 · 每日数值与上期走势对比</p>
                </div>
                <div class="legend-group">
                    <span class="legend"><i class="dot-brand" />本期</span>
                    <span class="legend"><i class="line-gray" />上期</span>
                    <span v-if="chartConfig.target" class="legend"><i class="line-dash" />目标 {{ currentTab.targetLabel }}</span>
                </div>
            </div>
            <CompareChart
                :items="chartItems"
                :previous="previousValues"
                :min="chartConfig.min"
                :max="chartConfig.max"
                :ticks="chartConfig.ticks"
                :target="chartConfig.target"
                :height="210"
            />
            <div class="chart-footer">
                <div class="foot-item">
                    <span>{{ extremeLabels[0] }}</span>
                    <strong>{{ displayValue(extremeItems[0]) }}</strong>
                    <em>{{ extremeItems[0] ? shortDate(extremeItems[0].date) : '—' }}</em>
                </div>
                <div class="foot-item">
                    <span>{{ extremeLabels[1] }}</span>
                    <strong>{{ displayValue(extremeItems[1]) }}</strong>
                    <em>{{ extremeItems[1] ? shortDate(extremeItems[1].date) : '—' }}</em>
                </div>
                <div class="foot-item">
                    <span>区间日均</span>
                    <strong>{{ avgDisplay }}</strong>
                    <em>{{ validDays }} 晚有效记录</em>
                </div>
                <div class="foot-item">
                    <span>较上期</span>
                    <strong :class="hoursDelta >= 0 ? 'foot-up' : 'foot-down'">
                        {{ hoursDelta >= 0 ? '+' : '' }}{{ Math.round(hoursDelta * 60) }} 分钟
                    </strong>
                    <em>平均睡眠时长</em>
                </div>
            </div>
        </section>

        <div class="grid-row cols-3">
            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>每日时长分布</h3>
                        <p>最近 7 晚 · 柱高代表睡眠小时数</p>
                    </div>
                    <span class="panel-sub">目标 7h</span>
                </div>
                <div class="bar-area">
                    <div class="bar-group">
                        <div class="target-line" :style="{ bottom: `${barTargetPct}%` }" />
                        <button
                            v-for="(item, index) in barItems"
                            :key="item.date"
                            class="bar-col"
                            @mouseenter="activeBar = index"
                            @mouseleave="activeBar = -1"
                        >
                            <span class="bar-value" :class="{ active: activeBar === index }">{{ item.hours || '—' }}</span>
                            <span
                                class="bar"
                                :class="{ active: activeBar === index, empty: !item.hours }"
                                :style="{ height: `${barHeight(item.hours)}px` }"
                            />
                        </button>
                    </div>
                    <div class="bar-axis">
                        <span v-for="(item, index) in barItems" :key="item.date" :class="{ active: activeBar === index }">
                            {{ item.week }}
                        </span>
                    </div>
                </div>
                <div class="panel-foot">
                    <span>平均 {{ barSummary.avg }} · 最高 {{ barSummary.max }}</span>
                    <span>达标 {{ barSummary.reach }}/7 晚</span>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>睡眠结构</h3>
                        <p>各阶段时长占比</p>
                    </div>
                    <span class="panel-sub">深睡 {{ deepRateNow }}%</span>
                </div>
                <div class="panel-body center-body">
                    <StageBar
                        :deep="stageTotals.deep"
                        :light="stageTotals.light"
                        :rem="stageTotals.rem"
                        :awake="stageTotals.awake"
                        :height="12"
                    />
                    <div class="stage-legend">
                        <div v-for="item in stageList" :key="item.name" class="stage-item">
                            <span class="stage-name"><i :style="{ background: item.color }" />{{ item.name }}</span>
                            <strong>{{ item.duration }}</strong>
                            <span class="stage-pct">{{ item.pct }}%</span>
                        </div>
                    </div>
                </div>
                <div class="stage-note" :class="deepRateNow >= 20 ? 'good' : 'warn'">
                    <AppIcon name="leaf" :size="13" />
                    <span>
                        {{
                            deepRateNow >= 20
                                ? `深睡高于 20% 理想线，恢复质量不错`
                                : validDays
                                  ? `距 20% 理想线还差 ${20 - deepRateNow} 个百分点`
                                  : '记录满 1 晚后生成结构分析'
                        }}
                    </span>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>睡眠效率</h3>
                        <p>有效睡眠 / 卧床时间</p>
                    </div>
                    <span class="tag" :class="avgEfficiency >= 90 ? 'tag-success' : 'tag-warn'">
                        {{ avgEfficiency >= 90 ? '优秀' : avgEfficiency >= 85 ? '良好' : '待改善' }}
                    </span>
                </div>
                <div class="panel-body efficiency-body">
                    <div class="eff-ring" :style="{ background: `conic-gradient(var(--brand) ${avgEfficiency}%, var(--fill) 0)` }">
                        <div class="eff-ring-inner">
                            <strong>{{ avgEfficiency }}<em>%</em></strong>
                            <span>平均效率</span>
                        </div>
                    </div>
                    <div class="eff-stats">
                        <div class="eff-row"><span>卧床时间</span><strong>{{ formatDuration(avgHours + avgLatency / 60) }}</strong></div>
                        <div class="eff-row"><span>入睡用时</span><strong>{{ avgLatency }} 分钟</strong></div>
                        <div class="eff-row"><span>夜间觉醒</span><strong>{{ avgWake.toFixed(1) }} 次</strong></div>
                    </div>
                </div>
                <div class="panel-foot">
                    <span>理想效率 ≥ 90%</span>
                    <span :class="efficiencyDelta >= 0 ? 'text-up' : 'text-down'">
                        {{ efficiencyDelta >= 0 ? '+' : '' }}{{ efficiencyDelta }} 个百分点
                    </span>
                </div>
            </section>
        </div>

        <div class="grid-row cols-rhythm">
            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>作息节律带</h3>
                        <p>最近 7 晚的实际睡眠区间</p>
                    </div>
                    <span class="legend"><i class="line-dash" />23:00 目标入睡线</span>
                </div>
                <div v-if="rhythmItems.length" class="rhythm-area">
                    <i class="rhythm-target" />
                    <div v-for="item in rhythmItems" :key="item.date" class="rhythm-row">
                        <span class="rhythm-label">{{ shortDate(item.date) }}</span>
                        <div class="rhythm-track">
                            <span class="rhythm-bar" :style="{ left: `${item.left}%`, width: `${item.width}%` }" :title="item.tip" />
                        </div>
                    </div>
                    <div class="rhythm-axis">
                        <span
                            v-for="(tick, index) in rhythmTicks"
                            :key="tick.label"
                            :class="{ first: index === 0, last: index === rhythmTicks.length - 1 }"
                            :style="{ left: `${tick.pct}%` }"
                        >
                            {{ tick.label }}
                        </span>
                    </div>
                </div>
                <div v-else class="empty-inline">近 7 天暂无可展示的作息记录</div>
                <div class="panel-foot">
                    <span>平均入睡 {{ formatBed(avgBed) }}</span>
                    <span>平均起床 {{ formatBed(avgBed + avgHours) }}</span>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>星期节奏</h3>
                        <p>各星期平均睡眠时长</p>
                    </div>
                    <span class="panel-sub">虚线为目标 7h</span>
                </div>
                <div class="weekday-chart">
                    <div class="weekday-plot">
                        <i class="weekday-target" :style="{ bottom: `${weekdayTargetPct}%` }" />
                        <div v-for="item in weekdayStats" :key="item.label" class="weekday-col">
                            <span
                                v-if="item.hours"
                                class="weekday-value"
                                :style="{ bottom: `calc(${item.height}% + 4px)` }"
                            >
                                {{ item.hours.toFixed(1) }}
                            </span>
                            <span
                                class="weekday-bar"
                                :class="{ weekend: item.weekend, best: item.best, empty: !item.hours }"
                                :style="{ height: `${item.height}%` }"
                                :title="item.title"
                            />
                        </div>
                    </div>
                    <div class="weekday-axis">
                        <span v-for="item in weekdayStats" :key="item.label" :class="{ weekend: item.weekend }">{{ item.label }}</span>
                    </div>
                </div>
                <div class="panel-foot">
                    <span>工作日 {{ workStats.hours ? formatDuration(workStats.hours) : '—' }}</span>
                    <span>周末 {{ restStats.hours ? formatDuration(restStats.hours) : '—' }}</span>
                </div>
            </section>
        </div>

        <div class="grid-row cols-3">
            <section class="card panel radar-panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>睡眠健康五维</h3>
                        <p>综合得分 {{ healthScore }} / 100</p>
                    </div>
                    <span class="tag" :class="healthScore >= 80 ? 'tag-success' : 'tag-warn'">{{ healthLevel }}</span>
                </div>
                <div class="radar-body">
                    <svg viewBox="0 0 220 196" class="radar">
                        <polygon v-for="(poly, index) in radarGrid" :key="`g${index}`" :points="poly" class="radar-grid" />
                        <line
                            v-for="(point, index) in radarAxes"
                            :key="`a${index}`"
                            :x1="radarSize.cx"
                            :y1="radarSize.cy"
                            :x2="point.x"
                            :y2="point.y"
                            class="radar-axis"
                        />
                        <polygon :points="radarDataPoly" class="radar-area" />
                        <circle v-for="(point, index) in radarPoints" :key="`d${index}`" :cx="point.x" :cy="point.y" r="2.6" class="radar-dot" />
                        <text
                            v-for="(label, index) in radarLabels"
                            :key="`l${index}`"
                            :x="label.x"
                            :y="label.y"
                            :text-anchor="label.anchor"
                            class="radar-label"
                        >
                            {{ label.text }}
                        </text>
                    </svg>
                    <div class="dim-list">
                        <div v-for="dim in healthDims" :key="dim.key" class="dim-row">
                            <div class="dim-head"><span>{{ dim.full }}</span><strong>{{ dim.score }}</strong></div>
                            <div class="dim-bar"><i :style="{ width: `${dim.score}%` }" /></div>
                        </div>
                    </div>
                </div>
                <div class="panel-foot">
                    <span>{{ healthAdvice }}</span>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>睡眠负债</h3>
                        <p>按每晚 7 小时目标累计</p>
                    </div>
                    <span class="debt-badge" :class="debtLevelClass">{{ debtLevel }}</span>
                </div>
                <div class="debt-top">
                    <strong>{{ totalDebtLabel }}</strong>
                    <span>本期累计缺口</span>
                </div>
                <div class="debt-bars">
                    <span
                        v-for="item in debtItems"
                        :key="item.date"
                        class="debt-bar"
                        :class="{ empty: item.empty }"
                        :style="{ height: `${item.height}%` }"
                        :title="item.title"
                    />
                </div>
                <div class="debt-axis"><span>区间开始</span><span>最近</span></div>
                <div class="panel-foot">
                    <span>平均每晚缺口 {{ avgDebtGap }} 分钟</span>
                    <span>最近 7 晚 {{ recentDebtLabel }}</span>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>社交时差</h3>
                        <p>工作日与周末的节律差</p>
                    </div>
                    <span class="debt-badge" :class="socialJetlag >= 1 ? 'high' : 'mild'">时差 {{ socialJetlag }}h</span>
                </div>
                <div class="jetlag-groups">
                    <div class="jetlag-group">
                        <span class="jg-title">工作日</span>
                        <div class="jg-row"><span>入睡</span><strong>{{ formatBed(workStats.bed) }}</strong></div>
                        <div class="jg-row"><span>起床</span><strong>{{ formatBed(workStats.wake) }}</strong></div>
                        <div class="jg-row"><span>时长</span><strong>{{ workStats.hours ? formatDuration(workStats.hours) : '—' }}</strong></div>
                    </div>
                    <div class="jetlag-group">
                        <span class="jg-title weekend">周末</span>
                        <div class="jg-row"><span>入睡</span><strong>{{ formatBed(restStats.bed) }}</strong></div>
                        <div class="jg-row"><span>起床</span><strong>{{ formatBed(restStats.wake) }}</strong></div>
                        <div class="jg-row"><span>时长</span><strong>{{ restStats.hours ? formatDuration(restStats.hours) : '—' }}</strong></div>
                    </div>
                </div>
                <div class="panel-foot">
                    <span v-if="workStats.count && restStats.count">
                        {{ weekendCatchup > 0 ? `周末平均多睡 ${weekendCatchup} 分钟` : '周末与工作日作息接近' }}
                    </span>
                    <span v-else>需要同时包含工作日与周末记录</span>
                </div>
            </section>
        </div>

        <div class="grid-row cols-heat">
            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>睡眠评分色带</h3>
                        <p>每格一晚，颜色越亮评分越高</p>
                    </div>
                    <div class="heat-legend">
                        <span>低</span>
                        <i class="heat-dot lv1" />
                        <i class="heat-dot lv2" />
                        <i class="heat-dot lv3" />
                        <i class="heat-dot lv4" />
                        <span>高</span>
                    </div>
                </div>
                <div v-if="heatCells.length" class="heat-strip">
                    <span
                        v-for="cell in heatCells"
                        :key="cell.key"
                        class="heat-bar"
                        :class="`lv${cell.level}`"
                        :title="cell.title"
                    />
                </div>
                <div v-else class="empty-inline">当前区间暂无睡眠记录</div>
                <div class="heat-axis">
                    <span
                        v-for="cell in heatCells"
                        :key="cell.key"
                        class="heat-tick"
                        :class="{ hidden: !cell.showLabel }"
                    >
                        {{ cell.label }}
                    </span>
                </div>
                <div class="score-dist">
                    <div v-for="item in scoreDist" :key="item.label" class="dist-item">
                        <i class="heat-dot" :class="item.level" />
                        <span>{{ item.label }}</span>
                        <strong>{{ item.count }} 晚</strong>
                    </div>
                </div>
                <div class="heat-highlights">
                    <div class="night-highlight">
                        <span class="hl-label best"><AppIcon name="sparkle" :size="12" />最佳一夜</span>
                        <strong>{{ bestNight ? `${shortDate(bestNight.date)} · ${bestNight.score} 分` : '暂无数据' }}</strong>
                        <em>{{ bestNight ? `${bestNight.hours}h · 深睡 ${deepRateOf(bestNight)}%` : '记录后自动生成' }}</em>
                    </div>
                    <div class="night-highlight">
                        <span class="hl-label attention"><AppIcon name="wave" :size="12" />需要关注</span>
                        <strong>{{ worstNight ? `${shortDate(worstNight.date)} · ${worstNight.score} 分` : '暂无数据' }}</strong>
                        <em>{{ worstNight ? `${worstNight.hours}h · 夜醒 ${worstNight.wakeCount} 次` : '记录后自动生成' }}</em>
                    </div>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>本期 vs 上期</h3>
                        <p>相邻两个 {{ period }} 天区间的均值对比</p>
                    </div>
                    <span class="panel-sub">缺失日期不计入</span>
                </div>
                <div class="compare-table">
                    <div class="compare-head">
                        <span>指标</span>
                        <span>本期</span>
                        <span>上期</span>
                        <span>变化</span>
                    </div>
                    <div v-for="row in compareRows" :key="row.label" class="compare-row">
                        <span class="cmp-label">{{ row.label }}</span>
                        <strong>{{ row.now }}</strong>
                        <span class="cmp-prev">{{ row.prev }}</span>
                        <span class="cmp-delta" :class="row.state">{{ row.delta }}</span>
                    </div>
                </div>
                <div class="panel-foot">
                    <span>上期为紧邻的前 {{ period }} 天</span>
                    <button class="link" @click="router.push('/sleep/daily')">查看日报</button>
                </div>
            </section>
        </div>

        <div class="grid-row cols-bottom">
            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>趋势洞察</h3>
                        <p>根据本期数据自动生成</p>
                    </div>
                    <AppIcon name="sparkle" :size="15" class="muted-2" />
                </div>
                <div class="insight-list">
                    <div class="insight-row">
                        <span class="insight-icon"><AppIcon name="clock" :size="16" /></span>
                        <div class="insight-text">
                            <strong>{{ insightOne }}</strong>
                            <p>{{ insightOneDesc }}</p>
                        </div>
                    </div>
                    <div class="insight-row">
                        <span class="insight-icon"><AppIcon name="moon" :size="16" /></span>
                        <div class="insight-text">
                            <strong>{{ insightTwo }}</strong>
                            <p>{{ insightTwoDesc }}</p>
                        </div>
                    </div>
                </div>
            </section>

            <section class="card panel">
                <div class="panel-head">
                    <div class="panel-title">
                        <h3>改善建议</h3>
                        <p>按优先级排序的本期行动项</p>
                    </div>
                    <span class="panel-sub">基于 {{ validDays }} 晚记录</span>
                </div>
                <div class="suggestion-list">
                    <div v-for="(tip, index) in suggestions" :key="index" class="suggestion-item">
                        <span class="suggestion-index">{{ index + 1 }}</span>
                        <div>
                            <strong>{{ tip.title }}</strong>
                            <p>{{ tip.desc }}</p>
                        </div>
                    </div>
                </div>
            </section>
        </div>

        <section class="hint-card">
            <div class="hint-head">
                <div class="row gap-8">
                    <AppIcon name="help" :size="15" class="muted" />
                    <strong>{{ validDays < 3 ? '样本不足说明' : '数据说明' }}</strong>
                </div>
                <div class="hint-actions">
                    <button class="link" @click="router.push('/sleep/daily')">睡眠日报</button>
                    <button class="link" @click="router.push('/sleep/calendar')">睡眠日历</button>
                    <button class="link" @click="router.push('/plans')">助眠计划</button>
                </div>
            </div>
            <p>
                {{ validDays < 3
                    ? '当区间内记录少于 3 天时，趋势图、健康五维与洞察结论仅供参考，建议先连续记录 3 晚。'
                    : '趋势基于夜栖手环与手动补录数据计算，缺失日期不参与均值；睡眠负债按每晚 7 小时目标累计，社交时差为周末与工作日睡眠中点之差。' }}
            </p>
        </section>
    </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import CompareChart from '../components/CompareChart.vue'
import StageBar from '../components/StageBar.vue'
import { sleepApi } from '../api'
import { toast } from '../utils/toast'

const router = useRouter()
const TARGET_HOURS = 7
type MetricKey = 'hours' | 'score' | 'bed' | 'wake'
const periods = [7, 30, 90]
const tabs: { key: MetricKey; label: string; title: string; targetLabel: string }[] = [
    { key: 'hours', label: '睡眠时长', title: '睡眠时长趋势', targetLabel: '7h' },
    { key: 'score', label: '睡眠评分', title: '睡眠评分趋势', targetLabel: '75 分' },
    { key: 'bed', label: '入睡时间', title: '入睡时间趋势', targetLabel: '23:00' },
    { key: 'wake', label: '夜醒次数', title: '夜醒次数趋势', targetLabel: '1 次' }
]

const period = ref(7)
const metric = ref<MetricKey>('hours')
const all = ref<any[]>([])
const summary = ref<any>(null)
const activeBar = ref(-1)

const current = computed(() => all.value.slice(-period.value))
const previousData = computed(() => all.value.slice(0, Math.max(0, all.value.length - period.value)))
const currentTab = computed(() => tabs.find((tab) => tab.key === metric.value) || tabs[0])
const validDays = computed(() => current.value.filter((item) => item.score > 0).length)
const validCurrent = computed(() => current.value.filter((item) => item.score > 0))
const validPrev = computed(() => previousData.value.filter((item) => item.score > 0))

const avgHours = computed(() => meanOf(current.value.filter((item) => item.hours > 0), 'hours'))
const prevAvgHours = computed(() => meanOf(previousData.value.filter((item) => item.hours > 0), 'hours'))
const hoursDelta = computed(() => avgHours.value - prevAvgHours.value)
const avgScore = computed(() => summary.value?.avgScore || 0)
const prevAvgScore = computed(() => Math.round(meanOf(validPrev.value, 'score')))
const scoreDelta = computed(() => avgScore.value - prevAvgScore.value)
const regularity = computed(() => summary.value?.regularity || 0)
const prevRegularity = computed(() => regularityOf(previousData.value))
const regularityDelta = computed(() => regularity.value - prevRegularity.value)
const reachDays = computed(() => current.value.filter((item) => item.hours >= TARGET_HOURS).length)
const reachPercent = computed(() => (validDays.value ? Math.round((reachDays.value * 100) / validDays.value) : 0))
const prevReachPercent = computed(() =>
    validPrev.value.length
        ? Math.round((previousData.value.filter((item) => item.hours >= TARGET_HOURS).length * 100) / validPrev.value.length)
        : 0
)

const avgBed = computed(() => averageBed(current.value))
const prevAvgBed = computed(() => averageBed(previousData.value))
const avgWake = computed(() => meanOf(validCurrent.value, 'wakeCount'))
const prevAvgWake = computed(() => meanOf(validPrev.value, 'wakeCount'))
const avgLatency = computed(() => Math.round(meanOf(validCurrent.value, 'latency')))

const avgEfficiency = computed(() => Math.round(meanOf(validCurrent.value, 'efficiency', efficiencyOf)))
const prevAvgEfficiency = computed(() => Math.round(meanOf(validPrev.value, 'efficiency', efficiencyOf)))
const efficiencyDelta = computed(() => avgEfficiency.value - prevAvgEfficiency.value)

const deepRateNow = computed(() => aggregateDeepRate(validCurrent.value))
const deepRatePrev = computed(() => aggregateDeepRate(validPrev.value))

const updatedAt = computed(() => {
    const date = new Date()
    return `${date.getMonth() + 1} 月 ${date.getDate()} 日 ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
})

const chartItems = computed(() =>
    current.value.map((item) => ({
        label: shortDate(item.date),
        date: shortDate(item.date),
        value: metricValue(item),
        display:
            metric.value === 'hours'
                ? `${item.hours} 小时`
                : metric.value === 'score'
                  ? `${item.score} 分`
                  : metric.value === 'bed'
                    ? item.bedTime || '—'
                    : `${item.wakeCount} 次`
    }))
)
const previousValues = computed(() => previousData.value.map((item) => metricValue(item)))

const chartConfig = computed(() => {
    if (metric.value === 'score') {
        return {
            min: 40,
            max: 100,
            target: 75,
            ticks: [
                { value: 40, label: '40' },
                { value: 60, label: '60' },
                { value: 80, label: '80' },
                { value: 100, label: '100' }
            ]
        }
    }
    if (metric.value === 'bed') {
        return {
            min: 22,
            max: 26,
            target: 23,
            ticks: [
                { value: 22, label: '22:00' },
                { value: 23, label: '23:00' },
                { value: 24, label: '00:00' },
                { value: 25, label: '01:00' },
                { value: 26, label: '02:00' }
            ]
        }
    }
    if (metric.value === 'wake') {
        return {
            min: 0,
            max: 5,
            target: 1,
            ticks: [
                { value: 0, label: '0' },
                { value: 1, label: '1' },
                { value: 2, label: '2' },
                { value: 3, label: '3' },
                { value: 4, label: '4' },
                { value: 5, label: '5' }
            ]
        }
    }
    return {
        min: 4,
        max: 9.5,
        target: 7,
        ticks: [
            { value: 4, label: '4h' },
            { value: 5, label: '5h' },
            { value: 6, label: '6h' },
            { value: 7, label: '7h' },
            { value: 8, label: '8h' },
            { value: 9, label: '9h' }
        ]
    }
})

const extremeLabels = computed(() => {
    if (metric.value === 'bed') return ['最早入睡', '最晚入睡']
    if (metric.value === 'wake') return ['最多夜醒', '最少夜醒']
    return ['本期最高', '本期最低']
})

const extremeItems = computed(() => {
    const list = validCurrent.value.filter((item) => (metric.value === 'bed' ? item.bedMinutes > 0 : true))
    if (!list.length) return [] as any[]
    const sorted = [...list].sort((a, b) => metricValue(a) - metricValue(b))
    return metric.value === 'bed' || metric.value === 'wake'
        ? [sorted[0], sorted[sorted.length - 1]]
        : [sorted[sorted.length - 1], sorted[0]]
})

const avgDisplay = computed(() => {
    if (metric.value === 'hours') return avgHours.value ? formatDuration(avgHours.value) : '—'
    if (metric.value === 'score') return avgScore.value ? `${avgScore.value} 分` : '—'
    if (metric.value === 'bed') return formatBed(avgBed.value)
    return `${avgWake.value.toFixed(1)} 次`
})

const barItems = computed(() =>
    current.value.slice(-7).map((item) => ({
        date: item.date,
        hours: item.hours || 0,
        week: `周${'日一二三四五六'[new Date(`${item.date}T00:00:00`).getDay()]}`
    }))
)

const barTargetPct = computed(() => (barHeight(TARGET_HOURS) / 158) * 100)

const barSummary = computed(() => {
    const list = barItems.value.filter((item) => item.hours)
    const avg = list.length ? list.reduce((sum, item) => sum + item.hours, 0) / list.length : 0
    const max = list.length ? Math.max(...list.map((item) => item.hours)) : 0
    return {
        avg: avg ? `${avg.toFixed(1)}h` : '—',
        max: max ? `${max.toFixed(1)}h` : '—',
        reach: barItems.value.filter((item) => item.hours >= TARGET_HOURS).length
    }
})

const compareRows = computed(() => {
    const hasPrev = validPrev.value.length > 0
    const minuteDiff = Math.round((avgHours.value - prevAvgHours.value) * 60)
    const scoreDiff = avgScore.value - prevAvgScore.value
    const bedDiff = Math.round((avgBed.value - prevAvgBed.value) * 60)
    const wakeDiff = Number((avgWake.value - prevAvgWake.value).toFixed(1))
    const reachDiff = reachPercent.value - prevReachPercent.value

    const state = (diff: number, goodWhenDown = false) => {
        if (!hasPrev || diff === 0) return 'flat'
        const isGood = goodWhenDown ? diff < 0 : diff > 0
        return isGood ? 'up' : 'down'
    }
    const signed = (value: number, unit: string) =>
        !hasPrev ? '—' : value === 0 ? '持平' : `${value > 0 ? '+' : ''}${value} ${unit}`

    return [
        {
            label: '平均时长',
            now: avgHours.value ? formatDuration(avgHours.value) : '—',
            prev: prevAvgHours.value ? formatDuration(prevAvgHours.value) : '—',
            delta: signed(minuteDiff, '分钟'),
            state: state(minuteDiff)
        },
        {
            label: '平均评分',
            now: avgScore.value ? `${avgScore.value} 分` : '—',
            prev: prevAvgScore.value ? `${prevAvgScore.value} 分` : '—',
            delta: signed(scoreDiff, '分'),
            state: state(scoreDiff)
        },
        {
            label: '入睡时间',
            now: formatBed(avgBed.value),
            prev: formatBed(prevAvgBed.value),
            delta: signed(bedDiff, '分钟'),
            state: state(bedDiff, true)
        },
        {
            label: '平均夜醒',
            now: `${avgWake.value.toFixed(1)} 次`,
            prev: hasPrev ? `${prevAvgWake.value.toFixed(1)} 次` : '—',
            delta: !hasPrev ? '—' : wakeDiff === 0 ? '持平' : `${wakeDiff > 0 ? '+' : ''}${wakeDiff.toFixed(1)} 次`,
            state: state(wakeDiff, true)
        },
        {
            label: '7h 达标率',
            now: `${reachPercent.value}%`,
            prev: hasPrev ? `${prevReachPercent.value}%` : '—',
            delta: hasPrev ? (reachDiff === 0 ? '持平' : `${reachDiff > 0 ? '+' : ''}${reachDiff}%`) : '—',
            state: state(reachDiff)
        }
    ]
})

const stageTotals = computed(() => {
    const list = validCurrent.value
    const sum = (key: 'deep' | 'light' | 'rem' | 'awake') => list.reduce((total, item) => total + (item[key] || 0), 0)
    const deep = sum('deep')
    const light = sum('light')
    const rem = sum('rem')
    const awake = sum('awake')
    return { deep, light, rem, awake, total: Math.max(1, deep + light + rem + awake) }
})

const stageList = computed(() => {
    const total = stageTotals.value.total
    return [
        { name: '深睡', color: 'var(--deep)', minutes: stageTotals.value.deep },
        { name: '浅睡', color: 'var(--light)', minutes: stageTotals.value.light },
        { name: 'REM', color: 'var(--rem)', minutes: stageTotals.value.rem },
        { name: '清醒', color: 'var(--awake)', minutes: stageTotals.value.awake }
    ].map((item) => ({
        ...item,
        pct: Math.round((item.minutes * 100) / total),
        duration: formatMinutes(item.minutes)
    }))
})

const rhythmTicks = [
    { pct: 0, label: '22:00' },
    { pct: 16.7, label: '00:00' },
    { pct: 33.3, label: '02:00' },
    { pct: 50, label: '04:00' },
    { pct: 66.7, label: '06:00' },
    { pct: 83.3, label: '08:00' },
    { pct: 100, label: '10:00' }
]

const rhythmItems = computed(() =>
    current.value
        .slice(-7)
        .filter((item) => item.hours > 0 && item.bedMinutes > 0)
        .map((item) => {
            const bed = Math.min(33, Math.max(22, item.bedMinutes))
            const wake = Math.min(34, bed + item.hours)
            return {
                date: item.date,
                left: ((bed - 22) / 12) * 100,
                width: Math.max(5, ((wake - bed) / 12) * 100),
                tip: `${item.bedTime || formatBed(item.bedMinutes)} → ${formatBed(wake)} · ${item.hours}h${item.score ? ` · ${item.score} 分` : ''}`
            }
        })
)

const weekdayStats = computed(() => {
    const labels = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
    const maxHours = Math.max(8, ...validCurrent.value.map((item) => item.hours || 0))
    const bestHours = Math.max(0, ...validCurrent.value.map((item) => item.hours || 0))
    return labels.map((label, index) => {
        const list = validCurrent.value.filter((item) => weekdayIndex(item.date) === index)
        const hours = list.length ? list.reduce((sum, item) => sum + item.hours, 0) / list.length : 0
        return {
            label,
            hours,
            weekend: index >= 5,
            best: hours > 0 && Math.abs(hours - bestHours) < 0.01,
            height: hours ? Math.max(6, (hours / maxHours) * 100) : 4,
            title: hours ? `${label} · 平均 ${hours.toFixed(1)}h · ${list.length} 晚` : `${label} · 暂无记录`
        }
    })
})

const weekdayTargetPct = computed(() => {
    const maxHours = Math.max(8, ...validCurrent.value.map((item) => item.hours || 0))
    return Math.min(94, (TARGET_HOURS / maxHours) * 100)
})

const healthDims = computed(() => {
    const ready = validDays.value > 0
    return [
        { key: 'duration', label: '时长', full: '时长达标', score: ready ? clamp((avgHours.value / TARGET_HOURS) * 100) : 0 },
        { key: 'regular', label: '规律', full: '入睡规律', score: ready ? clamp(100 - bedSpread.value * 0.9) : 0 },
        { key: 'deep', label: '深睡', full: '深睡质量', score: ready ? clamp((deepRateNow.value / 25) * 100) : 0 },
        { key: 'continuous', label: '连续', full: '夜间连续', score: ready ? clamp(100 - avgWake.value * 22) : 0 },
        { key: 'efficiency', label: '效率', full: '睡眠效率', score: ready ? clamp((avgEfficiency.value / 95) * 100) : 0 }
    ]
})
const healthScore = computed(() =>
    Math.round(healthDims.value.reduce((sum, dim) => sum + dim.score, 0) / healthDims.value.length)
)
const healthLevel = computed(() => {
    if (!validDays.value) return '待积累'
    if (healthScore.value >= 85) return '状态优秀'
    if (healthScore.value >= 70) return '整体良好'
    if (healthScore.value >= 55) return '有待改善'
    return '需重点关注'
})
const healthAdvice = computed(() => {
    if (!validDays.value) return '记录 3 晚后生成五维评估'
    const weakest = [...healthDims.value].sort((a, b) => a.score - b.score)[0]
    return `最需改善：${weakest.full}（${weakest.score} 分）`
})

const radarSize = { cx: 110, cy: 96, r: 70 }
const radarGrid = computed(() => [0.25, 0.5, 0.75, 1].map((ratio) => radarPolygon(ratio)))
const radarAxes = computed(() => healthDims.value.map((_, index) => radarPoint(1, index)))
const radarPoints = computed(() => healthDims.value.map((dim, index) => radarPoint(dim.score / 100, index)))
const radarDataPoly = computed(() =>
    radarPoints.value.map((point) => `${point.x.toFixed(1)},${point.y.toFixed(1)}`).join(' ')
)
const radarLabels = computed(() =>
    healthDims.value.map((dim, index) => {
        const point = radarPoint(1.17, index)
        return {
            text: dim.label,
            x: point.x,
            y: point.y + 3,
            anchor: point.x < radarSize.cx - 4 ? 'end' : point.x > radarSize.cx + 4 ? 'start' : 'middle'
        }
    })
)

const debtItems = computed(() =>
    current.value.map((item) => {
        const debt = item.hours ? Math.max(0, TARGET_HOURS - item.hours) : 0
        return {
            date: item.date,
            debt,
            empty: !item.hours,
            height: !item.hours ? 2 : debt === 0 ? 3 : Math.min(100, Math.max(8, (debt / 3) * 100)),
            title: item.hours
                ? `${shortDate(item.date)} · 缺口 ${formatMinutes(debt * 60)}`
                : `${shortDate(item.date)} · 无记录`
        }
    })
)
const totalDebt = computed(() => debtItems.value.reduce((sum, item) => sum + item.debt, 0))
const totalDebtLabel = computed(() => (totalDebt.value ? formatDuration(totalDebt.value) : '0h00m'))
const avgDebtGap = computed(() => (validDays.value ? Math.round((totalDebt.value * 60) / validDays.value) : 0))
const recentDebtLabel = computed(() => {
    const list = current.value.slice(-7)
    const debt = list.reduce((sum, item) => sum + (item.hours ? Math.max(0, TARGET_HOURS - item.hours) : 0), 0)
    return debt ? formatDuration(debt) : '无缺口'
})
const debtLevel = computed(() => {
    if (!validDays.value) return '样本不足'
    if (totalDebt.value < 1) return '基本无负债'
    if (totalDebt.value < 3) return '轻微'
    if (totalDebt.value < 6) return '中等'
    return '偏高'
})
const debtLevelClass = computed(() => {
    if (!validDays.value) return 'mild'
    if (totalDebt.value < 3) return 'mild'
    if (totalDebt.value < 6) return 'mid'
    return 'high'
})

const workStats = computed(() => statsOf(validCurrent.value.filter((item) => !isWeekend(item.date))))
const restStats = computed(() => statsOf(validCurrent.value.filter((item) => isWeekend(item.date))))
const socialJetlag = computed(() => {
    if (!workStats.value.count || !restStats.value.count) return 0
    const workMid = workStats.value.bed + workStats.value.hours / 2
    const restMid = restStats.value.bed + restStats.value.hours / 2
    return Math.round(Math.abs(restMid - workMid) * 10) / 10
})
const weekendCatchup = computed(() => {
    if (!workStats.value.count || !restStats.value.count) return 0
    return Math.round((restStats.value.hours - workStats.value.hours) * 60)
})

const heatCells = computed(() => {
    const list = current.value
    const step = Math.max(1, Math.ceil(list.length / 6))
    return list.map((item, index) => {
        const score = item.score || 0
        const level = score >= 85 ? 4 : score >= 75 ? 3 : score >= 60 ? 2 : score > 0 ? 1 : 0
        return {
            key: item.date,
            level,
            showLabel: list.length <= 7 || index % step === 0,
            label: shortDate(item.date),
            title: score ? `${shortDate(item.date)} · ${score} 分 · ${item.hours}h` : `${shortDate(item.date)} · 无记录`
        }
    })
})

const scoreDist = computed(() => {
    const list = validCurrent.value.map((item) => item.score)
    return [
        { label: '优秀 ≥85', level: 'lv4', count: list.filter((score) => score >= 85).length },
        { label: '良好 75-84', level: 'lv3', count: list.filter((score) => score >= 75 && score < 85).length },
        { label: '一般 60-74', level: 'lv2', count: list.filter((score) => score >= 60 && score < 75).length },
        { label: '偏低 <60', level: 'lv1', count: list.filter((score) => score > 0 && score < 60).length }
    ]
})

const bestNight = computed(() => {
    const list = validCurrent.value
    if (!list.length) return null
    return list.reduce((best, item) => (item.score > best.score ? item : best), list[0])
})
const worstNight = computed(() => {
    const list = validCurrent.value
    if (!list.length) return null
    return list.reduce((worst, item) => (item.score < worst.score ? item : worst), list[0])
})

const bedSpread = computed(() => {
    const values = validCurrent.value.map((item) => item.bedMinutes).filter((value) => value > 0)
    if (values.length < 2) return 0
    return Math.round((Math.max(...values) - Math.min(...values)) * 60)
})

const suggestions = computed(() => {
    if (!validCurrent.value.length) {
        return [
            { title: '先积累 3 晚记录', desc: '样本不足时趋势结论仅供参考，连续记录 3 晚后会自动生成个性化建议。' },
            { title: '固定起床时间', desc: '起床时间稳定比强迫自己早睡更容易执行，也能更快校准生物钟。' },
            { title: '睡前 1 小时降亮度', desc: '调低屏幕亮度并放下工作消息，让入睡信号更早出现。' }
        ]
    }
    const tips: { title: string; desc: string }[] = []
    if (avgHours.value && avgHours.value < TARGET_HOURS) {
        tips.push({
            title: `平均睡眠 ${formatDuration(avgHours.value)}，低于 7 小时目标`,
            desc: '尝试把上床时间提前 20 分钟，比一次性调整 1 小时更容易坚持。'
        })
    } else if (avgHours.value >= 7.5) {
        tips.push({ title: '睡眠时长已达目标', desc: '当前平均时长充足，继续保持固定的入睡与起床节奏即可。' })
    }
    if (deepRateNow.value && deepRateNow.value < 20) {
        tips.push({
            title: `深睡占比 ${deepRateNow.value}%，仍有提升空间`,
            desc: '睡前 3 小时避免酒精与剧烈运动，室温控制在 18~20℃ 有助于提升深睡。'
        })
    }
    if (bedSpread.value > 40) {
        tips.push({
            title: `入睡时间波动 ${bedSpread.value} 分钟`,
            desc: '波动超过 40 分钟会削弱昼夜节律，建议用固定的睡前流程收尾一天。'
        })
    }
    if (avgWake.value >= 1.5) {
        tips.push({
            title: `平均夜醒 ${avgWake.value.toFixed(1)} 次`,
            desc: '睡前减少饮水量，并检查卧室光线与噪音，能明显减少夜间觉醒。'
        })
    }
    if (totalDebt.value >= 3) {
        tips.push({
            title: `本期睡眠负债 ${formatDuration(totalDebt.value)}`,
            desc: '优先在接下来 3 晚各提前 20 分钟入睡，比周末集中补觉更有效。'
        })
    }
    if (reachPercent.value < 70) {
        tips.push({
            title: `7 小时达标率 ${reachPercent.value}%`,
            desc: '把目标拆成「每周多睡 1 晚达标」，更容易获得正反馈。'
        })
    }
    while (tips.length < 3) {
        tips.push({ title: '保持记录习惯', desc: '连续记录能让趋势判断更准确，也能更早发现作息的细微变化。' })
    }
    return tips.slice(0, 3)
})

const insightOne = computed(() => {
    const currentAvg = averageBed(current.value)
    const prevAvg = averageBed(previousData.value)
    if (!currentAvg || !prevAvg) return '继续保持规律入睡'
    const diff = Math.round((currentAvg - prevAvg) * 60)
    if (Math.abs(diff) < 5) return '入睡时间保持稳定'
    return diff > 0 ? `入睡时间整体推迟 ${diff} 分钟` : `入睡时间整体提前 ${Math.abs(diff)} 分钟`
})
const insightOneDesc = computed(() => {
    const currentAvg = averageBed(current.value)
    const prevAvg = averageBed(previousData.value)
    if (!currentAvg || !prevAvg) return '持续记录后可以看到更准确的入睡节律变化。'
    const diff = Math.round((currentAvg - prevAvg) * 60)
    if (diff > 0) {
        return '近期入睡时间后移，可能与晚间安排或压力有关。建议把最后一小时留给固定的放松流程。'
    }
    if (diff < 0) {
        return '入睡节律正在前移，身体的睡眠信号更稳定了，建议继续保持固定的起床时间。'
    }
    return '入睡节律与上期基本一致，说明当前作息已经比较稳定。'
})

const insightTwo = computed(() => {
    if (!validCurrent.value.length) return '深睡数据正在积累'
    return deepRateNow.value >= 20
        ? `深睡占比约 ${deepRateNow.value}%，处于理想区间`
        : `深睡占比约 ${deepRateNow.value}%，仍有提升空间`
})
const insightTwoDesc = computed(() => {
    if (!validCurrent.value.length) return '继续佩戴设备或补录睡眠，即可看到深睡趋势。'
    const diff = deepRateNow.value - deepRatePrev.value
    const diffText = deepRatePrev.value ? `较上期${diff >= 0 ? '提升' : '下降'} ${Math.abs(diff)} 个百分点。` : ''
    return deepRateNow.value >= 20
        ? `规律运动与睡前热水泡脚有助于维持深睡，建议继续保持。${diffText}`
        : `尝试固定起床时间、睡前降低室温，并减少睡前饮酒，帮助深睡占比回升。${diffText}`
})

function radarPoint(ratio: number, index: number) {
    const angle = -Math.PI / 2 + (index * 2 * Math.PI) / 5
    return {
        x: radarSize.cx + Math.cos(angle) * radarSize.r * ratio,
        y: radarSize.cy + Math.sin(angle) * radarSize.r * ratio
    }
}

function radarPolygon(ratio: number) {
    return healthDims.value
        .map((_, index) => radarPoint(ratio, index))
        .map((point) => `${point.x.toFixed(1)},${point.y.toFixed(1)}`)
        .join(' ')
}

function metricValue(item: any) {
    if (metric.value === 'score') return item.score || 0
    if (metric.value === 'bed') return item.bedMinutes || 0
    if (metric.value === 'wake') return item.wakeCount || 0
    return item.hours || 0
}

function displayValue(item: any) {
    if (!item) return '—'
    if (metric.value === 'hours') return `${item.hours}h`
    if (metric.value === 'score') return `${item.score} 分`
    if (metric.value === 'bed') return item.bedTime || formatBed(item.bedMinutes)
    return `${item.wakeCount} 次`
}

function averageBed(list: any[]) {
    const validList = list.filter((item) => item.bedMinutes > 0)
    return validList.length ? validList.reduce((sum, item) => sum + item.bedMinutes, 0) / validList.length : 0
}

function meanOf<T>(list: T[], key: string, pick?: (item: T) => number) {
    if (!list.length) return 0
    const values = list.map((item: any) => (pick ? pick(item) : Number(item[key] ?? 0)))
    return values.reduce((sum, value) => sum + value, 0) / values.length
}

function efficiencyOf(item: any) {
    const stageTotal = (item.deep || 0) + (item.light || 0) + (item.rem || 0) + (item.awake || 0)
    const total = stageTotal || Math.round((item.hours || 0) * 60)
    if (!total) return 0
    return Math.round(((total - (item.awake || 0)) * 100) / total)
}

function aggregateDeepRate(list: any[]) {
    const deep = list.reduce((sum, item) => sum + (item.deep || 0), 0)
    const total = list.reduce(
        (sum, item) => sum + (item.deep || 0) + (item.light || 0) + (item.rem || 0) + (item.awake || 0),
        0
    )
    return total ? Math.round((deep * 100) / total) : 0
}

function deepRateOf(item: any) {
    const total = (item.deep || 0) + (item.light || 0) + (item.rem || 0) + (item.awake || 0)
    return total ? Math.round(((item.deep || 0) * 100) / total) : 0
}

function regularityOf(list: any[]) {
    const values = list.map((item) => item.hours).filter((value) => value > 0)
    if (values.length < 2) return 0
    const avg = values.reduce((sum, value) => sum + value, 0) / values.length
    const variance = values.reduce((sum, value) => sum + (value - avg) ** 2, 0) / values.length
    return Math.max(0, Math.round(100 - Math.sqrt(variance) * 18))
}

function statsOf(list: any[]) {
    return {
        count: list.length,
        bed: averageBed(list),
        wake: list.length ? meanOf(list, 'bedMinutes') + meanOf(list, 'hours') : 0,
        hours: meanOf(list, 'hours')
    }
}

function weekdayIndex(date: string) {
    return (new Date(`${date}T00:00:00`).getDay() + 6) % 7
}

function isWeekend(date: string) {
    const day = new Date(`${date}T00:00:00`).getDay()
    return day === 0 || day === 6
}

function clamp(value: number) {
    return Math.max(0, Math.min(100, Math.round(value)))
}

function formatDuration(hours: number) {
    const total = Math.round(hours * 60)
    return `${Math.floor(total / 60)}h${String(total % 60).padStart(2, '0')}m`
}

function formatMinutes(minutes: number) {
    if (!minutes) return '0m'
    return `${Math.floor(minutes / 60)}h${String(Math.round(minutes % 60)).padStart(2, '0')}m`
}

function formatBed(value: number) {
    if (!value) return '—'
    const total = Math.round(value * 60)
    const hour = Math.floor(total / 60) % 24
    return `${String(hour).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`
}

function shortDate(date: string) {
    const value = new Date(`${date}T00:00:00`)
    return `${value.getMonth() + 1}/${String(value.getDate()).padStart(2, '0')}`
}

function barHeight(hours: number) {
    if (!hours) return 4
    return Math.max(8, Math.round((hours / 9) * 132))
}

function exportPdf() {
    toast.info('已打开打印窗口，可选择「另存为 PDF」')
    window.setTimeout(() => window.print(), 200)
}

async function load() {
    try {
        const [trend, summaryData] = await Promise.all([
            sleepApi.trend(Math.min(180, period.value * 2)),
            sleepApi.trendSummary(period.value)
        ])
        all.value = trend
        summary.value = summaryData
    } catch (error: any) {
        toast.error(error.message)
    }
}

watch(period, load)
onMounted(load)
</script>

<style scoped>
.period-switch {
    display: flex;
    padding: 4px;
    border-radius: 10px;
    background: var(--fill);
    gap: 2px;
}

.period-tab {
    height: 28px;
    padding: 0 12px;
    border-radius: 8px;
    color: var(--muted);
    font-size: 12px;
}

.period-tab.active {
    background: var(--card);
    color: var(--ink);
    font-weight: 600;
}

.toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 20px;
}

.tab-group {
    display: flex;
    gap: 8px;
}

.tab {
    height: 32px;
    padding: 0 16px;
    border-radius: 999px;
    background: var(--card);
    border: 1px solid var(--line);
    color: var(--ink);
    font-size: 12px;
}

.tab.active {
    background: var(--ink);
    border-color: var(--ink);
    color: var(--bg);
    font-weight: 600;
}

.sample-note {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted-2);
    font-size: 11px;
    white-space: nowrap;
}

.kpi-grid {
    display: grid;
    grid-template-columns: repeat(6, minmax(0, 1fr));
    gap: 14px;
    margin-bottom: 20px;
}

.kpi {
    padding: 15px 16px;
    border-radius: 16px;
    display: flex;
    flex-direction: column;
    gap: 7px;
    min-width: 0;
}

.kpi-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
}

.kpi-head svg {
    color: var(--muted-2);
}

.kpi-value {
    font-size: 23px;
    font-weight: 600;
    line-height: 1.15;
    letter-spacing: -0.02em;
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
}

.kpi-value em {
    font-style: normal;
    font-size: 13px;
    font-weight: 500;
    color: var(--muted);
    margin-left: 1px;
}

.kpi-foot {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 10px;
    color: var(--muted-2);
    min-height: 14px;
}

.kpi-delta {
    display: inline-flex;
    align-items: center;
    gap: 2px;
    font-weight: 600;
}

.kpi-delta.up {
    color: var(--success-deep);
}

.kpi-delta.down {
    color: var(--warn-deep);
}

.kpi-bar {
    flex: 1;
    height: 4px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.kpi-bar span {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.panel {
    display: flex;
    flex-direction: column;
    padding: 18px 20px;
    border-radius: 18px;
    min-width: 0;
}

.panel-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 16px;
    min-height: 34px;
}

.panel-title {
    min-width: 0;
}

.panel-title h3 {
    font-size: 15px;
    font-weight: 600;
    letter-spacing: -0.01em;
    line-height: 1.3;
}

.panel-title p {
    margin-top: 3px;
    font-size: 11px;
    color: var(--muted);
    line-height: 1.4;
}

.panel-sub {
    flex-shrink: 0;
    font-size: 10px;
    color: var(--muted-2);
    white-space: nowrap;
    padding-top: 3px;
}

.panel-body {
    flex: 1;
    min-height: 0;
}

.center-body {
    display: flex;
    flex-direction: column;
    justify-content: center;
    gap: 16px;
}

.panel-foot {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    margin-top: auto;
    padding-top: 12px;
    border-top: 1px dashed var(--line);
    font-size: 10px;
    color: var(--muted-2);
    line-height: 1.5;
}

.grid-row {
    display: grid;
    gap: 20px;
    margin-bottom: 20px;
    align-items: stretch;
}

.cols-3 {
    grid-template-columns: repeat(3, minmax(0, 1fr));
}

.cols-rhythm {
    grid-template-columns: minmax(0, 1.45fr) minmax(0, 1fr);
}

.cols-heat {
    grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr);
}

.cols-bottom {
    grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
}

.chart-panel {
    margin-bottom: 20px;
}

.legend-group {
    display: flex;
    flex-wrap: wrap;
    justify-content: flex-end;
    gap: 14px;
    padding-top: 3px;
}

.legend {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 11px;
    white-space: nowrap;
}

.dot-brand {
    width: 8px;
    height: 8px;
    border-radius: 999px;
    background: var(--brand);
}

.line-gray {
    width: 16px;
    height: 2px;
    background: var(--muted-2);
}

.line-dash {
    width: 16px;
    height: 1px;
    background: var(--muted-2);
}

.chart-footer {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
    margin-top: 18px;
    padding-top: 16px;
    border-top: 1px dashed var(--line);
}

.foot-item {
    display: flex;
    flex-direction: column;
    gap: 3px;
    min-width: 0;
}

.foot-item span {
    font-size: 11px;
    color: var(--muted);
}

.foot-item strong {
    font-size: 15px;
    font-weight: 600;
    letter-spacing: -0.01em;
    font-variant-numeric: tabular-nums;
}

.foot-item strong.foot-up {
    color: var(--success-deep);
}

.foot-item strong.foot-down {
    color: var(--warn-deep);
}

.foot-item em {
    font-style: normal;
    font-size: 10px;
    color: var(--muted-2);
}

.bar-area {
    position: relative;
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
}

.target-line {
    position: absolute;
    left: 0;
    right: 0;
    height: 0;
    border-top: 1px dashed var(--muted-2);
    opacity: 0.6;
}

.bar-group {
    position: relative;
    height: 158px;
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    border-bottom: 1px solid var(--line);
    padding-bottom: 1px;
}

.bar-col {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: flex-end;
    gap: 4px;
    height: 100%;
}

.bar-value {
    font-size: 10px;
    color: var(--muted);
    height: 14px;
    font-variant-numeric: tabular-nums;
}

.bar-value.active {
    color: var(--brand);
    font-weight: 600;
}

.bar {
    width: 22px;
    max-width: 60%;
    border-radius: 6px 6px 0 0;
    background: var(--rem);
    transition: background 0.15s;
}

.bar.active {
    background: var(--brand);
}

.bar.empty {
    background: var(--fill);
}

.bar-axis {
    display: flex;
    padding-top: 8px;
}

.bar-axis span {
    flex: 1;
    text-align: center;
    font-size: 10px;
    color: var(--muted);
}

.bar-axis span.active {
    color: var(--brand);
    font-weight: 600;
}

.stage-legend {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 9px 14px;
}

.stage-item {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 11px;
    color: var(--muted);
    min-width: 0;
}

.stage-name {
    display: flex;
    align-items: center;
    gap: 5px;
    flex-shrink: 0;
}

.stage-name i {
    width: 7px;
    height: 7px;
    border-radius: 999px;
}

.stage-item strong {
    margin-left: auto;
    font-size: 11.5px;
    font-weight: 600;
    color: var(--ink);
    font-variant-numeric: tabular-nums;
}

.stage-pct {
    width: 30px;
    text-align: right;
    font-size: 10px;
    color: var(--muted-2);
    font-variant-numeric: tabular-nums;
}

.stage-note {
    display: flex;
    align-items: center;
    gap: 6px;
    margin-top: 14px;
    padding: 8px 12px;
    border-radius: 10px;
    font-size: 11px;
    line-height: 1.5;
}

.stage-note.good {
    background: var(--success-soft);
    color: var(--success-deep);
}

.stage-note.warn {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.efficiency-body {
    display: flex;
    align-items: center;
    gap: 18px;
}

.eff-ring {
    width: 108px;
    height: 108px;
    border-radius: 999px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
}

.eff-ring-inner {
    width: 82px;
    height: 82px;
    border-radius: 999px;
    background: var(--card);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 1px;
}

.eff-ring-inner strong {
    font-size: 22px;
    font-weight: 600;
    letter-spacing: -0.02em;
    line-height: 1.1;
    font-variant-numeric: tabular-nums;
}

.eff-ring-inner em {
    font-style: normal;
    font-size: 11px;
    color: var(--muted);
}

.eff-ring-inner span {
    font-size: 9px;
    color: var(--muted-2);
}

.eff-stats {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 10px;
    min-width: 0;
}

.eff-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    font-size: 11px;
    color: var(--muted);
    padding-bottom: 8px;
    border-bottom: 1px solid var(--line-2);
}

.eff-row:last-child {
    padding-bottom: 0;
    border-bottom: none;
}

.eff-row strong {
    font-size: 12px;
    font-weight: 600;
    color: var(--ink);
    font-variant-numeric: tabular-nums;
    white-space: nowrap;
}

.text-up {
    color: var(--success-deep);
}

.text-down {
    color: var(--warn-deep);
}

.rhythm-area {
    position: relative;
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: center;
}

.rhythm-target {
    position: absolute;
    top: 0;
    bottom: 22px;
    left: calc(54px + (100% - 54px) * 0.08333);
    border-left: 1px dashed var(--muted-2);
    opacity: 0.7;
}

.rhythm-row {
    display: flex;
    align-items: center;
    gap: 10px;
    height: 28px;
}

.rhythm-label {
    width: 44px;
    flex-shrink: 0;
    font-size: 10px;
    color: var(--muted);
    text-align: right;
    font-variant-numeric: tabular-nums;
}

.rhythm-track {
    position: relative;
    flex: 1;
    height: 12px;
    border-radius: 999px;
    background: var(--fill);
}

.rhythm-bar {
    position: absolute;
    top: 0;
    height: 100%;
    min-width: 6px;
    border-radius: 999px;
    background: linear-gradient(90deg, var(--deep), var(--light));
    cursor: help;
}

.rhythm-axis {
    position: relative;
    height: 20px;
    margin-left: 54px;
}

.rhythm-axis span {
    position: absolute;
    top: 5px;
    transform: translateX(-50%);
    font-size: 9px;
    color: var(--muted-2);
    white-space: nowrap;
}

.rhythm-axis span.first {
    transform: translateX(0);
}

.rhythm-axis span.last {
    transform: translateX(-100%);
}

.weekday-chart {
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
}

.weekday-plot {
    position: relative;
    height: 130px;
    display: flex;
    align-items: flex-end;
    gap: 6px;
    border-bottom: 1px solid var(--line);
}

.weekday-target {
    position: absolute;
    left: 0;
    right: 0;
    border-top: 1px dashed var(--muted-2);
    opacity: 0.6;
}

.weekday-col {
    position: relative;
    flex: 1;
    height: 100%;
    display: flex;
    align-items: flex-end;
    justify-content: center;
}

.weekday-bar {
    width: 20px;
    max-width: 64%;
    border-radius: 5px 5px 0 0;
    background: var(--rem);
    transition: background 0.15s;
}

.weekday-bar.weekend {
    background: var(--light);
}

.weekday-bar.best {
    background: var(--brand);
}

.weekday-bar.empty {
    background: var(--fill);
}

.weekday-value {
    position: absolute;
    transform: translateY(-2px);
    font-size: 9px;
    color: var(--muted);
    font-variant-numeric: tabular-nums;
}

.weekday-axis {
    display: flex;
    gap: 6px;
    padding-top: 8px;
}

.weekday-axis span {
    flex: 1;
    text-align: center;
    font-size: 10px;
    color: var(--muted);
}

.weekday-axis span.weekend {
    color: var(--light);
}

.radar-body {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 6px;
}

.radar {
    width: 56%;
    max-width: 210px;
    height: auto;
    flex-shrink: 0;
    overflow: visible;
}

.radar-grid {
    fill: none;
    stroke: var(--line);
    stroke-width: 1;
}

.radar-axis {
    stroke: var(--line-2);
    stroke-width: 1;
}

.radar-area {
    fill: var(--brand);
    fill-opacity: 0.16;
    stroke: var(--brand);
    stroke-width: 1.5;
    stroke-linejoin: round;
}

.radar-dot {
    fill: var(--brand);
}

.radar-label {
    fill: var(--muted);
    font-size: 9px;
}

.dim-list {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 9px;
    min-width: 0;
}

.dim-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 6px;
    font-size: 10px;
    color: var(--muted);
}

.dim-head strong {
    font-size: 11px;
    font-weight: 600;
    color: var(--ink);
    font-variant-numeric: tabular-nums;
}

.dim-bar {
    height: 4px;
    margin-top: 4px;
    border-radius: 999px;
    background: var(--fill);
    overflow: hidden;
}

.dim-bar i {
    display: block;
    height: 100%;
    border-radius: 999px;
    background: var(--brand);
}

.debt-badge {
    flex-shrink: 0;
    display: inline-flex;
    align-items: center;
    height: 20px;
    padding: 0 9px;
    border-radius: 999px;
    font-size: 10px;
    font-weight: 600;
    background: var(--fill);
    color: var(--muted);
    white-space: nowrap;
}

.debt-badge.mild {
    background: var(--success-soft);
    color: var(--success-deep);
}

.debt-badge.mid {
    background: var(--warn-soft);
    color: var(--warn-deep);
}

.debt-badge.high {
    background: var(--danger-soft);
    color: var(--danger);
}

.debt-top {
    display: flex;
    align-items: baseline;
    gap: 8px;
    margin-bottom: 14px;
}

.debt-top strong {
    font-size: 26px;
    font-weight: 600;
    letter-spacing: -0.02em;
    font-variant-numeric: tabular-nums;
}

.debt-top span {
    font-size: 10px;
    color: var(--muted-2);
}

.debt-bars {
    flex: 1;
    display: flex;
    align-items: flex-end;
    gap: 2px;
    height: 62px;
    padding-bottom: 1px;
    border-bottom: 1px solid var(--line);
}

.debt-bar {
    flex: 1;
    min-width: 2px;
    border-radius: 3px 3px 0 0;
    background: var(--warn);
    opacity: 0.7;
}

.debt-bar.empty {
    background: var(--fill);
    opacity: 1;
}

.debt-axis {
    display: flex;
    justify-content: space-between;
    margin-top: 6px;
    font-size: 9px;
    color: var(--muted-2);
}

.jetlag-groups {
    flex: 1;
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
}

.jetlag-group {
    padding: 12px 14px;
    border-radius: 12px;
    background: var(--fill-2);
    border: 1px solid var(--line);
    display: flex;
    flex-direction: column;
    gap: 8px;
}

.jg-title {
    font-size: 10px;
    color: var(--muted);
    font-weight: 600;
}

.jg-title.weekend {
    color: var(--brand);
}

.jg-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 6px;
    font-size: 10px;
    color: var(--muted-2);
}

.jg-row strong {
    font-size: 12px;
    font-weight: 600;
    color: var(--ink);
    font-variant-numeric: tabular-nums;
}

.heat-legend {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 10px;
    color: var(--muted-2);
    padding-top: 3px;
}

.heat-dot {
    display: inline-block;
    width: 9px;
    height: 9px;
    border-radius: 3px;
    background: var(--fill);
    flex-shrink: 0;
}

.heat-dot.lv1 {
    background: var(--brand);
    opacity: 0.28;
}

.heat-dot.lv2 {
    background: var(--brand);
    opacity: 0.5;
}

.heat-dot.lv3 {
    background: var(--brand);
    opacity: 0.74;
}

.heat-dot.lv4 {
    background: var(--brand);
}

.heat-strip {
    display: flex;
    gap: 3px;
    height: 32px;
    margin-top: 2px;
}

.heat-bar {
    flex: 1;
    min-width: 2px;
    border-radius: 4px;
    background: var(--fill);
    transition: transform 0.12s ease;
    cursor: help;
}

.heat-bar:hover {
    transform: translateY(-2px);
}

.heat-bar.lv1 {
    background: var(--brand);
    opacity: 0.28;
}

.heat-bar.lv2 {
    background: var(--brand);
    opacity: 0.5;
}

.heat-bar.lv3 {
    background: var(--brand);
    opacity: 0.74;
}

.heat-bar.lv4 {
    background: var(--brand);
}

.heat-axis {
    display: flex;
    gap: 3px;
    margin-top: 6px;
}

.heat-tick {
    flex: 1;
    font-size: 9px;
    color: var(--muted-2);
    text-align: center;
}

.heat-tick.hidden {
    visibility: hidden;
}

.score-dist {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 8px;
    margin-top: 16px;
}

.dist-item {
    display: flex;
    align-items: center;
    gap: 5px;
    font-size: 10px;
    color: var(--muted);
    min-width: 0;
}

.dist-item strong {
    margin-left: auto;
    font-size: 10px;
    color: var(--ink);
    font-weight: 600;
    white-space: nowrap;
}

.heat-highlights {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;
    margin-top: auto;
    padding-top: 14px;
}

.night-highlight {
    display: flex;
    flex-direction: column;
    gap: 2px;
    min-width: 0;
}

.hl-label {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 10px;
    color: var(--muted);
}

.hl-label.best {
    color: var(--success-deep);
}

.hl-label.attention {
    color: var(--warn-deep);
}

.night-highlight strong {
    font-size: 12px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
}

.night-highlight em {
    font-style: normal;
    font-size: 10px;
    color: var(--muted-2);
}

.compare-table {
    flex: 1;
    display: flex;
    flex-direction: column;
}

.compare-head,
.compare-row {
    display: grid;
    grid-template-columns: 1.1fr 0.95fr 0.85fr 0.9fr;
    align-items: center;
    gap: 8px;
}

.compare-head {
    padding-bottom: 8px;
    font-size: 10px;
    color: var(--muted-2);
}

.compare-head span:not(:first-child) {
    text-align: right;
}

.compare-row {
    padding: 11px 0;
    border-top: 1px solid var(--line-2);
}

.cmp-label {
    font-size: 12px;
    color: var(--muted);
}

.compare-row strong {
    font-size: 14px;
    font-weight: 600;
    text-align: right;
    font-variant-numeric: tabular-nums;
}

.cmp-prev {
    font-size: 12px;
    color: var(--muted-2);
    text-align: right;
    font-variant-numeric: tabular-nums;
}

.cmp-delta {
    font-size: 11px;
    font-weight: 600;
    text-align: right;
    font-variant-numeric: tabular-nums;
}

.cmp-delta.up {
    color: var(--success-deep);
}

.cmp-delta.down {
    color: var(--warn-deep);
}

.cmp-delta.flat {
    color: var(--muted-2);
    font-weight: 500;
}

.insight-list {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 14px;
}

.insight-row {
    display: flex;
    gap: 12px;
    padding: 14px;
    border-radius: 14px;
    background: var(--fill-2);
    border: 1px solid var(--line);
}

.insight-icon {
    width: 32px;
    height: 32px;
    border-radius: 10px;
    background: var(--brand-soft);
    color: var(--brand);
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.insight-text {
    min-width: 0;
}

.insight-text strong {
    font-size: 13px;
    font-weight: 600;
}

.insight-text p {
    margin-top: 4px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.6;
}

.suggestion-list {
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
}

.suggestion-item {
    display: flex;
    gap: 10px;
    padding: 10px 0;
    border-top: 1px solid var(--line-2);
}

.suggestion-item:first-child {
    border-top: none;
    padding-top: 0;
}

.suggestion-index {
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

.suggestion-item strong {
    display: block;
    font-size: 12px;
    font-weight: 600;
}

.suggestion-item p {
    margin-top: 3px;
    font-size: 11px;
    line-height: 1.6;
    color: var(--muted);
}

.empty-inline {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 22px 0;
    font-size: 12px;
    color: var(--muted-2);
}

.hint-card {
    padding: 16px 20px;
    border-radius: 16px;
    background: var(--fill-2);
    border: 1px solid var(--line);
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.hint-head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
}

.hint-card strong {
    color: var(--ink-2);
    font-size: 12px;
    font-weight: 600;
}

.hint-actions {
    display: flex;
    align-items: center;
    gap: 16px;
}

.hint-card p {
    color: var(--muted);
    font-size: 11px;
    line-height: 1.6;
}

.link {
    font-size: 11px;
}

@media (max-width: 1400px) {
    .kpi-grid {
        grid-template-columns: repeat(3, minmax(0, 1fr));
    }
}

@media (max-width: 1180px) {
    .cols-3,
    .cols-rhythm,
    .cols-heat,
    .cols-bottom {
        grid-template-columns: minmax(0, 1fr);
    }

    .chart-footer {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 860px) {
    .kpi-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .toolbar {
        flex-wrap: wrap;
        gap: 10px;
    }

    .heat-legend {
        display: none;
    }

    .score-dist {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .hint-head {
        flex-wrap: wrap;
    }
}
</style>
