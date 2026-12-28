import { createApp } from 'vue';
import Careers from './views/opening/careers.vue';

import CandidatePortal from './views/application/candidate-portal.vue';

const params = new URLSearchParams(location.search);
createApp(params.has('portal') || params.has('draft') ? CandidatePortal : Careers).mount('#app');
