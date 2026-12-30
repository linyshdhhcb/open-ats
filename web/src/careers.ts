import { createApp } from 'vue';
import { Input, InputNumber, DatePicker, Radio, Checkbox } from 'ant-design-vue';
import Careers from './views/opening/careers.vue';

import i18n from './i18n';
import { installUiLanguage } from './i18n/ui';

const app = createApp(Careers);
app.use(i18n).use(Input).use(InputNumber).use(DatePicker).use(Radio).use(Checkbox);
installUiLanguage(app, i18n.global.locale);
app.mount('#app');
