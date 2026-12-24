import { useEffect, useState } from 'react'
import { productApi } from '../services/api'

const emptyProduct = { name: '', description: '', price: '', quantity: '' }

export default function AdminPage() {
  const [products, setProducts] = useState([])
  const [form, setForm] = useState(emptyProduct)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const loadProducts = () => {
    productApi.getAll()
      .then(setProducts)
      .catch((exception) => setError(exception.message))
  }

  useEffect(loadProducts, [])

  const createProduct = async (event) => {
    event.preventDefault()
    setError('')
    setMessage('')
    try {
      await productApi.create({
        name: form.name,
        description: form.description,
        price: Number(form.price),
        quantity: Number(form.quantity),
      })
      setForm(emptyProduct)
      setMessage('Product created successfully.')
      loadProducts()
    } catch (exception) {
      setError(exception.message)
    }
  }

  const deleteProduct = async (id) => {
    setError('')
    setMessage('')
    try {
      await productApi.delete(id)
      setMessage(`Product ${id} deleted.`)
      loadProducts()
    } catch (exception) {
      setError(exception.message)
    }
  }

  return (
    <main className="container">
      <h1>Admin Product Management</h1>
      {error && <div className="alert error">{error}</div>}
      {message && <div className="alert success">{message}</div>}

      <form className="form-card admin-form" onSubmit={createProduct}>
        <h2>Create Product</h2>
        <label>
          Name
          <input
            required
            value={form.name}
            onChange={(event) => setForm({ ...form, name: event.target.value })}
          />
        </label>
        <label>
          Description
          <textarea
            value={form.description}
            onChange={(event) => setForm({ ...form, description: event.target.value })}
          />
        </label>
        <div className="form-row">
          <label>
            Price
            <input
              type="number"
              min="0.01"
              step="0.01"
              required
              value={form.price}
              onChange={(event) => setForm({ ...form, price: event.target.value })}
            />
          </label>
          <label>
            Quantity
            <input
              type="number"
              min="0"
              required
              value={form.quantity}
              onChange={(event) => setForm({ ...form, quantity: event.target.value })}
            />
          </label>
        </div>
        <button type="submit">Create Product</button>
      </form>

      <h2>Existing Products</h2>
      <div className="table-wrapper">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Name</th>
              <th>Price</th>
              <th>Quantity</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {products.map((product) => (
              <tr key={product.id}>
                <td>{product.id}</td>
                <td>{product.name}</td>
                <td>₹{Number(product.price).toLocaleString('en-IN')}</td>
                <td>{product.quantity}</td>
                <td>
                  <button type="button" className="danger" onClick={() => deleteProduct(product.id)}>
                    Delete
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </main>
  )
}
