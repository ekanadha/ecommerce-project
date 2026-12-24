import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import ProductCard from '../components/ProductCard'
import { useAuth } from '../context/AuthContext'
import { orderApi, productApi } from '../services/api'

export default function ProductsPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [placingProductId, setPlacingProductId] = useState(null)

  useEffect(() => {
    productApi.getAll()
      .then(setProducts)
      .catch((exception) => setError(exception.message))
      .finally(() => setLoading(false))
  }, [])

  const placeOrder = async (product, quantity) => {
    if (!user || !localStorage.getItem('token')) {
      navigate('/login')
      return
    }
    setError('')
    setMessage('')
    setPlacingProductId(product.id)
    try {
      const order = await orderApi.place({
        items: [{ productId: product.id, quantity }],
      })
      setMessage(`Order ${order.id} placed successfully.`)
      try {
        const updated = await productApi.getAll()
        setProducts(updated)
      } catch {
        setError('Order placed, but product stock could not be refreshed. Reload the page to see current stock.')
      }
    } catch (exception) {
      setError(exception instanceof TypeError
        ? 'Unable to reach the order service. Check that it is running and try again.'
        : exception.message || 'The order could not be placed. Please try again.')
    } finally {
      setPlacingProductId(null)
    }
  }

  return (
    <main className="container">
      <h1>Products</h1>
      {error && <div className="alert error">{error}</div>}
      {message && <div className="alert success">{message}</div>}
      {loading ? (
        <p>Loading products...</p>
      ) : (
        <div className="product-grid">
          {products.map((product) => (
            <ProductCard
              key={product.id}
              product={product}
              onBuy={placeOrder}
              isOrdering={placingProductId === product.id}
            />
          ))}
          {!products.length && <p>No products available.</p>}
        </div>
      )}
    </main>
  )
}
