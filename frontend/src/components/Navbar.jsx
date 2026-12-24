import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export default function Navbar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <nav className="navbar">
      <Link className="brand" to="/">DevSecOps Store</Link>
      <div className="nav-links">
        <Link to="/">Products</Link>
        {user ? (
          <>
            <Link to="/orders">My Orders</Link>
            {user.role === 'ADMIN' && <Link to="/admin">Admin</Link>}
            <button className="button-link" type="button" onClick={handleLogout}>Logout</button>
          </>
        ) : (
          <>
            <Link to="/login">Login</Link>
            <Link to="/register">Register</Link>
          </>
        )}
      </div>
    </nav>
  )
}
