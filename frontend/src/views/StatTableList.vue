<template>
  <div>
    <h2>统计表管理</h2>

    <!-- Stat Table Form -->
    <el-card style="margin-bottom: 20px;">
      <div slot="header">
        <span>{{ editMode ? '编辑' : '新建' }}统计表</span>
      </div>
      <el-form :model="form" label-width="120px" :rules="rules" ref="formRef">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="统计表名称" prop="name">
              <el-input v-model="form.name" placeholder="如 机构销量表" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="分组字段">
              <el-input v-model="form.groupByField" placeholder="如 a.机构" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="描述">
              <el-input v-model="form.description" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-alert type="info" :closable="false" show-icon style="margin-bottom: 10px;">
          <template slot="title">
            <div style="font-size: 12px; line-height: 1.6;">
              <b>字段表达式参考：</b><br>
              · 简单引用: <code>机构</code> 或 <code>a.交易金额</code><br>
              · 合并多表字段: <code>COALESCE(a机构, b机构)</code> — 取第一个非空值<br>
              · 条件求和: <code>SUM(a.交易金额 WHERE a.交易状态='确认成功')</code><br>
              · 聚合函数: <code>SUM</code> <code>MAX</code> <code>MIN</code> <code>AVG</code> <code>COUNT</code><br>
              · 字段间运算: <code>历史销量+当日销量</code> — 可引用前面已定义的字段
            </div>
          </template>
        </el-alert>

        <el-divider>字段定义</el-divider>
        <el-button size="small" @click="addField" style="margin-bottom: 10px;">+ 添加字段</el-button>
        <el-table :data="form.fields" border stripe size="mini">
          <el-table-column label="序号" width="50">
            <template slot-scope="{ $index }">{{ $index + 1 }}</template>
          </el-table-column>
          <el-table-column label="字段名" width="180">
            <template slot-scope="{ row, $index }">
              <el-input v-model="row.fieldName" size="mini" placeholder="如 机构" />
            </template>
          </el-table-column>
          <el-table-column label="显示标签" width="150">
            <template slot-scope="{ row }">
              <el-input v-model="row.fieldLabel" size="mini" placeholder="如 机构名称" />
            </template>
          </el-table-column>
          <el-table-column label="表达式" min-width="400">
            <template slot-scope="{ row }">
              <el-input v-model="row.expression" size="mini" placeholder="如 COALESCE(a机构, b机构) 或 SUM(a.交易金额 WHERE a.状态='成功')" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template slot-scope="{ $index }">
              <el-button size="mini" type="danger" @click="removeField($index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <el-form-item style="margin-top: 15px;">
          <el-button type="primary" @click="doSave" :loading="saving">保存</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- Stat Table List -->
    <el-card>
      <div slot="header">统计表列表</div>
      <el-table :data="statTables" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="groupByField" label="分组字段" />
        <el-table-column prop="description" label="描述" />
        <el-table-column label="操作" width="250">
          <template slot-scope="{ row }">
            <el-button size="mini" @click="edit(row)">编辑</el-button>
            <el-button size="mini" type="success" @click="viewResult(row)">查看结果</el-button>
            <el-button size="mini" type="danger" @click="doDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

  </div>
</template>

<script>
import { getStatTableList, getStatTable, getStatTableFields, saveStatTable, deleteStatTable } from '../api/statTable'

export default {
  data() {
    return {
      form: { name: '', description: '', groupByField: '', fields: [] },
      rules: { name: [{ required: true, message: '请输入名称', trigger: 'blur' }] },
      statTables: [],
      loading: false,
      saving: false,
      editMode: false
    }
  },
  mounted() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try { this.statTables = await getStatTableList() } catch (e) { /* ignore */ }
      this.loading = false
    },
    resetForm() {
      this.form = { name: '', description: '', groupByField: '', fields: [] }
      this.editMode = false
      this.$refs.formRef?.clearValidate()
    },
    addField() {
      this.form.fields.push({ fieldName: '', fieldLabel: '', expression: '' })
    },
    removeField(idx) {
      this.form.fields.splice(idx, 1)
    },
    async edit(row) {
      try {
        const fields = await getStatTableFields(row.id)
        this.form = { ...row, fields: fields.map(f => ({ id: f.id, fieldName: f.fieldName, fieldLabel: f.fieldLabel, expression: f.expression })) }
        this.editMode = true
      } catch (e) { this.$message.error(e.message) }
    },
    async doSave() {
      const valid = await this.$refs.formRef.validate().catch(() => false)
      if (!valid) return
      if (!this.form.fields.length) { this.$message.warning('请至少添加一个字段'); return }
      this.saving = true
      try {
        await saveStatTable(this.form)
        this.$message.success('保存成功')
        this.resetForm()
        this.load()
      } catch (e) { this.$message.error('保存失败: ' + e.message) }
      this.saving = false
    },
    async doDelete(row) {
      try {
        await this.$confirm('确认删除?', '提示')
        await deleteStatTable(row.id)
        this.$message.success('删除成功')
        this.load()
      } catch (e) { /* cancelled */ }
    },
    viewResult(row) {
      this.$router.push(`/stat-result/${row.id}`)
    }
  }
}
</script>
