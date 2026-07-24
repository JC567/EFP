import Vue from 'vue'
import Router from 'vue-router'
import ExcelImport from '../views/ExcelImport.vue'
import TableDefList from '../views/TableDefList.vue'
import DerivedFieldList from '../views/DerivedFieldList.vue'
import StatTableList from '../views/StatTableList.vue'
import StatTableResult from '../views/StatTableResult.vue'

Vue.use(Router)

export default new Router({
  routes: [
    { path: '/', name: 'ExcelImport', component: ExcelImport },
    { path: '/tables', name: 'TableDefList', component: TableDefList },
    { path: '/derived-fields', name: 'DerivedFieldList', component: DerivedFieldList },
    { path: '/stat-tables', name: 'StatTableList', component: StatTableList },
    { path: '/stat-result/:id', name: 'StatTableResult', component: StatTableResult }
  ]
})
