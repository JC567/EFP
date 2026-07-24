import api from './index'

export function getDerivedFieldList() {
  return api.get('/derived-field/list')
}

export function getDerivedField(id) {
  return api.get(`/derived-field/${id}`)
}

export function saveDerivedField(data) {
  return api.post('/derived-field/save', data)
}

export function deleteDerivedField(id) {
  return api.post(`/derived-field/delete/${id}`)
}

export function testFormula(formula) {
  return api.post(`/derived-field/test-formula?formula=${encodeURIComponent(formula)}`)
}
