<template>
  <div>
    <h2>数据源管理</h2>
    <el-table :data="tables" border stripe v-loading="loading">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="alias" label="别名" width="80" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="description" label="描述" />
      <el-table-column label="操作" width="300">
        <template slot-scope="{ row }">
          <el-button size="mini" @click="viewFields(row)">字段</el-button>
          <el-button size="mini" @click="viewData(row)">数据</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="95%" :close-on-click-modal="false">
      <el-table :data="dialogData" border stripe max-height="600" size="mini" v-loading="loadingData" v-if="dialogType === 'data'">
        <template v-for="col in dialogColumns">
          <el-table-column :key="col" :prop="col" :label="col" min-width="120" />
        </template>
      </el-table>
      <el-pagination
        v-if="dialogType === 'data' && dialogTotal > 100"
        @current-change="handlePageChange"
        :current-page="dialogPage"
        :page-size="100"
        :total="dialogTotal"
        layout="total, prev, pager, next"
        style="margin-top: 10px; text-align: center;" />
      <el-table :data="dialogData" border stripe max-height="500" v-else-if="dialogType === 'fields'">
        <el-table-column prop="fieldName" label="字段名" />
        <el-table-column prop="fieldAlias" label="别名" />
        <el-table-column prop="fieldType" label="类型" width="100" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script>
import { getTableList, getTableFields, getTableData, getTableDataCount } from '../api/tableDef'

export default {
  data() {
    return {
      loading: false,
      loadingData: false,
      tables: [],
      dialogVisible: false,
      dialogType: 'fields',
      dialogTitle: '',
      dialogColumns: [],
      dialogData: [],
      currentTableId: null,
      dialogPage: 1,
      dialogTotal: 0
    }
  },
  mounted() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { this.tables = await getTableList() } catch (e) { /* ignore */ }
      this.loading = false
    },
    async viewFields(row) {
      try {
        this.dialogType = 'fields'
        this.dialogTitle = `字段 - ${row.name}`
        this.dialogData = await getTableFields(row.id)
        this.dialogVisible = true
      } catch (e) { this.$message.error(e.message) }
    },
    async viewData(row) {
      try {
        this.dialogType = 'data'
        this.dialogTitle = `数据 - ${row.name}`
        this.currentTableId = row.id
        this.dialogPage = 1
        await this.loadPageData()
        this.dialogVisible = true
      } catch (e) { this.$message.error(e.message) }
    },
    async loadPageData() {
      if (!this.currentTableId) return
      this.loadingData = true
      try {
        const id = this.currentTableId
        const data = await getTableData(id, this.dialogPage, 100)
        if (this.dialogPage === 1) {
          this.dialogColumns = data.length ? Object.keys(data[0]).filter(k => !k.startsWith('_')) : []
        }
        this.dialogData = data
        const total = await getTableDataCount(id)
        this.dialogTitle = `数据 - ${this.tables.find(t => t.id === id)?.name || ''} (共${total}行)`
        this.dialogTotal = total
      } catch (e) { this.$message.error(e.message) }
      this.loadingData = false
    },
    handlePageChange(page) {
      this.dialogPage = page
      this.loadPageData()
    }
  }
}
</script>
