<script setup lang="ts">
  import { computed } from 'vue';
  import { useI18n } from 'vue-i18n';
  import CareerAction from '/@/components/opening/career-action.vue';
  import { consentState, type ConsentPurpose, type ConsentProfile } from '/@/utils/portal-consent-utils';

  const props = defineProps<{ profile: ConsentProfile; purpose: ConsentPurpose; revokeOnly?: boolean }>();
  const emit = defineEmits<{ change: [purpose: ConsentPurpose] }>();
  const { locale } = useI18n();
  const state = computed(() => consentState(props.profile, props.purpose));
  const contact = computed(() => props.purpose === 'INTERVIEW_CONTACT');
</script>

<template>
  <section v-if="state" :data-purpose="purpose">
    <h2>{{ contact ? $ui('面试预约邮件') : $ui('人才储备联系') }}</h2>
    <p v-if="contact">{{ $ui('仅限本次应聘，向你的已核验邮箱发送面试预约邀请。可随时撤销，更换邮箱后需重新授权。不同意也可在此预约面试。') }}</p>
    <p v-else>{{ $ui('同意后，招聘团队可保存本次应聘资料，并就其他合适职位联系你。撤销后停止此用途的联系，当前应聘继续办理。') }}</p>
    <p>{{ $ui('告知版本') }} {{ state.noticeVersion }} · {{ state.granted ? $ui('已授权') : $ui('未授权') }}</p>
    <CareerAction v-if="state.granted || !revokeOnly" class="secondary" @click="emit('change', purpose)">
      {{ contact ? state.granted ? $ui('撤销面试邮件授权') : $ui('同意接收面试预约邮件') : state.granted ? $ui('撤销授权') : $ui('同意人才储备联系') }}
    </CareerAction>
    <ul v-if="state.history.length">
      <li v-for="item in state.history" :key="item.eventId">
        {{ new Date(item.createdAt).toLocaleString(locale.replace('_', '-')) }} · {{ item.action === 'GRANT' ? $ui('同意联系') : $ui('撤销联系授权') }} · {{ item.noticeVersion }}
      </li>
    </ul>
  </section>
</template>
