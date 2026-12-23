# Stock Reservation API

A Java 25 and Spring Boot API for creating products, checking available stock, and reserving units in PostgreSQL. When two requests compete for the last unit, one receives `200 OK`, the other receives `409 Conflict`, and the stored stock ends at zero.

## Set up PostgreSQL in pgAdmin 4

These steps assume a local PostgreSQL server listening on port `5432`. The project has been tested with PostgreSQL 18. If you already have the database, role, and table, continue to the Windows setup below.

1. Connect to your local server in pgAdmin as the `postgres` administrator. Right-click **Databases → Create → Database**, enter `stock_reservation`, and save.
2. Right-click **Login/Group Roles → Create → Login/Group Role**. Enter `stock_app` under **General**, set a password under **Definition**, enable **Can login?** under **Privileges**, and save.
3. Right-click the new **stock_reservation** database and open **Query Tool**. Run the following SQL with **F5**. The grants let the app connect and use the schema. Creating the table under `stock_app` makes that role the table owner.

```sql
GRANT CONNECT ON DATABASE stock_reservation TO stock_app;
GRANT USAGE, CREATE ON SCHEMA public TO stock_app;

BEGIN;
SET LOCAL ROLE stock_app;

CREATE TABLE public.products (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name TEXT NOT NULL CHECK (btrim(name) <> ''),
    stock INTEGER NOT NULL CHECK (stock >= 0)
);

COMMIT;
```

Run `SELECT id, name, stock FROM public.products;` to verify the table. An empty result with three column headers is expected on a fresh setup. Spring validates this table on startup.

## Run on Windows

Install a **JDK 25** and open PowerShell in the project folder containing `pom.xml` and `mvnw.cmd`. The Maven Wrapper is included.

1. Run `.\mvnw.cmd -version` and check that it reports Java 25.
2. Create a file named `.env` beside `pom.xml`. Add the line below, replacing the placeholder with the password you set for `stock_app`. Git ignores this file.

```properties
STOCK_DB_PASSWORD=your_local_password
```

3. Start the API and leave this terminal open.

```powershell
.\mvnw.cmd spring-boot:run
```

4. In a second PowerShell terminal, check the server, create a product, and reserve two of its five units. Use the ID from the POST response so the example works on an existing database too.

```powershell
$base = 'http://localhost:8081'
Invoke-RestMethod "$base/health"

$product = Invoke-RestMethod -Method Post -Uri "$base/products" -ContentType 'application/json' -Body '{"name":"Notebook","stock":5}'
$productUrl = "$base/products/$($product.id)"
Invoke-RestMethod -Method Post -Uri "$productUrl/reservations" -ContentType 'application/json' -Body '{"quantity":2}'
Invoke-RestMethod -Uri $productUrl
```

The last two commands should both show stock `3`. In Postman, use the same URLs and choose **Body → raw → JSON** for the POST requests. Press **Ctrl+C** in the server terminal to stop the API.

## Demonstrate two requests competing for the last unit

With PostgreSQL running and the local credentials configured, run the integration test from the project folder. The test starts its own HTTP server on an available port.

```powershell
.\mvnw.cmd '-Dtest=PostgresReservationIT' test
```

The [integration test](src/test/java/com/ujwol/stock_reservation_api/PostgresReservationIT.java) creates a product with **one** unit. Two worker threads wait at a Java `CyclicBarrier`. Once both arrive, each sends an HTTP POST reserving one unit of that same product.

| Check | Required result |
| --- | --- |
| HTTP responses, in either order | Exactly one `200 OK` and one `409 Conflict` |
| Stock read back from PostgreSQL after both responses | `0` |

Look for **1 test run, 0 failures, 0 errors** and **BUILD SUCCESS**. Those assertions are what make the test pass. It removes its test product afterward.

The [repository](src/main/java/com/ujwol/stock_reservation_api/ProductRepository.java) checks availability and subtracts stock in a single database update. Its condition includes `stock >= quantity`. Once the winning transaction takes the last unit, the other update affects zero rows and the API returns a conflict.

## Run the everyday tests

```powershell
.\mvnw.cmd test
```

This runs the H2-backed suite, including product creation, lookup, reservation validation, and insufficient stock. Run the explicit `PostgresReservationIT` command above to exercise concurrent requests against PostgreSQL.
