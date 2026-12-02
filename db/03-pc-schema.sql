-- 助眠服务管理系统 · 用户端 PC Web 业务表结构
-- 覆盖睡眠记录、内容、计划、测评、助眠师、商城、订单、社区、消息、会员、收藏等模块

USE sleep_system;

-- 睡眠记录
CREATE TABLE IF NOT EXISTS sleep_record (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    sleep_date      DATE            NOT NULL COMMENT '睡眠日期（对应起床日）',
    bed_time        VARCHAR(10)              DEFAULT NULL COMMENT '入睡时间 HH:mm',
    wake_time       VARCHAR(10)              DEFAULT NULL COMMENT '起床时间 HH:mm',
    total_minutes   INT             NOT NULL DEFAULT 0 COMMENT '总睡眠时长（分钟）',
    deep_minutes    INT             NOT NULL DEFAULT 0 COMMENT '深睡时长',
    light_minutes   INT             NOT NULL DEFAULT 0 COMMENT '浅睡时长',
    rem_minutes     INT             NOT NULL DEFAULT 0 COMMENT 'REM 时长',
    awake_minutes   INT             NOT NULL DEFAULT 0 COMMENT '清醒时长',
    score           INT             NOT NULL DEFAULT 0 COMMENT '睡眠评分 0-100',
    score_level     VARCHAR(20)              DEFAULT NULL COMMENT '评级：优秀/良好/一般/偏差',
    latency_minutes INT                      DEFAULT NULL COMMENT '入睡耗时（分钟）',
    wake_count      INT                      DEFAULT NULL COMMENT '夜醒次数',
    avg_heart_rate  INT                      DEFAULT NULL COMMENT '平均心率',
    note            VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    source          TINYINT         NOT NULL DEFAULT 1 COMMENT '1 设备同步 2 手动补录',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sleep_user_date (user_id, sleep_date),
    KEY idx_sleep_date (sleep_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户睡眠记录';

-- 音频内容
CREATE TABLE IF NOT EXISTS sound (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    title           VARCHAR(80)     NOT NULL COMMENT '音频标题',
    category        VARCHAR(30)     NOT NULL COMMENT '分类：白噪音/自然声/冥想/故事/助眠音乐',
    duration_seconds INT            NOT NULL DEFAULT 0 COMMENT '时长（秒）',
    cover_color     VARCHAR(60)              DEFAULT NULL COMMENT '封面渐变色',
    cover_url       VARCHAR(255)             DEFAULT NULL COMMENT '封面图',
    audio_url       VARCHAR(255)             DEFAULT NULL COMMENT '音频地址',
    description     VARCHAR(255)             DEFAULT NULL COMMENT '简介',
    tags            VARCHAR(120)             DEFAULT NULL COMMENT '标签，逗号分隔',
    play_count      INT             NOT NULL DEFAULT 0 COMMENT '播放次数',
    favorite_count  INT             NOT NULL DEFAULT 0 COMMENT '收藏次数',
    featured        TINYINT         NOT NULL DEFAULT 0 COMMENT '1 推荐',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '1 上架 0 下架',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_sound_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '助眠音频';

-- 睡眠知识文章
CREATE TABLE IF NOT EXISTS article (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    title           VARCHAR(120)    NOT NULL COMMENT '标题',
    category        VARCHAR(30)     NOT NULL COMMENT '分类',
    summary         VARCHAR(255)             DEFAULT NULL COMMENT '摘要',
    content         LONGTEXT                 DEFAULT NULL COMMENT '正文 Markdown',
    cover_color     VARCHAR(60)              DEFAULT NULL COMMENT '封面渐变色',
    cover_url       VARCHAR(255)             DEFAULT NULL COMMENT '封面图',
    read_minutes    INT             NOT NULL DEFAULT 5 COMMENT '阅读时长',
    view_count      INT             NOT NULL DEFAULT 0 COMMENT '阅读量',
    author          VARCHAR(50)              DEFAULT NULL COMMENT '作者',
    published_at    DATETIME                 DEFAULT NULL COMMENT '发布时间',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '1 已发布 0 草稿',
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_article_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '睡眠知识文章';

-- 助眠计划
CREATE TABLE IF NOT EXISTS sleep_plan (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    title           VARCHAR(80)     NOT NULL COMMENT '计划标题',
    subtitle        VARCHAR(255)             DEFAULT NULL COMMENT '副标题',
    goal            VARCHAR(30)              DEFAULT NULL COMMENT '目标：入睡快/少夜醒/早睡早起/减压',
    days            INT             NOT NULL DEFAULT 7 COMMENT '周期天数',
    cover_color     VARCHAR(60)              DEFAULT NULL COMMENT '封面渐变色',
    cover_url       VARCHAR(255)             DEFAULT NULL COMMENT '封面图',
    tags            VARCHAR(120)             DEFAULT NULL COMMENT '标签',
    participants    INT             NOT NULL DEFAULT 0 COMMENT '参与人数',
    completion_rate INT             NOT NULL DEFAULT 0 COMMENT '完成率百分比',
    description     TEXT                     DEFAULT NULL COMMENT '计划说明',
    status          TINYINT         NOT NULL DEFAULT 1,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '助眠计划';

-- 计划每日任务模板
CREATE TABLE IF NOT EXISTS plan_task (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    plan_id         BIGINT UNSIGNED NOT NULL COMMENT '计划 ID',
    day_index       INT             NOT NULL COMMENT '第几天，从 1 开始',
    title           VARCHAR(120)    NOT NULL COMMENT '任务标题',
    task_type       VARCHAR(30)              DEFAULT NULL COMMENT 'listen/breath/record/read',
    sort            INT             NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_task_plan (plan_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '计划任务模板';

-- 用户参与的计划
CREATE TABLE IF NOT EXISTS user_plan (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    plan_id         BIGINT UNSIGNED NOT NULL COMMENT '计划 ID',
    start_date      DATE            NOT NULL COMMENT '开始日期',
    current_day     INT             NOT NULL DEFAULT 1 COMMENT '当前第几天',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '1 进行中 2 已完成 3 已放弃',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_plan (user_id, plan_id, start_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户助眠计划';

-- 计划打卡记录
CREATE TABLE IF NOT EXISTS plan_checkin (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_plan_id    BIGINT UNSIGNED NOT NULL COMMENT '用户计划 ID',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    task_id         BIGINT UNSIGNED NOT NULL COMMENT '任务 ID',
    checkin_date    DATE            NOT NULL COMMENT '打卡日期',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_checkin_task (user_plan_id, task_id, checkin_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '计划打卡记录';

-- 助眠测评量表
CREATE TABLE IF NOT EXISTS assessment (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    title           VARCHAR(80)     NOT NULL COMMENT '量表名称',
    short_name      VARCHAR(30)              DEFAULT NULL COMMENT '简称',
    description     VARCHAR(255)             DEFAULT NULL COMMENT '说明',
    question_count  INT             NOT NULL DEFAULT 0 COMMENT '题目数',
    duration_minutes INT            NOT NULL DEFAULT 3 COMMENT '预计耗时',
    participants    INT             NOT NULL DEFAULT 0 COMMENT '参与人数',
    cover_color     VARCHAR(60)              DEFAULT NULL COMMENT '封面渐变色',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '睡眠测评量表';

-- 测评题目
CREATE TABLE IF NOT EXISTS assessment_question (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    assessment_id   BIGINT UNSIGNED NOT NULL COMMENT '量表 ID',
    sort            INT             NOT NULL DEFAULT 0 COMMENT '题号',
    title           VARCHAR(255)    NOT NULL COMMENT '题干',
    options         VARCHAR(1000)            DEFAULT NULL COMMENT '选项 JSON',
    PRIMARY KEY (id),
    KEY idx_question_assessment (assessment_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '测评题目';

-- 测评记录
CREATE TABLE IF NOT EXISTS assessment_record (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    assessment_id   BIGINT UNSIGNED NOT NULL COMMENT '量表 ID',
    score           INT             NOT NULL DEFAULT 0 COMMENT '总分',
    level           VARCHAR(30)              DEFAULT NULL COMMENT '结果等级',
    suggestion      TEXT                     DEFAULT NULL COMMENT '建议',
    answers         TEXT                     DEFAULT NULL COMMENT '作答 JSON',
    dimension_scores VARCHAR(500)            DEFAULT NULL COMMENT '维度得分 JSON',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_record_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '测评记录';

-- 助眠师
CREATE TABLE IF NOT EXISTS therapist (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    name            VARCHAR(50)     NOT NULL COMMENT '姓名',
    title           VARCHAR(60)              DEFAULT NULL COMMENT '头衔',
    avatar_color    VARCHAR(60)              DEFAULT NULL COMMENT '头像渐变色',
    avatar_url      VARCHAR(255)             DEFAULT NULL COMMENT '头像地址',
    rating          DECIMAL(2, 1)   NOT NULL DEFAULT 5.0 COMMENT '评分',
    service_count   INT             NOT NULL DEFAULT 0 COMMENT '服务次数',
    years           INT             NOT NULL DEFAULT 1 COMMENT '从业年限',
    specialties     VARCHAR(120)             DEFAULT NULL COMMENT '擅长，逗号分隔',
    modes           VARCHAR(60)              DEFAULT NULL COMMENT '咨询方式：图文/语音/视频',
    price           DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '单次价格',
    intro           TEXT                     DEFAULT NULL COMMENT '简介',
    certificates    VARCHAR(255)             DEFAULT NULL COMMENT '资质',
    available       TINYINT         NOT NULL DEFAULT 1 COMMENT '1 可预约',
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '助眠师';

-- 预约
CREATE TABLE IF NOT EXISTS appointment (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    appointment_no  VARCHAR(40)     NOT NULL COMMENT '预约编号',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    therapist_id    BIGINT UNSIGNED NOT NULL COMMENT '助眠师 ID',
    appoint_date    DATE            NOT NULL COMMENT '预约日期',
    time_slot       VARCHAR(20)     NOT NULL COMMENT '时段',
    mode            VARCHAR(10)     NOT NULL DEFAULT '图文' COMMENT '咨询方式',
    price           DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '金额',
    status          VARCHAR(20)     NOT NULL DEFAULT '待确认' COMMENT '待确认/已确认/已完成/已取消',
    remark          VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_appointment_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '咨询预约';

-- 咨询会话消息
CREATE TABLE IF NOT EXISTS consult_message (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    appointment_id  BIGINT UNSIGNED NOT NULL COMMENT '预约 ID',
    sender_type     VARCHAR(10)     NOT NULL COMMENT 'user/therapist',
    sender_name     VARCHAR(50)              DEFAULT NULL COMMENT '发送人',
    content         VARCHAR(1000)   NOT NULL COMMENT '内容',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_consult_appointment (appointment_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '咨询消息';

-- 商品
CREATE TABLE IF NOT EXISTS product (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    name            VARCHAR(100)    NOT NULL COMMENT '商品名称',
    category        VARCHAR(30)     NOT NULL COMMENT '分类',
    price           DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '售价',
    member_price    DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '会员价',
    stock           INT             NOT NULL DEFAULT 0 COMMENT '库存',
    sales           INT             NOT NULL DEFAULT 0 COMMENT '销量',
    cover_color     VARCHAR(60)              DEFAULT NULL COMMENT '封面渐变色',
    cover_url       VARCHAR(255)             DEFAULT NULL COMMENT '封面图',
    description     TEXT                     DEFAULT NULL COMMENT '描述',
    tags            VARCHAR(120)             DEFAULT NULL COMMENT '标签',
    rating          DECIMAL(2, 1)   NOT NULL DEFAULT 5.0 COMMENT '评分',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '1 在售 0 下架',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_product_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '助眠商品';

-- 购物车
CREATE TABLE IF NOT EXISTS cart_item (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    product_id      BIGINT UNSIGNED NOT NULL COMMENT '商品 ID',
    quantity        INT             NOT NULL DEFAULT 1 COMMENT '数量',
    checked         TINYINT         NOT NULL DEFAULT 1 COMMENT '1 选中',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_cart_user_product (user_id, product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '购物车';

-- 订单
CREATE TABLE IF NOT EXISTS orders (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no        VARCHAR(40)     NOT NULL COMMENT '订单号',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    order_type      VARCHAR(20)     NOT NULL DEFAULT '商品' COMMENT '商品/会员/咨询',
    total_amount    DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '商品总额',
    pay_amount      DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '实付金额',
    discount_amount DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '优惠金额',
    status          VARCHAR(20)     NOT NULL DEFAULT '待付款' COMMENT '待付款/待发货/待收货/已完成/已取消/退款中/已退款',
    receiver        VARCHAR(50)              DEFAULT NULL COMMENT '收货人',
    phone           VARCHAR(20)              DEFAULT NULL COMMENT '手机号',
    address         VARCHAR(255)             DEFAULT NULL COMMENT '收货地址',
    remark          VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    pay_time        DATETIME                 DEFAULT NULL COMMENT '支付时间',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_order_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单';

-- 订单明细
CREATE TABLE IF NOT EXISTS order_item (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id        BIGINT UNSIGNED NOT NULL COMMENT '订单 ID',
    product_id      BIGINT UNSIGNED          DEFAULT NULL COMMENT '商品 ID',
    product_name    VARCHAR(100)    NOT NULL COMMENT '商品名称',
    cover_color     VARCHAR(60)              DEFAULT NULL COMMENT '封面渐变色',
    price           DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '单价',
    quantity        INT             NOT NULL DEFAULT 1 COMMENT '数量',
    PRIMARY KEY (id),
    KEY idx_item_order (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单明细';

-- 物流轨迹
CREATE TABLE IF NOT EXISTS order_logistics (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id        BIGINT UNSIGNED NOT NULL COMMENT '订单 ID',
    track_time      DATETIME        NOT NULL COMMENT '时间',
    content         VARCHAR(255)    NOT NULL COMMENT '描述',
    sort            INT             NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_logistics_order (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单物流轨迹';

-- 社区动态
CREATE TABLE IF NOT EXISTS community_post (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    author_name     VARCHAR(50)              DEFAULT NULL COMMENT '作者昵称',
    author_color    VARCHAR(60)              DEFAULT NULL COMMENT '头像渐变色',
    content         TEXT            NOT NULL COMMENT '正文',
    images          VARCHAR(500)             DEFAULT NULL COMMENT '图片，逗号分隔',
    topic           VARCHAR(30)              DEFAULT NULL COMMENT '话题',
    like_count      INT             NOT NULL DEFAULT 0 COMMENT '点赞数',
    comment_count   INT             NOT NULL DEFAULT 0 COMMENT '评论数',
    status          TINYINT         NOT NULL DEFAULT 1 COMMENT '1 已发布 0 审核中',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '社区动态';

-- 动态评论
CREATE TABLE IF NOT EXISTS post_comment (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    post_id         BIGINT UNSIGNED NOT NULL COMMENT '动态 ID',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    author_name     VARCHAR(50)              DEFAULT NULL COMMENT '昵称',
    author_color    VARCHAR(60)              DEFAULT NULL COMMENT '头像渐变色',
    content         VARCHAR(500)    NOT NULL COMMENT '评论内容',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_comment_post (post_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '动态评论';

-- 动态点赞
CREATE TABLE IF NOT EXISTS post_like (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    post_id         BIGINT UNSIGNED NOT NULL COMMENT '动态 ID',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_like_post_user (post_id, user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '动态点赞';

-- 消息
CREATE TABLE IF NOT EXISTS message (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    msg_type        VARCHAR(20)     NOT NULL DEFAULT '系统' COMMENT '系统/服务/互动',
    title           VARCHAR(80)     NOT NULL COMMENT '标题',
    content         VARCHAR(500)             DEFAULT NULL COMMENT '内容',
    read_flag       TINYINT         NOT NULL DEFAULT 0 COMMENT '1 已读',
    biz_type        VARCHAR(30)              DEFAULT NULL COMMENT '关联类型',
    biz_id          BIGINT UNSIGNED          DEFAULT NULL COMMENT '关联 ID',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_message_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内消息';

-- 会员方案
CREATE TABLE IF NOT EXISTS member_plan (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    name            VARCHAR(50)     NOT NULL COMMENT '方案名称',
    price           DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '价格',
    original_price  DECIMAL(10, 2)  NOT NULL DEFAULT 0 COMMENT '原价',
    duration_days   INT             NOT NULL DEFAULT 30 COMMENT '有效期天数',
    benefits        VARCHAR(500)             DEFAULT NULL COMMENT '权益，逗号分隔',
    recommended     TINYINT         NOT NULL DEFAULT 0 COMMENT '1 推荐',
    status          TINYINT         NOT NULL DEFAULT 1,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员方案';

-- 收藏
CREATE TABLE IF NOT EXISTS user_favorite (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    target_type     VARCHAR(20)     NOT NULL COMMENT 'sound/article/post',
    target_id       BIGINT UNSIGNED NOT NULL COMMENT '目标 ID',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_fav_user_target (user_id, target_type, target_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户收藏';

-- 播放历史
CREATE TABLE IF NOT EXISTS play_history (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    sound_id        BIGINT UNSIGNED NOT NULL COMMENT '音频 ID',
    played_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '播放时间',
    PRIMARY KEY (id),
    KEY idx_history_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '播放历史';

-- 混音预设
CREATE TABLE IF NOT EXISTS mix_preset (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    name            VARCHAR(50)     NOT NULL COMMENT '预设名称',
    tracks          VARCHAR(500)             DEFAULT NULL COMMENT '音轨 JSON',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_mix_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '混音预设';

-- 帮助中心问答
CREATE TABLE IF NOT EXISTS help_faq (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    category        VARCHAR(30)     NOT NULL COMMENT '分类',
    question        VARCHAR(200)    NOT NULL COMMENT '问题',
    answer          TEXT                     DEFAULT NULL COMMENT '答案',
    sort            INT             NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '帮助中心问答';

-- 晨间状态打卡
CREATE TABLE IF NOT EXISTS morning_checkin (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    checkin_date    DATE            NOT NULL COMMENT '打卡日期',
    energy          TINYINT         NOT NULL DEFAULT 3 COMMENT '精神度 1-5',
    mood            TINYINT         NOT NULL DEFAULT 3 COMMENT '心情 1-5',
    note            VARCHAR(255)             DEFAULT NULL COMMENT '备注',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_morning_user_date (user_id, checkin_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '晨间状态打卡';

-- 睡前仪式打卡
CREATE TABLE IF NOT EXISTS bedtime_ritual_checkin (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户 ID',
    checkin_date    DATE            NOT NULL COMMENT '打卡日期',
    ritual_key      VARCHAR(40)     NOT NULL COMMENT '仪式标识',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_ritual_user_date_key (user_id, checkin_date, ritual_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '睡前仪式打卡';
