<template>
  <div>
    <h2>衍生字段管理</h2>

    <el-alert type="info" :closable="false" show-icon style="margin-bottom: 15px;">
      <template slot="title">
        <div style="font-size: 13px; line-height: 1.6;">
          <b>重要提示：</b>衍生字段按"序号"顺序依次计算，<b>前面的字段可在后面字段的公式中引用</b>。
          例如：先定义 <code>a公司</code>（序号1），再定义 <code>a机构</code>（序号2）
          并在 a机构 的公式中引用 <code>a公司</code>。
        </div>
      </template>
    </el-alert>

    <el-card style="margin-bottom: 20px;">
      <div slot="header">
        <span>{{ editMode ? '编辑' : '新增' }}衍生字段</span>
      </div>
      <el-form :model="form" label-width="120px" :rules="rules" ref="formRef">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-form-item label="序号">
              <el-input-number v-model="form.sortOrder" :min="0" :max="999" size="small" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="字段名称" prop="name">
              <el-input v-model="form.name" placeholder="如 a公司" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="显示别名">
              <el-input v-model="form.alias" placeholder="显示名称" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="所属表">
              <el-select v-model="form.refTableAlias" placeholder="选择关联表" clearable>
                <el-option v-for="t in tables" :key="t.alias" :label="t.name + ' (' + t.alias + ')'" :value="t.alias" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="计算公式" prop="formula">
          <el-input v-model="form.formula" type="textarea" :rows="2" placeholder="如: SUBSTRING_AFTER(a.交易机构, ':')" />
        </el-form-item>
        <el-form-item label="说明">
          <el-input v-model="form.description" placeholder="可填入该字段的说明内容" />
        </el-form-item>
        <el-form-item label="公式参考">
          <el-alert type="info" :closable="false" show-icon>
            <template slot="title">
              <div style="font-size: 12px; line-height: 1.6;">
                · 字段引用: <code>a.交易金额</code> &nbsp; · 运算: <code>+ - * /</code> &nbsp; · 比较: <code>= != &gt; &lt; LIKE</code> &nbsp; · 逻辑: <code>AND OR</code><br>
                · <code>SUBSTRING(str,start,len)</code> &nbsp; <code>SUBSTRING_AFTER(str,delim)</code> &nbsp; <code>CONCAT(a,b)</code> &nbsp; <code>IF(cond,t,f)</code><br>
                · <code>VLOOKUP(返回字段, 表别名, 匹配字段, 匹配值)</code> — 跨表查询<br>
                · <code>COALESCE(val1, val2, ...)</code> — 返回第一个非空值
              </div>
            </template>
          </el-alert>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="doSave" :loading="saving">保存</el-button>
          <el-button @click="resetForm">重置</el-button>
          <el-button @click="testFormula" v-if="form.formula">测试公式</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card>
      <div slot="header">衍生字段列表</div>
      <el-table :data="fields" border stripe v-loading="loading" :default-sort="{prop: 'sortOrder', order: 'ascending'}">
        <el-table-column prop="sortOrder" label="序号" width="60" sortable />
        <el-table-column prop="name" label="字段名" width="150" />
        <el-table-column prop="alias" label="别名" width="120" />
        <el-table-column prop="refTableAlias" label="所属表" width="80" />
        <el-table-column prop="formula" label="公式" min-width="300">
          <template slot-scope="{ row }">
            <code style="background: #f5f5f5; padding: 2px 6px; border-radius: 3px; font-size: 12px;">{{ row.formula }}</code>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="说明" min-width="150" />
        <el-table-column label="操作" width="120">
          <template slot-scope="{ row }">
            <el-button size="mini" @click="edit(row)">编辑</el-button>
            <el-button size="mini" type="danger" @click="doDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script>
import { getDerivedFieldList, saveDerivedField, deleteDerivedField, testFormula } from '../api/derivedField'
import { getTableList } from '../api/tableDef'

export default {
  data() {
    return {
      form: { name: '', alias: '', refTableAlias: '', formula: '', description: '', sortOrder: 0 },
      rules: {
        name: [{ required: true, message: '请输入字段名称', trigger: 'blur' }],
        formula: [{ required: true, message: '请输入计算公式', trigger: 'blur' }]
      },
      fields: [],
      tables: [],
      loading: false,
      saving: false,
      editMode: false
    }
  },
  mounted() { this.load(); this.loadTables() },
  methods: {
    async load() {
      this.loading = true
      try { this.fields = await getDerivedFieldList() } catch (e) { /* ignore */ }
      this.loading = false
    },
    async loadTables() {
      try { this.tables = await getTableList() } catch (e) { /* ignore */ }
    },
    resetForm() {
      this.form = { name: '', alias: '', refTableAlias: '', formula: '', description: '', sortOrder: 0 }
      this.editMode = false
      this.$refs.formRef?.clearValidate()
    },
    edit(row) {
      this.form = { ...row }
      this.editMode = true
    },
    async doSave() {
      const valid = await this.$refs.formRef.validate().catch(() => false)
      if (!valid) return
      this.saving = true
      try {
        await saveDerivedField(this.form)
        this.$message.success('保存成功')
        this.resetForm()
        this.load()
      } catch (e) { this.$message.error('保存失败: ' + e.message) }
      this.saving = false
    },
    async doDelete(row) {
      try {
        await this.$confirm('确认删除?', '提示')
        await deleteDerivedField(row.id)
        this.$message.success('删除成功')
        this.load()
      } catch (e) { /* cancelled */ }
    },
    async testFormula() {
      try {
        await testFormula(this.form.formula)
        this.$message.success('公式语法正确')
      } catch (e) { this.$message.error('公式语法错误: ' + e.message) }
    }
  }
}
</script>

<style scoped>
code { word-break: break-all; }
</style>
