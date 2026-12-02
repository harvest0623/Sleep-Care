import fs from 'node:fs';
import path from 'node:path';

const dir = 'd:/Coding/Sleep-System/apps/user-web/src/views';
fs.mkdirSync(dir, { recursive: true });
const pages = ['HomeView', 'DailyView', 'TrendView', 'CalendarView', 'AssessmentsView', 'AssessmentAnswerView',
    'AssessmentResultView', 'AssessmentRecordsView', 'SoundsView', 'PlayerView', 'MixerView', 'FavoritesView',
    'PlansView', 'TherapistsView', 'TherapistDetailView', 'ConsultView', 'AppointmentsView', 'ShopView',
    'ProductDetailView', 'CartView', 'CheckoutView', 'OrdersView', 'OrderDetailView', 'MemberView',
    'CommunityView', 'PostDetailView', 'MessagesView', 'HelpView', 'ArticlesView', 'ArticleDetailView', 'ProfileView'];

for (const page of pages) {
    const file = path.join(dir, `${page}.vue`);
    if (fs.existsSync(file)) {
        continue;
    }
    const title = page.replace('View', '');
    fs.writeFileSync(file, `<template>
    <div class="page">
        <div class="page-head">
            <div>
                <h1 class="page-title">${title}</h1>
                <p class="page-sub">页面建设中</p>
            </div>
        </div>
    </div>
</template>

<script setup lang="ts">
</script>
`, 'utf8');
}
console.log('placeholders ready');
