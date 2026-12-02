import fs from 'node:fs';

const base = 'http://127.0.0.1:8080/api';
let pass = 0;
const failures = [];
const cleanup = ["UPDATE message SET read_flag=0 WHERE id IN (1,2,3);"];

function check(name, cond, detail = '') {
    if (cond) {
        pass++;
        console.log(`PASS ${name}`);
    } else {
        failures.push(`${name} ${detail}`);
        console.log(`FAIL ${name} ${detail}`);
    }
}

async function call(path, { method = 'GET', body, token } = {}) {
    const response = await fetch(base + path, {
        method,
        headers: {
            'Content-Type': 'application/json',
            ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: body === undefined ? undefined : JSON.stringify(body)
    });
    const text = await response.text();
    let json;
    try {
        json = JSON.parse(text);
    } catch {
        json = { raw: text.slice(0, 300) };
    }
    return { status: response.status, ...json };
}

async function loginDemo() {
    const captcha = await call('/user/auth/captcha', { method: 'POST', body: { phone: '13888992046' } });
    const login = await call('/user/auth/login', { method: 'POST', body: { phone: '13888992046', code: captcha.data?.devCode || '123456' } });
    return login;
}

async function section(name, fn) {
    console.log(`\n===== ${name} =====`);
    try {
        await fn();
    } catch (error) {
        failures.push(`${name} 异常: ${error.message}`);
        console.log(`FAIL ${name} 异常: ${error.stack}`);
    }
}

const login = await loginDemo();
check('登录（验证码）', login.code === 200 && login.data?.token, JSON.stringify(login).slice(0, 160));
const token = login.data.token;
const auth = { token };

await section('全量 GET 接口', async () => {
    const gets = [
        '/pc/home', '/pc/sleep/daily', '/pc/sleep/records', '/pc/sleep/trend?days=30',
        '/pc/sleep/trend/summary?days=7', '/pc/sleep/calendar', '/pc/sleep/weekly',
        '/pc/sounds/categories', '/pc/sounds', '/pc/sounds/1', '/pc/play-history',
        '/pc/articles/categories', '/pc/articles', '/pc/articles/1', '/pc/favorites',
        '/pc/faqs', '/pc/mixes', '/pc/search?keyword=雨', '/pc/plans', '/pc/plans/mine',
        '/pc/plans/1', '/pc/assessments', '/pc/assessments/1', '/pc/assessments/records',
        '/pc/assessments/records/1', '/pc/therapists', '/pc/therapists/1', '/pc/appointments',
        '/pc/products', '/pc/products/1', '/pc/cart', '/pc/orders', '/pc/orders/1',
        '/pc/member/plans', '/pc/posts', '/pc/posts/topics', '/pc/posts/1', '/pc/messages',
        '/pc/messages/unread', '/pc/profile'
    ];
    for (const path of gets) {
        const result = await call(path, auth);
        check(`GET ${path}`, result.code === 200, `code=${result.code} ${result.message || ''}`);
    }
});

await section('首页与睡眠日报字段', async () => {
    const home = await call('/pc/home', auth);
    check('home.sleepTag 存在', 'sleepTag' in (home.data || {}));
    check('home 含今日概览/近7天', Boolean(home.data?.today && home.data?.lastNight && home.data?.trend7));
    const daily = await call('/pc/sleep/daily', auth);
    const d = daily.data || {};
    const r = d.record || {};
    check('daily 返回记录', Boolean(d.date), JSON.stringify(d).slice(0, 200));
    check('daily 含 bedTime/wakeTime', Boolean(r.bedTime && r.wakeTime), `${r.bedTime} - ${r.wakeTime}`);
    check('daily 含阶段/建议', Boolean(r.deepMinutes !== undefined && d.tips), JSON.stringify(r).slice(0, 160));
    console.log('daily 字段:', Object.keys(d).join(','), '| record:', Object.keys(r).join(','));
});

await section('补录睡眠记录', async () => {
    const body = {
        date: '2026-09-01', bedTime: '22:50', wakeTime: '06:20',
        deepMinutes: 96, awakeMinutes: 22, latencyMinutes: 25, wakeCount: 1, note: '闭环测试补录'
    };
    const save = await call('/pc/sleep/records', { ...auth, method: 'POST', body });
    check('保存睡眠记录', save.code === 200, JSON.stringify(save).slice(0, 160));
    const daily = await call('/pc/sleep/daily?date=2026-09-01', auth);
    check('补录后日报可读', daily.code === 200 && daily.data?.date === '2026-09-01');
    check('补录时长正确(450)', daily.data?.record?.totalMinutes === 450, JSON.stringify(daily.data?.record).slice(0, 200));
    check('补录入睡时间正确', daily.data?.record?.bedTime === '22:50' && daily.data?.record?.wakeTime === '06:20');
    cleanup.push("DELETE FROM sleep_record WHERE sleep_date='2026-09-01';");
});

await section('收藏与播放记录', async () => {
    const before = await call('/pc/favorites', auth);
    const target = before.data.find((item) => item.type === 'sound' && item.targetId === 5);
    const toggle1 = await call('/pc/favorites', { ...auth, method: 'POST', body: { type: 'sound', targetId: 5 } });
    check('收藏声音', toggle1.code === 200 && toggle1.data?.favorited === true, JSON.stringify(toggle1.data));
    const toggle2 = await call('/pc/favorites', { ...auth, method: 'POST', body: { type: 'sound', targetId: 5 } });
    check('取消收藏声音', toggle2.code === 200 && toggle2.data?.favorited === false, JSON.stringify(toggle2.data));
    const history = await call('/pc/play-history', auth);
    check('播放历史非空', history.code === 200 && history.data.length > 0);
});

await section('计划与打卡（新用户隔离）', async () => {
    const phone = '139' + String(Date.now()).slice(-8);
    const captcha = await call('/user/auth/captcha', { method: 'POST', body: { phone } });
    const register = await call('/user/auth/register', { method: 'POST', body: { phone, code: captcha.data?.devCode || '123456', password: 'sleep1234' } });
    check('注册新用户', register.code === 200 && register.data?.token, `${phone} ${JSON.stringify(register).slice(0, 120)}`);
    const t = { token: register.data.token };
    fs.writeFileSync('d:/Coding/Sleep-System/scratch/test-user.txt', phone);
    cleanup.push(`DELETE c FROM plan_checkin c JOIN app_user u ON c.user_id=u.id WHERE u.phone='${phone}';`);
    cleanup.push(`DELETE p FROM user_plan p JOIN app_user u ON p.user_id=u.id WHERE u.phone='${phone}';`);
    cleanup.push(`DELETE f FROM app_user_profile f JOIN app_user u ON f.user_id=u.id WHERE u.phone='${phone}';`);
    cleanup.push(`DELETE FROM app_user WHERE phone='${phone}';`);

    const home = await call('/pc/home', t);
    check('新用户首页 200', home.code === 200, JSON.stringify(home).slice(0, 160));
    const mine = await call('/pc/plans/mine', t);
    check('新用户无计划 200', mine.code === 200, JSON.stringify(mine).slice(0, 160));
    check('新用户购物车为空', (await call('/pc/cart', t)).data?.length === 0);
    check('新用户订单为空', (await call('/pc/orders', t)).data?.length === 0);
    check('新用户收藏为空', (await call('/pc/favorites', t)).data?.length === 0);

    const join = await call('/pc/plans/1/join', { ...t, method: 'POST' });
    check('加入计划', join.code === 200, JSON.stringify(join).slice(0, 160));
    const afterJoin = await call('/pc/plans/mine', t);
    check('我的计划可读', afterJoin.code === 200 && afterJoin.data?.id === 1, JSON.stringify(afterJoin.data).slice(0, 160));
    const taskId = afterJoin.data?.todayTasks?.[0]?.id;
    const checkin = await call(`/pc/plans/tasks/${taskId}/checkin`, { ...t, method: 'POST' });
    check('任务打卡', checkin.code === 200, JSON.stringify(checkin).slice(0, 160));
    const afterCheckin = await call('/pc/plans/mine', t);
    check('打卡后完成数 +1', (afterCheckin.data?.todayDone || 0) >= 1, JSON.stringify(afterCheckin.data?.todayDone));
});

await section('测评闭环', async () => {
    const submit = await call('/pc/assessments/3/submit', { ...auth, method: 'POST', body: { answers: [0, 0, 0, 0, 0] } });
    check('提交测评', submit.code === 200 && submit.data?.recordId, JSON.stringify(submit).slice(0, 160));
    const recordId = submit.data?.recordId;
    const record = await call(`/pc/assessments/records/${recordId}`, auth);
    check('读取测评结果', record.code === 200 && record.data?.score === 0, JSON.stringify(record.data).slice(0, 160));
    cleanup.push(`DELETE FROM assessment_record WHERE id=${recordId};`);
});

await section('助眠师预约与咨询', async () => {
    const detail = await call('/pc/therapists/6', auth);
    const day1 = detail.data.schedule[0];
    const day2 = detail.data.schedule[1];
    const create = await call('/pc/appointments', {
        ...auth, method: 'POST',
        body: { therapistId: 6, date: day1.date, timeSlot: day1.slots[0], mode: '图文', remark: '闭环测试预约' }
    });
    check('创建预约', create.code === 200 && create.data?.id, JSON.stringify(create).slice(0, 160));
    const id = create.data?.id;
    const reschedule = await call(`/pc/appointments/${id}/reschedule`, { ...auth, method: 'PUT', body: { date: day2.date, timeSlot: day2.slots[1] } });
    check('预约改期', reschedule.code === 200, JSON.stringify(reschedule).slice(0, 160));
    const cancel = await call(`/pc/appointments/${id}/cancel`, { ...auth, method: 'POST' });
    check('取消预约', cancel.code === 200, JSON.stringify(cancel).slice(0, 160));
    cleanup.push(`DELETE FROM appointment WHERE id=${id};`);

    const before = await call('/pc/appointments/1/messages', auth);
    const send = await call('/pc/appointments/1/messages', { ...auth, method: 'POST', body: { content: '闭环测试：最近入睡有改善。' } });
    check('发送咨询消息', send.code === 200, JSON.stringify(send).slice(0, 160));
    const after = await call('/pc/appointments/1/messages', auth);
    check('消息条数增加', after.data.messages.length === before.data.messages.length + 1);
    cleanup.push(`DELETE FROM consult_message WHERE appointment_id=1 AND content LIKE '闭环测试%';`);
});

await section('商城购物车与订单', async () => {
    const add = await call('/pc/cart', { ...auth, method: 'POST', body: { productId: 8, quantity: 1 } });
    check('加入购物车', add.code === 200, JSON.stringify(add).slice(0, 160));
    const cart = await call('/pc/cart', auth);
    const item = cart.data.find((row) => row.id === 8);
    check('购物车包含商品', Boolean(item), JSON.stringify(cart.data.map((row) => row.id)));
    if (item) {
        const update = await call(`/pc/cart/${item.cartId}`, { ...auth, method: 'PUT', body: { quantity: 2, checked: 1 } });
        check('更新购物车', update.code === 200, JSON.stringify(update).slice(0, 120));
        const remove = await call(`/pc/cart/${item.cartId}`, { ...auth, method: 'DELETE' });
        check('删除购物车', remove.code === 200);
    }

    const create = await call('/pc/orders', {
        ...auth, method: 'POST',
        body: {
            items: [{ productId: 10, quantity: 1 }],
            receiver: '张小夜', phone: '13888992046',
            address: '上海市徐汇区漕溪北路 88 号 1203 室', remark: '闭环测试订单', fromCart: false
        }
    });
    check('创建订单', create.code === 200 && create.data?.id, JSON.stringify(create).slice(0, 200));
    const order = create.data;
    const pay = await call(`/pc/orders/${order.id}/pay`, { ...auth, method: 'POST' });
    check('支付订单', pay.code === 200 && pay.data?.status === '待发货', JSON.stringify(pay.data?.status));
    const refund = await call(`/pc/orders/${order.id}/refund`, { ...auth, method: 'POST', body: { reason: '闭环测试退款' } });
    check('申请售后', refund.code === 200 && refund.data?.status === '退款中', JSON.stringify(refund.data?.status));
    const list = await call('/pc/orders', auth);
    check('订单列表包含新订单', list.data.some((row) => row.id === order.id));
    cleanup.push(`DELETE FROM order_logistics WHERE order_id=${order.id};`);
    cleanup.push(`DELETE FROM order_item WHERE order_id=${order.id};`);
    cleanup.push(`DELETE FROM orders WHERE id=${order.id};`);
});

await section('社区与消息', async () => {
    const post = await call('/pc/posts/5', auth);
    const likeCount = post.data.likeCount;
    const like1 = await call('/pc/posts/5/like', { ...auth, method: 'POST' });
    check('点赞动态', like1.code === 200, JSON.stringify(like1).slice(0, 120));
    const like2 = await call('/pc/posts/5/like', { ...auth, method: 'POST' });
    check('取消点赞动态', like2.code === 200, JSON.stringify(like2).slice(0, 120));
    const comment = await call('/pc/posts/5/comments', { ...auth, method: 'POST', body: { content: '闭环测试评论：感谢分享。' } });
    check('发表评论', comment.code === 200, JSON.stringify(comment).slice(0, 160));
    const after = await call('/pc/posts/5', auth);
    check('评论数增加', after.data.commentCount === post.data.commentCount + 1);
    cleanup.push("DELETE FROM post_comment WHERE content LIKE '闭环测试评论%';");

    const unreadBefore = await call('/pc/messages/unread', auth);
    const read = await call('/pc/messages/1/read', { ...auth, method: 'POST' });
    check('标记单条已读', read.code === 200);
    const unreadAfter = await call('/pc/messages/unread', auth);
    check('未读数减少', unreadAfter.data.unread <= unreadBefore.data.unread);
    const readAll = await call('/pc/messages/read-all', { ...auth, method: 'POST' });
    check('全部已读', readAll.code === 200);
});

await section('个人资料与偏好', async () => {
    const before = await call('/pc/profile', auth);
    const p = before.data;
    const update = await call('/pc/profile', {
        ...auth, method: 'PUT',
        body: {
            nickname: p.nickname,
            gender: p.gender,
            remindTime: p.profile?.remindTime || '22:45',
            difficulty: p.profile?.sleepDifficulty || 4,
            latency: p.profile?.latencyMinutes || 28
        }
    });
    check('更新个人资料', update.code === 200, JSON.stringify(update).slice(0, 160));
    const after = await call('/pc/profile', auth);
    check('资料读取一致', after.data.nickname === p.nickname);
});

await section('混音预设', async () => {
    const save = await call('/pc/mixes', {
        ...auth, method: 'POST',
        body: { name: '闭环测试混音', tracks: JSON.stringify([{ soundId: 1, volume: 60 }, { soundId: 5, volume: 30 }]) }
    });
    check('保存混音', save.code === 200, JSON.stringify(save).slice(0, 160));
    const list = await call('/pc/mixes', auth);
    const saved = list.data.find((row) => row.name === '闭环测试混音');
    check('混音列表包含新预设', Boolean(saved));
    if (saved) cleanup.push(`DELETE FROM mix_preset WHERE id=${saved.id};`);
});

fs.writeFileSync('d:/Coding/Sleep-System/scratch/cleanup.sql', cleanup.join('\n'), 'utf8');

console.log(`\n========== 结果：PASS ${pass} / FAIL ${failures.length} ==========`);
failures.forEach((item) => console.log(' - ' + item));
process.exit(failures.length ? 1 : 0);
