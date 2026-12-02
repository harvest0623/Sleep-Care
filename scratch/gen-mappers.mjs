import fs from 'node:fs';
import path from 'node:path';

const root = 'd:/Coding/Sleep-System/server/src/main/java/com/sleep/system';
const entities = ['SleepRecord', 'Sound', 'Article', 'SleepPlan', 'PlanTask', 'UserPlan', 'PlanCheckin',
    'Assessment', 'AssessmentQuestion', 'AssessmentRecord', 'Therapist', 'Appointment', 'ConsultMessage',
    'Product', 'CartItem', 'Order', 'OrderItem', 'OrderLogistics', 'CommunityPost', 'PostComment', 'Message',
    'MemberPlan', 'UserFavorite', 'PlayHistory', 'MixPreset', 'HelpFaq'];

for (const name of entities) {
    const file = path.join(root, 'mapper', `${name}Mapper.java`);
    const content = `package com.sleep.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sleep.system.entity.${name};

/**
 * ${name} 数据访问
 */
public interface ${name}Mapper extends BaseMapper<${name}> {
}
`;
    fs.writeFileSync(file, content, 'utf8');
}
console.log(`generated ${entities.length} mappers`);
