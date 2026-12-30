/*
 * vite配置
 *
 * @Author linyi
 * @Date 2026年12月27日
 * @Email jingshuihuayue@qq.com
 */
import { resolve } from 'path';
import { readdirSync, readFileSync } from 'node:fs';
import vue from '@vitejs/plugin-vue';

import customVariables from './src/styles/theme-variables';

const pathResolve = (dir) => {
  return resolve(__dirname, '.', dir);
};

export default ({ mode }) => {
  
  return {
    base: process.env.NODE_ENV === 'production' ? '/' : '/',
    root: process.cwd(),
    resolve: {
      alias: [
        // 使用包内分模块源码，让 Rollup 移除未使用的 SM2、SM3 初始化。
        {
          find: /^sm-cipher$/,
          replacement: pathResolve('node_modules/sm-cipher/src/index.ts'),
        },
        // 国际化替换
        {
          find: 'vue-i18n',
          replacement: 'vue-i18n/dist/vue-i18n.cjs.js',
        },
        // 绝对路径重命名：/@/xxxx => src/xxxx
        {
          find: /\/@\//,
          replacement: pathResolve('src') + '/',
        },
        {
          find: /^~/,
          replacement: '',
        },
      ],
    },
    server: {
      host: '127.0.0.1',
      port: 8081,
      strictPort: true,
    },
    plugins: [
      vue(),
      {
        name: 'openats-release',
        generateBundle() {
          const release = JSON.parse(readFileSync(pathResolve('../release.json'), 'utf8'));
          const { version } = JSON.parse(readFileSync(pathResolve('package.json'), 'utf8'));
          if (version !== release.version) this.error('Run scripts/release.py --write before building');
          this.emitFile({ type: 'asset', fileName: 'openats-release.json', source: JSON.stringify(release) });
        },
      },
    ],
    optimizeDeps: {
      include: ['ant-design-vue/es/locale/zh_CN', 'dayjs/locale/zh-cn', 'ant-design-vue/es/locale/en_US'],
      exclude: ['vue-demi'],
    },
    build: {
      // 清除console和debugger
      terserOptions: {
        compress: {
          drop_console: true,
          drop_debugger: true,
        },
      },
      rollupOptions: {
        input: { main: pathResolve('index.html'), careers: pathResolve('careers.html') },
        output: {
          //配置这个是让不同类型文件放在不同文件夹，不会显得太乱
          chunkFileNames: 'js/[name]-[hash].js',
          entryFileNames: 'js/[name]-[hash].js',
          assetFileNames: '[ext]/[name]-[hash].[ext]',
          manualChunks(id) {
            //静态资源分拆打包
            // 让 Rollup 分开首屏需要的图标和按需加载的完整图集。
            if (/\/node_modules\/(?:ant-design-vue|@ant-design\/icons-(?:svg|vue))\//.test(id)) return;
            if (id.includes('node_modules')) {
              return id.toString().split('node_modules/')[1].split('/')[0].toString();
            }
          },
        },
      },
      target: 'esnext',
      outDir: 'dist', // 指定输出路径
      assetsDir: 'assets', // 指定生成静态文件目录
      assetsInlineLimit: '4096', // 小于此阈值的导入或引用资源将内联为 base64 编码
      chunkSizeWarningLimit: 500, // chunk 大小警告的限制
      minify: 'terser', // 混淆器，terser构建后文件体积更小
      emptyOutDir: true, //打包前先清空原有打包文件
    },
    css: {
      preprocessorOptions: {
        less: {
          modifyVars: customVariables,
          javascriptEnabled: true,
        },
      },
    },
    define: {
      __ANT_ICON_NAMES__: JSON.stringify(
        readdirSync(pathResolve('node_modules/@ant-design/icons-vue/es/icons'))
          .filter((file) => /(?:Outlined|Filled|TwoTone)\.js$/.test(file))
          .map((file) => file.slice(0, -3))
          .sort()
      ),
      __INTLIFY_PROD_DEVTOOLS__: false,
      
    },
  };
};
