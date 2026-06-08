import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from './api'

export default function MenuAdmin() {
  const navigate = useNavigate()
  const [categories, setCategories] = useState([])
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [newCategory, setNewCategory] = useState('')
  const [form, setForm] = useState({ name: '', price: '', categoryId: '' })

  const load = async () => {
    const [cats, allItems] = await Promise.all([api.adminCategories(), api.adminMenu()])
    setCategories(cats)
    setItems(allItems)
    if (!form.categoryId && cats.length) {
      setForm(f => ({ ...f, categoryId: String(cats[0].id) }))
    }
  }

  useEffect(() => { load().catch(e => setError(e.message)) }, [])

  const addCategory = async (e) => {
    e.preventDefault()
    setError('')
    try {
      await api.createCategory({ name: newCategory })
      setNewCategory('')
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  const addItem = async (e) => {
    e.preventDefault()
    setError('')
    try {
      await api.createMenuItem({
        name: form.name,
        price: Number(form.price),
        categoryId: Number(form.categoryId),
      })
      setForm(f => ({ ...f, name: '', price: '' }))
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  const saveItem = async (item, updates) => {
    setError('')
    try {
      await api.updateMenuItem(item.id, updates)
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  const deactivate = async (id) => {
    if (!confirm('Hide this item from the POS menu?')) return
    setError('')
    try {
      await api.deactivateMenuItem(id)
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  const saveCategory = async (category) => {
    setError('')
    try {
      await api.updateCategory(category.id, { name: category.name })
      await load()
    } catch (err) {
      setError(err.message)
      await load()
    }
  }

  const removeCategory = async (category) => {
    const inUse = items.filter(i => i.categoryId === category.id).length
    if (inUse > 0) {
      setError(`Cannot delete "${category.name}" — ${inUse} menu item(s) still use this category`)
      return
    }
    if (!confirm(`Delete category "${category.name}"?`)) return
    setError('')
    try {
      await api.deleteCategory(category.id)
      await load()
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="app">
      <div className="header">
        <div>
          <button className="secondary" onClick={() => navigate('/')}>← Back to POS</button>
          <h1 style={{ display: 'inline', marginLeft: '1rem' }}>Menu Setup</h1>
        </div>
        <span className="muted">Manage food, drinks & prices</span>
      </div>
      {error && <p className="error">{error}</p>}

      <div className="layout">
        <div className="card">
          <h3>Categories</h3>
          {categories.map(c => (
            <div key={c.id} className="menu-item">
              <input
                value={c.name}
                onChange={e => setCategories(categories.map(cat => cat.id === c.id ? { ...cat, name: e.target.value } : cat))}
                onBlur={() => saveCategory(c)}
                style={{ flex: 1 }}
              />
              <button className="danger" onClick={() => removeCategory(c)} title="Delete category">×</button>
            </div>
          ))}
          <form onSubmit={addCategory} style={{ marginTop: '1rem', display: 'flex', gap: '0.5rem' }}>
            <input placeholder="New category (e.g. Mains)" value={newCategory} onChange={e => setNewCategory(e.target.value)} required />
            <button className="primary" type="submit">Add</button>
          </form>

          <h3 style={{ marginTop: '1.5rem' }}>Add menu item</h3>
          <form onSubmit={addItem}>
            <input placeholder="Item name" value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} required style={{ marginBottom: '0.5rem' }} />
            <input type="number" step="0.01" min="0.01" placeholder="Price" value={form.price} onChange={e => setForm({ ...form, price: e.target.value })} required style={{ marginBottom: '0.5rem' }} />
            <select value={form.categoryId} onChange={e => setForm({ ...form, categoryId: e.target.value })} required style={{ marginBottom: '0.5rem' }}>
              {categories.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
            <button className="primary" type="submit">Add item</button>
          </form>
        </div>

        <div className="card">
          <h3>All menu items</h3>
          <p className="muted">Edit price inline. Changes apply immediately on the POS.</p>
          {items.map(item => (
            <div key={item.id} className="menu-item" style={{ opacity: item.available ? 1 : 0.5 }}>
              <div style={{ flex: 1 }}>
                <input
                  value={item.name}
                  onChange={e => setItems(items.map(i => i.id === item.id ? { ...i, name: e.target.value } : i))}
                  onBlur={() => saveItem(item, { name: item.name })}
                  style={{ marginBottom: '0.25rem' }}
                />
                <div className="muted">{item.categoryName} {!item.available && '(hidden)'}</div>
              </div>
              <div style={{ display: 'flex', gap: '0.5rem', alignItems: 'center' }}>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  value={item.price}
                  style={{ width: '90px' }}
                  onChange={e => setItems(items.map(i => i.id === item.id ? { ...i, price: e.target.value } : i))}
                  onBlur={() => saveItem(item, { price: Number(item.price) })}
                />
                <button className="secondary" onClick={() => saveItem(item, { available: !item.available })}>
                  {item.available ? 'Hide' : 'Show'}
                </button>
                <button className="danger" onClick={() => deactivate(item.id)}>×</button>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}
