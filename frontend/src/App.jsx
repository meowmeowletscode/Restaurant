import { useEffect, useState } from 'react'
import { api } from './api'
import MenuAdmin from './MenuAdmin.jsx'

function money(n) {
  return `$${Number(n).toFixed(2)}`
}

export default function App() {
  const [view, setView] = useState('tables')
  const [tables, setTables] = useState([])
  const [menu, setMenu] = useState([])
  const [selectedTable, setSelectedTable] = useState(null)
  const [order, setOrder] = useState(null)
  const [error, setError] = useState('')
  const [aiText, setAiText] = useState('2 cappuccinos, 1 almond croissant, 1 latte oat milk no sugar')
  const [parsed, setParsed] = useState(null)
  const [loading, setLoading] = useState(false)
  const [payMethod, setPayMethod] = useState('CARD')
  const [splitCount, setSplitCount] = useState(1)

  const refreshTables = async () => {
    setTables(await api.tables())
  }

  const refreshMenu = async () => {
    setMenu(await api.menu())
  }

  useEffect(() => {
    refreshTables()
    refreshMenu()
  }, [])

  const openTable = async (table) => {
    setError('')
    setSelectedTable(table)
    try {
      let currentOrder
      if (table.activeOrderId) {
        currentOrder = await api.getOrder(table.activeOrderId)
      } else {
        currentOrder = await api.openOrder(table.id)
        await refreshTables()
      }
      setOrder(currentOrder)
      setView('order')
    } catch (e) {
      setError(e.message)
    }
  }

  const addMenuItem = async (item) => {
    try {
      const updated = await api.addItems(order.id, [{ menuItemId: item.id, quantity: 1, notes: null }])
      setOrder(updated)
      await refreshTables()
    } catch (e) {
      setError(e.message)
    }
  }

  const removeLine = async (itemId) => {
    try {
      setOrder(await api.removeItem(order.id, itemId))
    } catch (e) {
      setError(e.message)
    }
  }

  const sendToKitchen = async () => {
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
      const result = await api.parseOrder(selectedTable.id, aiText)
      setParsed(result)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  const confirmParsed = async () => {
    if (!parsed?.items?.length) return
    try {
      const items = parsed.items.map(i => ({
        menuItemId: i.menuItemId,
        quantity: i.quantity,
        notes: i.notes || null,
      }))
      setOrder(await api.addItems(order.id, items))
      setParsed(null)
      await refreshTables()
    } catch (e) {
      setError(e.message)
    }
  }

  const pay = async () => {
    try {
      const updated = await api.pay(order.id, {
        amount: order.balanceDue,
        method: payMethod,
        splitCount: splitCount > 1 ? splitCount : null,
      })
      setOrder(updated)
      await refreshTables()
      if (updated.status === 'PAID') {
        setView('tables')
        setOrder(null)
        setSelectedTable(null)
      }
    } catch (e) {
      setError(e.message)
    }
  }

  if (view === 'menu-admin') {
    return <MenuAdmin onBack={() => { setView('tables'); refreshMenu() }} />
  }

  if (view === 'tables') {
    return (
      <div className="app">
        <div className="header">
          <h1>OrderUp POS</h1>
          <div style={{ display: 'flex', gap: '0.75rem', alignItems: 'center' }}>
            <span className="muted">Smart café point of sale</span>
            <button className="secondary" onClick={() => setView('menu-admin')}>Menu Setup</button>
          </div>
        </div>
        {error && <p className="error">{error}</p>}
        <div className="grid">
          {tables.map(t => (
            <div key={t.id} className={`card table-card ${t.status.toLowerCase()}`} onClick={() => openTable(t)}>
              <h3>Table {t.tableNumber}</h3>
              <p>{t.status}</p>
              {t.activeOrderId && <p className="muted">Order #{t.activeOrderId}</p>}
            </div>
          ))}
        </div>
      </div>
    )
  }

  return (
    <div className="app">
      <div className="header">
        <div>
          <button className="secondary" onClick={() => { setView('tables'); refreshTables() }}>← Tables</button>
          <h2 style={{ display: 'inline', marginLeft: '1rem' }}>Table {selectedTable?.tableNumber} · Order #{order?.id}</h2>
        </div>
        <span className="muted">Status: {order?.status}</span>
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
              <span>{line.quantity}x {line.menuItemName} {line.notes ? `(${line.notes})` : ''}</span>
              <span>
                {money(line.lineTotal)}
                <button className="danger" style={{ marginLeft: '0.5rem' }} onClick={() => removeLine(line.id)}>×</button>
              </span>
            </div>
          )) : <p className="muted">No items yet</p>}

          <div className="totals">
            <div>Subtotal: {money(order?.subtotal || 0)}</div>
            <div>SST (6%): {money(order?.tax || 0)}</div>
            <div>Service (10%): {money(order?.serviceCharge || 0)}</div>
            <div><strong>Total: {money(order?.total || 0)}</strong></div>
            <div>Paid: {money(order?.amountPaid || 0)}</div>
            <div><strong>Balance: {money(order?.balanceDue || 0)}</strong></div>
          </div>

          <div style={{ marginTop: '1rem', display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            <button className="secondary" onClick={sendToKitchen}>Send to Kitchen</button>
          </div>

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
