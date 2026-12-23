import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'

// 对照后端：这里相当于 WkposLabApplication.main()，是整个前端的入口
createApp(App).use(ElementPlus).use(router).mount('#app')
