import api from './index'

export function getTableList() {
  return api.get('/table-def/list-with-counts')
}

export function getTableFields(id) {
  return api.get(`/table-def/${id}/fields`)
}

export function getTableData(id, page, size) {
  const params = {}
  if (page && size) { params.page = page; params.size = size }
  return api.get(`/table-def/${id}/data`, { params })
}

export function getTableDataCount(id) {
  return api.get(`/table-def/${id}/data/count`)
}

export function deleteTableDef(id) {
  return api.post(`/table-def/delete/${id}`)
}

export function getAllTableData() {
  return api.get('/table-def/all-data')
}
