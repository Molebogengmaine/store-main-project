# **Store Application**

The Store application is a Spring Boot REST API for managing customers, orders, and products backed by PostgreSQL.
This implementation extends the starter project with order lookup, customer name search, product management, order/product associations, and query-specific fetch optimisation for the GET endpoints.

### **Prerequisites**
* Java 17
* PostgreSQL 16.2
* Docker (optional, for running PostgreSQL)
  By default, the application expects PostgreSQL on localhost:5433 with:
* Database: store
* Username: admin
* Password: admin
* 
  **A local PostgreSQL instance can be started with:**
  docker run -d \
  --name postgres \
  --restart always \
  -e POSTGRES_USER=admin \
  -e POSTGRES_PASSWORD=admin \
  -e POSTGRES_DB=store \
  -v postgres:/var/lib/postgresql/data \
  -p 5433:5432 \
  postgres:16.2 \
  postgres -c wal_level=logical
* 
  _**Build and test**_
* 
  Run the complete test suite:
  ./gradlew clean test
  Apply the configured code formatting rules if required:
  ./gradlew spotlessApply
  On Windows, use gradlew.bat instead of ./gradlew.
  Running the application
  ./gradlew bootRun
  Liquibase applies the database schema migrations when the application starts. The project also contains sample data; see utils/README.md for additional data-generation information.

###   **Data model**

  The application models three main resources:
* Customer — has an ID, name, and zero or more orders.
* Order — has an ID and description, belongs to a customer, and can contain products.
* Product — has an ID and description and can occur in multiple orders.
  Orders and products have a many-to-many relationship represented by the order_product join table. The combination of order_id and product_id is unique in the join table so that the same product cannot be associated with the same order more than once.
  DTOs are used for API responses to avoid exposing the complete bidirectional JPA object graph. Order responses contain product summaries, while product responses expose the IDs of associated orders rather than recursively embedding complete orders.
  API
* NB- I have used Records for DTOs minimize boilerplate code

### **New API responsible for Products**
* GET /product — return all products together with their associated order IDs.
* GET /product/{id} — return a specific product and its associated order IDs. Returns 404 Not Found when the product does not exist.
* POST /product — create a product. Product creation uses a request DTO so callers do not need to submit the application's JPA entity graph directly.
  Example product creation request:
  {
  "description": "KFC family feast",
  "orderIds": [1]
  }
  If one or more supplied order IDs do not exist, the request is rejected rather than silently creating an incomplete association.

###   **Performance optimisation**

  Since it has been noted that the production database is not co-located with the application and therefore has high network latency. The existing application used lazy JPA relationships together with Hibernate batch fetching. Batch fetching reduced the classic N+1 query problem, but fetching related data could still require multiple database round trips.
  The GET response DTOs require related data — customers require their orders, orders require their customer and products, and products require their associated order IDs. Query-specific Spring Data JPA @EntityGraph fetch plans are therefore used for these access patterns.
  This approach:
* reduces additional lazy-loading round trips across the high-latency database connection;
* retrieves the relationships required by each response in the query used for that endpoint;
* retains LAZY association mappings as the default instead of globally switching relationships to EAGER fetching; and
* avoids loading related data automatically in use cases that do not require it.
  The generated Hibernate SQL was inspected during implementation to verify that the required associations are fetched through joins rather than subsequent batches of relationship queries.
  Performance trade-off
  Fetching collection relationships with joins can increase the number of physical rows returned because an order/customer can appear once for every associated collection element.

###   **Error handling**

  Resource lookups return 404 Not Found when the requested entity does not exist. Invalid referenced data is rejected with an appropriate client error, and database integrity violations are handled centrally rather than exposing an unhandled internal server error.
  Implementation assumptions
* Customer name searching is case-insensitive and matches substrings.
* Filtering is performed in PostgreSQL rather than in memory to avoid unnecessarily transferring the complete customer table.
* JPA associations remain lazy by default; fetch plans are selected for queries whose API responses require related entities.
* Product responses contain order IDs instead of full orders to keep the API response bounded and avoid circular serialization.


###   **The implementation covers the requested tasks:**

1. Order lookup by ID.
2. customer substring search.
3. GET endpoint performance optimisation to reduce database round trips.
4. Product persistence and API endpoints, including order/product associations and products in order responses.
5. Additional controller tests covering the new Product API behaviour.

**The OpenAPI contract is available through swagger**
http://localhost:8080/swagger-ui/index.html#/order-controller/createOrder

## **Docker**
- Docker
- Docker Compose
- ### Build and Start the Application

From the project root, run:
docker compose up --build

Once both containers are running, the API can be tested using:

curl http://localhost:8080/customer
curl http://localhost:8080/order
curl http://localhost:8080/product






Start the Application
Run:
docker compose up
