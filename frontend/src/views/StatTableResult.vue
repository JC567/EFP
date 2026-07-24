<template>
  <div>
    <el-card>
      <div slot="header" style="display: flex; justify-content: space-between; align-items: center;">
        <span style="font-size: 16px; font-weight: bold;">
          {{ statName ? statName : '统计结果' }}
          <el-tag size="small" type="success" style="margin-left: 10px;">共 {{ filteredData.length }} 行</el-tag>
        </span>
        <div>
          <el-button size="small" @click="goBack">返回</el-button>
          <el-button size="small" type="primary" @click="exportResult">导出Excel</el-button>
          <el-button size="small" type="success" @click="refresh">重新计算</el-button>
        </div>
      </div>

      <el-card shadow="never" style="margin-bottom: 12px; background: #fafafa;">
        <div v-if="statDescription" style="color: #606266; font-size: 13px; margin-bottom: 8px;">
          <b>描述：</b>{{ statDescription }}
        </div>

        <div style="display: flex; align-items: center;">
          <el-button size="mini" type="text" @click="unitPanelVisible = !unitPanelVisible">
            <span v-if="unitPanelVisible">▲ 收起数据单位设置</span>
            <span v-else>▼ 数据单位设置</span>
          </el-button>
          <span v-if="dataUnit === 'wan'" style="margin-left: 10px; color: #909399; font-size: 12px;">
            当前单位：<b>万元</b>
          </span>
        </div>

        <div v-if="unitPanelVisible" style="margin-top: 8px; padding: 12px; background: #fff; border: 1px solid #ebeef5; border-radius: 4px;">
          <span style="font-size: 13px; margin-right: 12px;">数据单位：</span>
          <el-radio-group v-model="dataUnit" @change="applyUnit" size="small">
            <el-radio-button label="">无（原始值）</el-radio-button>
            <el-radio-button label="yuan">元</el-radio-button>
            <el-radio-button label="wan">万元</el-radio-button>
          </el-radio-group>
          <div style="color: #909399; font-size: 12px; margin-top: 6px;">
            * 万元 = 元 ÷ 10000，仅对数值列生效
          </div>
        </div>
      </el-card>

      <el-table
        :data="displayData"
        border stripe
        max-height="600"
        size="small"
        style="width: 100%;"
        :default-sort="{ prop: sortProp, order: sortOrder }"
        @sort-change="handleSortChange"
        show-summary
        :summary-method="getSummaries">

        <template v-for="col in displayColumns">
          <el-table-column
            :key="col"
            :prop="col"
            :label="col"
            min-width="140"
            sortable="custom"
            :align="isNumericColumn(col) ? 'right' : 'left'">
            <template slot-scope="{ row }">
              <span v-if="isNumericColumn(col)">{{ formatNumber(row[col + '_raw']) }}</span>
              <span v-else>{{ row[col] }}</span>
            </template>
          </el-table-column>
        </template>
      </el-table>
    </el-card>
  </div>
</template>

<script>
import { calculateStatTable, getStatTable } from '../api/statTable'
import * as XLSX from 'xlsx'

export default {
  data() {
    return {
      statName: '',
      statDescription: '',
      rawData: [],
      displayData: [],
      displayColumns: [],
      sortProp: '',
      sortOrder: 'ascending',
      numericColumns: new Set(),
      dataUnit: '',
      unitPanelVisible: false
    }
  },
  computed: {
    filteredData() {
      return this.displayData
    }
  },
  mounted() {
    this.load()
  },
  methods: {
    async load() {
      const id = this.$route.params.id
      if (!id) { this.$message.error('缺少统计表ID'); return }
      try {
        const def = await getStatTable(id)
        this.statName = def.name
        this.statDescription = def.description || ''
        const data = await calculateStatTable(id)
        this.rawData = data
        this.processData(data)
      } catch (e) {
        this.$message.error('加载失败: ' + e.message)
      }
    },
    processData(data) {
      if (!data || data.length === 0) { this.displayData = []; this.rawData = []; this.displayColumns = []; return }
      this.displayColumns = Object.keys(data[0]).filter(k => k !== '_groupKey')
      this.rawData = data
      this.applyUnit()
    },
    detectNumericColumns(rows) {
      this.numericColumns = new Set()
      if (!rows || rows.length === 0) return
      for (const col of this.displayColumns) {
        const sample = rows[0][col]
        if (typeof sample === 'number' || (typeof sample === 'string' && /^-?\d+(\.\d+)?$/.test(sample.trim()))) {
          this.numericColumns.add(col)
        }
      }
    },
    applyUnit() {
      if (!this.rawData || this.rawData.length === 0) return
      this.detectNumericColumns(this.rawData)
      this.displayData = this.rawData.map(row => {
        const newRow = { ...row }
        for (const col of this.displayColumns) {
          const raw = row[col]
          if (!this.numericColumns.has(col)) continue
          let num = typeof raw === 'number' ? raw : parseFloat(String(raw).replace(/,/g, ''))
          if (isNaN(num)) { newRow[col + '_raw'] = raw; continue }
          if (this.dataUnit === 'wan') num = num / 10000
          newRow[col + '_raw'] = num
          newRow[col] = num
        }
        return newRow
      })
      if (this.sortProp) {
        const order = this.sortOrder
        this.displayData.sort((a, b) => {
          const va = a[this.sortProp], vb = b[this.sortProp]
          if (va == null) return 1; if (vb == null) return -1
          if (typeof va === 'number' && typeof vb === 'number') {
            return order === 'descending' ? vb - va : va - vb
          }
          const sa = String(va), sb = String(vb)
          return order === 'descending' ? sb.localeCompare(sa) : sa.localeCompare(sb)
        })
      }
    },
    isNumericColumn(col) {
      return this.numericColumns.has(col)
    },
    formatNumber(val) {
      if (val === null || val === undefined || val === '') return ''
      const num = Number(val)
      if (isNaN(num)) return val
      const suffix = this.dataUnit === 'wan' ? ' 万' : ''
      return num.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + suffix
    },
    getSummaries(param) {
      const { columns, data } = param
      const sums = []
      columns.forEach((column, idx) => {
        if (idx === 0) {
          sums.push('合计')
          return
        }
        const prop = column.property
        if (!prop || !this.numericColumns.has(prop)) {
          sums.push('')
          return
        }
        const rawProp = prop + '_raw'
        const values = data.map(row => Number(row[rawProp] !== undefined ? row[rawProp] : row[prop])).filter(v => !isNaN(v))
        if (values.length === 0) { sums.push(''); return }
        const total = values.reduce((a, b) => a + b, 0)
        const suffix = this.dataUnit === 'wan' ? ' 万' : ''
        return sums.push(total.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + suffix)
      })
      return sums
    },
    handleSortChange({ prop, order }) {
      if (!prop) return
      this.sortProp = prop
      this.sortOrder = order || 'ascending'
      if (!this.displayData.length) return
      this.displayData.sort((a, b) => {
        const va = a[prop], vb = b[prop]
        if (va == null) return 1; if (vb == null) return -1
        if (typeof va === 'number' && typeof vb === 'number') {
          return order === 'descending' ? vb - va : va - vb
        }
        const sa = String(va), sb = String(vb)
        return order === 'descending' ? sb.localeCompare(sa) : sa.localeCompare(sb)
      })
    },
    async refresh() {
      this.$message.info('重新计算中...')
      const id = this.$route.params.id
      try {
        const def = await getStatTable(id)
        this.statName = def.name
        this.statDescription = def.description || ''
        const data = await calculateStatTable(id)
        this.rawData = data
        this.processData(data)
        this.$message.success('计算完成')
      } catch (e) { this.$message.error('计算失败: ' + e.message) }
    },
    goBack() {
      this.$router.push('/stat-tables')
    },
    exportResult() {
      if (!this.displayData.length) return
      const suffix = this.dataUnit === 'wan' ? '(万元)' : ''
      const ws = XLSX.utils.json_to_sheet(this.displayData.map(row => {
        const obj = {}
        for (const col of this.displayColumns) {
          const rawVal = row[col + '_raw']
          obj[col] = rawVal !== undefined ? rawVal : row[col]
        }
        return obj
      }))
      const wb = XLSX.utils.book_new()
      XLSX.utils.book_append_sheet(wb, ws, '统计结果')
      XLSX.writeFile(wb, (this.statName || '统计结果') + suffix + '.xlsx')
    }
  }
}
</script>

<style scoped>
.el-table th { background-color: #f5f7fa !important; }
.el-card { margin: 0; }
</style>
