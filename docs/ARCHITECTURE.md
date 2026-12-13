# Enterprise WMS Architecture

## Layered Spring Boot Architecture
`React Frontend (5185)` -> `HTTP REST /api/v1` -> `Spring Security JWT Filter` -> `Controllers (@RestController)` -> `Service Layer (@Service @Transactional)` -> `Spring Data JPA Repositories` -> `MySQL 8 / H2 MySQL-Mode`

## Core Package Structure (`com.wms`)
- `config`: OpenAPI/Swagger, CORS, Transaction & Security beans
- `security`: `JwtTokenProvider`, `JwtAuthenticationFilter`, `CustomUserDetailsService`
- `enums`: RoleType, PurchaseOrderStatus, TransferStatus, SalesOrderStatus, MovementType, ReturnType
- `entity`: All 29 normalized relational entities (`@Entity`, `@Version` optimistic locking on `Inventory`, `BigDecimal` money precision)
- `repository`: Spring Data JPA interfaces with unique constraint lookups & inventory locking queries
- `dto`: Java 21 `record` API request/response contracts (JPA entities never exposed directly)
- `service` & `service.impl`: Transactional inventory ledger, partial PO receiving, inter-warehouse transfers, sales order stock reservations, picking/packing, shipments & returns
- `controller`: Versioned `/api/v1/*` controllers enforcing `@PreAuthorize`
- `exception`: Global `@RestControllerAdvice` handler + custom business conflict/bad-request exceptions
