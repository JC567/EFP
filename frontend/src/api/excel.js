import api from './index'

export function importExcel(file, tableAlias, tableName) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('tableAlias', tableAlias)
  if (tableName) formData.append('tableName', tableName)
  return api.post('/excel/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
