import { useState } from 'react'

export default function ProductCard({ product, onBuy, isOrdering = false }) {
  const [quantity, setQuantity] = useState('1')
  const selectedQuantity = Number(quantity)
  const validQuantity = Number.isInteger(selectedQuantity)
    && selectedQuantity > 0
    && selectedQuantity <= product.quantity

  return (
    <article className="card">
      <h3>{product.name}</h3>
      <p>{product.description || 'No description'}</p>
      <strong>₹{Number(product.price).toLocaleString('en-IN')}</strong>
      <p className={product.quantity > 0 ? 'in-stock' : 'out-stock'}>
        {product.quantity > 0 ? `${product.quantity} in stock` : 'Out of stock'}
      </p>
      {onBuy && (
        <>
          <label className="quantity-control">
            Quantity
            <input
              type="number"
              min="1"
              max={product.quantity}
              step="1"
              value={quantity}
              disabled={product.quantity < 1}
              onChange={(event) => setQuantity(event.target.value)}
            />
          </label>
          <button
            type="button"
            disabled={!validQuantity || isOrdering}
            onClick={() => onBuy(product, selectedQuantity)}
          >
            {isOrdering ? 'Placing Order...' : 'Place Order'}
          </button>
        </>
      )}
    </article>
  )
}
