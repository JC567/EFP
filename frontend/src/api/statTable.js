import api from './index'

export function getStatTableList() {
  return api.get('/stat-table/list')
}

export function getStatTable(id) {
  return api.get(`/stat-table/${id}`)
}

export function getStatTableFields(id) {
  return api.get(`/stat-table/${id}/fields`)
}

export function saveStatTable(data) {
  return api.post('/stat-table/save', data)
}

export function deleteStatTable(id) {
  return api.post(`/stat-table/delete/${id}`)
}

export function calculateStatTable(id) {
  return api.get(`/stat-table/calculate/${id}`)
}
