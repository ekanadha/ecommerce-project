import { useEffect, useState } from 'react'
import { orderApi } from '../services/api'

function formatPrice(value) {
  const price = Number(value)
  return Number.isFinite(price) ? `₹${price.toLocaleString('en-IN')}` : '—'
}

export default function OrdersPage() {
  const [orders, setOrders] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const loadOrders = () => {
    setLoading(true)
    orderApi.getMyOrders()
      .then(setOrders)
      .catch((exception) => setError(exception.message))
      .finally(() => setLoading(false))
  }

  useEffect(loadOrders, [])

  const cancelOrder = async (id) => {
    setError('')
    setMessage('')
    try {
      await orderApi.cancel(id)
      setMessage(`Order ${id} was cancelled.`)
      loadOrders()
    } catch (exception) {
      setError(exception.message)
    }
  }

  return (
    <main className="container">
      <h1>My Orders</h1>
      {error && <div className="alert error">{error}</div>}
      {message && <div className="alert success">{message}</div>}
      {loading ? (
        <p>Loading orders...</p>
      ) : (
        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Product</th>
                <th>Quantity</th>
                <th>Unit Price</th>
                <th>Total</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {orders.map((order) => {
                const items = Array.isArray(order.items) ? order.items : []
                return (
                  <tr key={order.id}>
                    <td>{order.id}</td>
                    <td>
                      <div className="order-items">
                        {items.map((item, index) => (
                          <div key={`${item.productId}-${index}`}>
                            {item.productName || `Product ${item.productId}`}
                          </div>
                        ))}
                      </div>
                    </td>
                    <td>
                      <div className="order-items">
                        {items.map((item, index) => (
                          <div key={`${item.productId}-${index}`}>
                            {item.quantity != null && Number.isFinite(Number(item.quantity))
                              ? item.quantity
                              : '—'}
                          </div>
                        ))}
                      </div>
                    </td>
                    <td>
                      <div className="order-items">
                        {items.map((item, index) => (
                          <div key={`${item.productId}-${index}`}>
                            {formatPrice(item.unitPrice)}
                          </div>
                        ))}
                      </div>
                    </td>
                    <td>{formatPrice(order.totalPrice)}</td>
                    <td>{order.status}</td>
                    <td>
                      {order.status !== 'CANCELLED' && (
                        <button type="button" onClick={() => cancelOrder(order.id)}>
                          Cancel
                        </button>
                      )}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
          {!orders.length && <p>No orders found.</p>}
        </div>
      )}
    </main>
  )
}
