import { useEffect, useState } from 'react'
import { Routes, Route, useNavigate, useParams, Navigate } from 'react-router-dom'
import { api } from './api'
import MenuAdmin from './MenuAdmin.jsx'

function money(n) {
  return `RM ${Number(n).toFixed(2)}`
}

function TablesPage() {
  const navigate = useNavigate()
  const [tables, setTables] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    api.tables().then(setTables).catch(e => setError(e.message))
  }, [])

  return (
    <div className="app">
      <div className="header">
        <h1>OrderUp POS</h1>
        <div style={{ display: 'flex', gap: '0.75rem', alignItems: 'center' }}>
          <span className="muted">Smart café point of sale</span>
          <button className="secondary" onClick={() => navigate('/menu-setup')}>Menu Setup</button>
        </div>
      </div>
      {error && <p className="error">{error}</p>}
      <div className="grid">
        {tables.map(t => (
          <div
            key={t.id}
            className={`card table-card ${t.status.toLowerCase()}`}
            onClick={() => navigate(`/tables/${t.id}`)}
          >
            <h3>Table {t.tableNumber}</h3>
            <p>{t.status}</p>
            {t.activeOrderId && <p className="muted">Order #{t.activeOrderId}</p>}
          </div>
        ))}
      </div>
    </div>
  )
}

function OrderPage() {
  const { tableId } = useParams()
  const navigate = useNavigate()
  const [menu, setMenu] = useState([])
  const [selectedTable, setSelectedTable] = useState(null)
  const [order, setOrder] = useState(null)
  const [error, setError] = useState('')
  const [aiText, setAiText] = useState('2 cappuccinos, 1 almond croissant, 1 latte oat milk no sugar')
  const [parsed, setParsed] = useState(null)
  const [loading, setLoading] = useState(false)
  const [payMethod, setPayMethod] = useState('CARD')
  const [splitCount, setSplitCount] = useState(1)
  const [pageLoading, setPageLoading] = useState(true)

  const refreshTables = () => api.tables()

  useEffect(() => {
    const load = async () => {
      setPageLoading(true)
      setError('')
      try {
        const [list, menuItems] = await Promise.all([api.tables(), api.menu()])
        setMenu(menuItems)
        const table = list.find(t => String(t.id) === String(tableId))
        if (!table) {
          navigate('/', { replace: true })
          return
        }
        setSelectedTable(table)
        if (table.activeOrderId) {
          setOrder(await api.getOrder(table.activeOrderId))
        } else {
          setOrder(null)
        }
      } catch (e) {
        setError(e.message)
      } finally {
        setPageLoading(false)
      }
    }
    load()
  }, [tableId, navigate])

  const ensureOrder = async () => {
    if (order?.id) return order
    const created = await api.openOrder(selectedTable.id)
    setOrder(created)
    return created
  }

  const goBackToTables = async () => {
    try {
      if (order?.id && (!order.items || order.items.length === 0)) {
        await api.cancelOrder(order.id)
      }
    } catch {
      // ignore
    }
    navigate('/')
  }

  const addMenuItem = async (item) => {
    try {
      const current = await ensureOrder()
      const updated = await api.addItems(current.id, [{ menuItemId: item.id, quantity: 1, notes: null }])
      setOrder(updated)
      await refreshTables()
    } catch (e) {
      setError(e.message)
    }
  }

  const removeLine = async (itemId) => {
    try {
      const updated = await api.removeItem(order.id, itemId)
      setOrder(updated || null)
      await refreshTables()
    } catch (e) {
      setError(e.message)
    }
  }

  const changeQty = async (itemId, delta) => {
    const line = order?.items?.find(i => i.id === itemId)
    if (!line) return
    const newQty = line.quantity + delta
    try {
      if (newQty < 1) {
        setOrder((await api.removeItem(order.id, itemId)) || null)
      } else {
        setOrder(await api.updateItemQty(order.id, itemId, newQty))
      }
      await refreshTables()
    } catch (e) {
      setError(e.message)
    }
  }

  const sendToKitchen = async () => {
    if (!order?.id) return
    try {
      setOrder(await api.updateStatus(order.id, 'SENT_TO_KITCHEN'))
    } catch (e) {
      setError(e.message)
    }
  }

  const parseWithAi = async () => {
    setError('')
    setParsed(null)
    setLoading(true)
    try {
      setParsed(await api.parseOrder(selectedTable.id, aiText))
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  const confirmParsed = async () => {
    if (!parsed?.items?.length) return
    try {
      const current = await ensureOrder()
      const items = parsed.items.map(i => ({
        menuItemId: i.menuItemId,
        quantity: i.quantity,
        notes: i.notes || null,
      }))
      setOrder(await api.addItems(current.id, items))
      setParsed(null)
      await refreshTables()
    } catch (e) {
      setError(e.message)
    }
  }

  const pay = async () => {
    if (!order?.id) return
    try {
      const updated = await api.pay(order.id, {
        amount: order.balanceDue,
        method: payMethod,
        splitCount: splitCount > 1 ? splitCount : null,
      })
      if (updated.status === 'PAID') {
        navigate('/')
      } else {
        setOrder(updated)
        await refreshTables()
      }
    } catch (e) {
      setError(e.message)
    }
  }

  if (pageLoading) {
    return <div className="app"><p className="muted">Loading table…</p></div>
  }

  return (
    <div className="app">
      <div className="header">
        <div>
          <button className="secondary" onClick={goBackToTables}>← Tables</button>
          <h2 style={{ display: 'inline', marginLeft: '1rem' }}>
            Table {selectedTable?.tableNumber}
            {order?.id ? ` · Order #${order.id}` : ' · New order'}
          </h2>
        </div>
        <span className="muted">Status: {order?.status || 'OPEN'}</span>
      </div>
      {error && <p className="error">{error}</p>}

      <div className="layout">
        <div className="card">
          <h3>Menu</h3>
          {menu.map(item => (
            <div key={item.id} className="menu-item">
              <div>
                <strong>{item.name}</strong>
                <div className="muted">{item.categoryName}</div>
              </div>
              <div>
                <span style={{ marginRight: '0.5rem' }}>{money(item.price)}</span>
                <button className="primary" onClick={() => addMenuItem(item)}>Add</button>
              </div>
            </div>
          ))}

          <div className="ai-box">
            <h3>AI Order Capture</h3>
            <p className="muted">Type what the guest said — AI maps it to menu items.</p>
            <textarea rows={3} value={aiText} onChange={e => setAiText(e.target.value)} />
            <div style={{ marginTop: '0.5rem', display: 'flex', gap: '0.5rem' }}>
              <button className="primary" onClick={parseWithAi} disabled={loading}>
                {loading ? 'Parsing…' : 'Parse with AI'}
              </button>
              {parsed && <button className="secondary" onClick={confirmParsed}>Add to order</button>}
            </div>
            {parsed && (
              <ul>
                {parsed.items.map((i, idx) => (
                  <li key={idx}>{i.quantity}x {i.menuItemName} {i.notes ? `(${i.notes})` : ''}</li>
                ))}
              </ul>
            )}
          </div>
        </div>

        <div className="card">
          <h3>Current Order</h3>
          {order?.items?.length ? order.items.map(line => (
            <div key={line.id} className="order-line">
              <div className="order-line-left">
                <span>{line.menuItemName} {line.notes ? `(${line.notes})` : ''}</span>
                <div className="qty-controls">
                  <button type="button" className="secondary qty-btn" onClick={() => changeQty(line.id, -1)}>−</button>
                  <span className="qty-value">{line.quantity}</span>
                  <button type="button" className="secondary qty-btn" onClick={() => changeQty(line.id, 1)}>+</button>
                </div>
              </div>
              <span className="order-line-right">
                {money(line.lineTotal)}
                <button type="button" className="danger qty-btn" onClick={() => removeLine(line.id)}>×</button>
              </span>
            </div>
          )) : <p className="muted">No items yet — add food to start the order</p>}

          <div className="totals">
            <div>Subtotal: {money(order?.subtotal || 0)}</div>
            <div>SST (6%): {money(order?.tax || 0)}</div>
            <div>Service (10%): {money(order?.serviceCharge || 0)}</div>
            <div><strong>Total: {money(order?.total || 0)}</strong></div>
            <div>Paid: {money(order?.amountPaid || 0)}</div>
            <div><strong>Balance: {money(order?.balanceDue || 0)}</strong></div>
          </div>

          {order?.items?.length > 0 && (
            <div style={{ marginTop: '1rem', display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
              <button className="secondary" onClick={sendToKitchen}>Send to Kitchen</button>
            </div>
          )}

          {order?.balanceDue > 0 && (
            <div style={{ marginTop: '1rem' }}>
              <h4>Payment</h4>
              <select value={payMethod} onChange={e => setPayMethod(e.target.value)}>
                <option value="CARD">Card</option>
                <option value="CASH">Cash</option>
              </select>
              <div style={{ marginTop: '0.5rem' }}>
                <label>Split evenly by: </label>
                <input type="number" min="1" value={splitCount} onChange={e => setSplitCount(Number(e.target.value))} style={{ width: '80px', display: 'inline-block' }} />
              </div>
              <button className="primary" style={{ marginTop: '0.75rem' }} onClick={pay}>
                {splitCount > 1 ? `Pay ${money(order.total / splitCount)} (split ${splitCount})` : `Pay ${money(order.balanceDue)}`}
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<TablesPage />} />
      <Route path="/tables/:tableId" element={<OrderPage />} />
      <Route path="/menu-setup" element={<MenuAdmin />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
