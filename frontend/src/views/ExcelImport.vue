<template>
  <div>
    <h2>Excel导入</h2>
    <el-card style="margin-bottom: 20px;">
      <el-form :model="form" label-width="120px" :rules="rules" ref="formRef">
        <el-form-item label="表别名" prop="tableAlias">
          <el-input v-model="form.tableAlias" placeholder="如 a, b, c" style="width: 200px;" />
          <el-tag type="info" style="margin-left: 10px;">公式中引用时使用的别名</el-tag>
        </el-form-item>
        <el-form-item label="表名称">
          <el-input v-model="form.tableName" placeholder="可选，默认使用文件名" style="width: 300px;" />
        </el-form-item>
        <el-form-item label="选择文件" prop="file">
          <input type="file" ref="fileInput" @change="onFileChange" accept=".xlsx,.xls" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="doImport" :loading="loading">导入</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div slot="header">已导入的数据源</div>
      <el-table :data="tables" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="alias" label="别名" width="80" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="rowCount" label="数据条数" width="100" />
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="createdTime" label="导入时间" width="180" />
        <el-table-column label="操作" width="280">
          <template slot-scope="{ row }">
            <el-button size="mini" @click="viewFields(row)">字段</el-button>
            <el-button size="mini" @click="viewData(row)">数据</el-button>
            <el-button size="mini" type="danger" @click="doDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog :title="dialogTitle" :visible.sync="dialogVisible" width="95%" :close-on-click-modal="false">
      <el-table :data="dialogData" border stripe max-height="500" v-if="dialogType === 'fields'">
        <el-table-column prop="fieldName" label="字段名" />
        <el-table-column prop="fieldType" label="类型" width="100" />
      </el-table>
      <template v-else>
        <el-table :data="dialogData" border stripe max-height="500" size="mini" v-loading="loading">
          <el-table-column v-for="(_, idx) in dialogColumns" :key="idx" :prop="dialogColumns[idx]" :label="dialogColumns[idx]" min-width="120" />
        </el-table>
        <el-pagination
          v-if="dialogTotal > 100"
          @current-change="handlePageChange"
          :current-page="dialogPage"
          :page-size="100"
          :total="dialogTotal"
          layout="total, prev, pager, next"
          style="margin-top: 10px; text-align: center;" />
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { importExcel } from '../api/excel'
import { getTableList, getTableFields, getTableData, getTableDataCount, deleteTableDef } from '../api/tableDef'

export default {
  data() {
    return {
      form: { tableAlias: '', tableName: '', file: null },
      rules: {
        tableAlias: [{ required: true, message: '请输入表别名', trigger: 'blur' }],
        file: [{ required: true, message: '请选择文件', trigger: 'change' }]
      },
      loading: false,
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
  mounted() { this.loadTables() },
  methods: {
    onFileChange(e) {
      this.form.file = e.target.files[0]
    },
    async doImport() {
      const valid = await this.$refs.formRef.validate().catch(() => false)
      if (!valid) return
      this.loading = true
      try {
        await importExcel(this.form.file, this.form.tableAlias, this.form.tableName)
        this.$message.success('导入成功')
        this.form = { tableAlias: '', tableName: '', file: null }
        this.$refs.fileInput.value = ''
        this.loadTables()
      } catch (e) {
        this.$message.error('导入失败: ' + e.message)
      }
      this.loading = false
    },
    async loadTables() {
      try { this.tables = await getTableList() } catch (e) { /* ignore */ }
    },
    async viewFields(row) {
      try {
        this.dialogType = 'fields'
        this.dialogTitle = `字段列表 - ${row.name}`
        this.dialogColumns = []
        this.dialogData = await getTableFields(row.id)
        this.dialogVisible = true
      } catch (e) { this.$message.error(e.message) }
    },
    async viewData(row) {
      try {
        this.dialogType = 'data'
        this.dialogTitle = `数据预览 - ${row.name}`
        this.currentTableId = row.id
        this.dialogPage = 1
        await this.loadPageData()
        this.dialogVisible = true
      } catch (e) { this.$message.error(e.message) }
    },
    async loadPageData() {
      const id = this.currentTableId
      const size = 100
      const data = await getTableData(id, this.dialogPage, size)
      if (this.dialogPage === 1) {
        this.dialogColumns = data.length ? Object.keys(data[0]).filter(k => !k.startsWith('_')) : []
      }
      this.dialogData = data
      const total = await getTableDataCount(id)
      this.dialogTotal = total
    },
    handlePageChange(page) {
      this.dialogPage = page
      this.loadPageData()
    },
    async doDelete(row) {
      try {
        await this.$confirm(`确认删除数据源「${row.name}」（别名${row.alias}）？将同时删除其所有数据。`, '确认删除', { type: 'warning' })
        await deleteTableDef(row.id)
        this.$message.success('删除成功')
        this.loadTables()
      } catch (e) { /* cancelled */ }
    }
  }
}
</script>
