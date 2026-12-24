# devsecops-ecommerce

A simple beginner-friendly e-commerce application prepared for a future DevSecOps implementation. It contains exactly three independent Spring Boot backend microservices and does not require Docker or Kubernetes.

## Architecture

- React 18 + Vite frontend
- `user-service` on port 8081: registration, login, profiles, JWT generation
- `product-service` on port 8082: catalog and stock operations
- `order-service` on port 8083: orders and cancellation
- Separate MySQL databases: `user_db`, `product_db`, `order_db`

The order service calls the product service synchronously over HTTP with Spring RestClient. Product stock is protected by a dedicated `X-INTERNAL-API-KEY` header. The services do not share databases.

### Distributed transaction limitation

Order placement and stock reservation use separate databases and separate HTTP/database transactions. There is no single distributed transaction:

1. The product service reserves stock.
2. The order service saves the order.
3. If order persistence fails, the order service attempts to restore stock.

Stock restoration is attempted if order persistence fails. Cancel and delete operations restore stock only once by checking order status before restoration. If stock restoration cannot be confirmed, the API returns a service or database error and an operator may need to reconcile the product database. No automated compensation or durable outbox is included in this learning implementation.

## Technologies

- Java 21
- Spring Boot 3.3.5
- Spring Web, Security, Validation, Data JPA, Actuator
- MySQL 8
- JJWT
- Springdoc OpenAPI / Swagger UI
- Maven
- React/Vite reserved for Phase 2

## Folder structure

```text
devsecops-ecommerce/
  backend/
    user-service/
    product-service/
    order-service/
  database/init.sql
  frontend/
    src/
      components/
      pages/
      services/
      context/
  .env.example
  README.md
```

## Database setup

Start MySQL 8 and run `database/init.sql` using a MySQL administrator account. The script creates:

- `user_db`
- `product_db`
- `order_db`
- `user_app`, `product_app`, and `order_app` application users

Replace the placeholder passwords in `init.sql` before using it. It intentionally contains no real production password.

Each service has an independent JPA datasource and uses `spring.jpa.hibernate.ddl-auto=update`.

## OrderItem database migration

For an existing `order_db`, run [database/migrations/001_add_order_items.sql](database/migrations/001_add_order_items.sql) once using a MySQL account that can alter `orders` and create `order_items`. Back up the database first.

The migration:

- creates the `order_items` table and foreign key to `orders`
- makes the legacy single-product order columns nullable
- copies existing single-product orders into `order_items` once

`spring.jpa.hibernate.ddl-auto=update` can create the table for a fresh database, but it is not a production migration mechanism and should not be expected to preserve or transform existing order data automatically.

## Environment variables

Copy `.env.example` to `.env` for reference, but do not commit the resulting file.

| Variable | Used by | Purpose |
|---|---|---|
| `DB_HOST` | All services | Database host, default `localhost` |
| `DB_PORT` | All services | Database port, default `3306` |
| `DB_NAME` | All services | Service-specific database name |
| `DB_USERNAME` | All services | Service-specific database user |
| `DB_PASSWORD` | All services | Service database password |
| `JWT_SECRET` | All services | Shared JWT signing secret |
| `JWT_EXPIRATION` | User service | Token lifetime in milliseconds |
| `PRODUCT_SERVICE_URL` | Order service | Product service URL |
| `INTERNAL_SERVICE_API_KEY` | Product and order services | Shared service-to-service API key |
| `ADMIN_NAME` | User service | Initial admin name |
| `ADMIN_EMAIL` | User service | Initial admin email |
| `ADMIN_PASSWORD` | User service | Initial admin password |

Use the same `JWT_SECRET` and `INTERNAL_SERVICE_API_KEY` values across the services. `JWT_EXPIRATION` is 3600000 milliseconds (one hour).

Example environment values for one shell:

```text
JWT_SECRET=replace-with-at-least-32-character-random-secret
JWT_EXPIRATION=3600000
INTERNAL_SERVICE_API_KEY=replace-with-random-internal-api-key
ADMIN_NAME=Initial Admin
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=replace-with-strong-admin-password
```

## Initial ADMIN configuration

Set `ADMIN_NAME`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD` before starting `user-service`. The user service creates this account only when no existing ADMIN role is found. The password is stored as a BCrypt hash.

Use a service-specific database configuration:

- user: `DB_NAME=user_db`, `DB_USERNAME=user_app`
- product: `DB_NAME=product_db`, `DB_USERNAME=product_app`
- order: `DB_NAME=order_db`, `DB_USERNAME=order_app`

## Start the services manually

Run these commands in separate terminals. They are documentation only and are not executed by this project.

```bash
cd backend/user-service
mvn spring-boot:run
```

```bash
cd backend/product-service
mvn spring-boot:run
```

```bash
cd backend/order-service
mvn spring-boot:run
```

Set each service's environment variables in the terminal or process environment before starting it.

## Start the frontend

From the `frontend` directory:

```bash
npm install
npm run dev
```

The frontend uses `http://localhost:5173`. Copy `frontend/.env.example` to `frontend/.env` and adjust the service URLs if needed.

## Swagger UI

- User: http://localhost:8081/swagger-ui.html
- Product: http://localhost:8082/swagger-ui.html
- Order: http://localhost:8083/swagger-ui.html

Swagger bearer authentication uses the `bearerAuth` scheme. Enter only the JWT token, not the `Bearer` prefix.

Actuator exposes only `/actuator/health` for each service.

## REST API endpoints

### User service

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| GET | `/api/users/me` | Authenticated |
| GET | `/api/users` | ADMIN |
| PUT | `/api/users/{id}` | Owner or ADMIN |
| DELETE | `/api/users/{id}` | ADMIN |

### Product service

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/products` | ADMIN |
| GET | `/api/products` | Public |
| GET | `/api/products/{id}` | Public |
| PUT | `/api/products/{id}` | ADMIN |
| DELETE | `/api/products/{id}` | ADMIN |
| GET | `/api/internal/products/{id}/availability` | Internal API key |
| POST | `/api/internal/products/{id}/reserve` | Internal API key |
| POST | `/api/internal/products/{id}/restore` | Internal API key |

### Order service

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/orders` | Authenticated |
| GET | `/api/orders/my-orders` | Authenticated |
| GET | `/api/orders/{id}` | Owner or ADMIN |
| GET | `/api/orders` | ADMIN |
| PUT | `/api/orders/{id}/cancel` | Owner or ADMIN |
| DELETE | `/api/orders/{id}` | ADMIN |

## Complete workflow

Register a user:

```bash
curl -X POST http://localhost:8081/api/auth/register ^
  -H "Content-Type: application/json" ^
  -d "{\"name\":\"John\",\"email\":\"john@gmail.com\",\"password\":\"password123\"}"
```

Login as that user:

```bash
curl -X POST http://localhost:8081/api/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"email\":\"john@gmail.com\",\"password\":\"password123\"}"
```

Login as the initial ADMIN:

```bash
curl -X POST http://localhost:8081/api/auth/login ^
  -H "Content-Type: application/json" ^
  -d "{\"email\":\"admin@example.com\",\"password\":\"replace-with-strong-admin-password\"}"
```

Create a product with the ADMIN JWT:

```bash
curl -X POST http://localhost:8082/api/products ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer ADMIN_JWT" ^
  -d "{\"name\":\"Laptop\",\"description\":\"Dell Laptop\",\"price\":55000,\"quantity\":10}"
```

View products:

```bash
curl http://localhost:8082/api/products
curl http://localhost:8082/api/products/1
```

Place an order with the USER JWT:

```bash
curl -X POST http://localhost:8083/api/orders ^
  -H "Content-Type: application/json" ^
  -H "Authorization: Bearer USER_JWT" ^
  -d "{\"items\":[{\"productId\":1,\"quantity\":2},{\"productId\":2,\"quantity\":1}]}"
```

View order history:

```bash
curl -H "Authorization: Bearer USER_JWT" ^
  http://localhost:8083/api/orders/my-orders
```

Cancel an order:

```bash
curl -X PUT -H "Authorization: Bearer USER_JWT" ^
  http://localhost:8083/api/orders/1/cancel
```

Verify stock:

```bash
curl http://localhost:8082/api/products/1
```

## Common errors and troubleshooting

- `401 UNAUTHORIZED`: missing, malformed, expired, or incorrectly signed JWT.
- `403 FORBIDDEN`: the authenticated user does not have the required role or ownership.
- `404 NOT_FOUND`: the user, product, or order does not exist.
- `409 DUPLICATE_EMAIL`: the email is already registered.
- `409 INSUFFICIENT_STOCK`: the product does not have enough quantity.
- `409 ORDER_ALREADY_CANCELLED`: the order was already cancelled.
- `503 SERVICE_UNAVAILABLE`: product service cannot be reached or does not respond successfully.
- `DATABASE_ERROR`: the database is unavailable or a query failed.

Verify that:

1. MySQL is running and the three databases exist.
2. Each service uses the correct database name and dedicated database credentials.
3. All services use exactly the same `JWT_SECRET`.
4. Product and order services use exactly the same `INTERNAL_SERVICE_API_KEY`.
5. `PRODUCT_SERVICE_URL` points to `http://localhost:8082`.
6. The administrator environment variables are set before the first user-service start.
