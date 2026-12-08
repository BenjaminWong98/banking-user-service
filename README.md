# Banking User Service

For a selective logging override, see [application-local.yml](src/main/resources/application-local.yml). With the optional `local` profile, WebClient events go to `logs/user-local.log` instead of the downstream file. See the [shared logging guide](../banking-common-utils/docs/logging.md) for profile and routing details.

The user service manages demo user records and combines user information with payment history. It stores users in SQL Server through Spring Data R2DBC and calls the transaction service using WebFlux `WebClient`. User response DTOs leave out password hashes. Credential-based registration belongs to the auth service.

## API

The service listens on port `8082` by default. Through the gateway, add the `/users` prefix and send a bearer token.

| Method and service path | Purpose |
| --- | --- |
| `GET /` | List users |
| `GET /{id}` | Get a user and their payment history |
| `GET /details?page=0` | List users with payment history, 10 users per page |
| `POST /create` | Create a user record from `name` and `email` |
| `DELETE /{id}` | Delete a user record |
| `POST /pay` | Submit a simulated payment with `userId` and `amount` |

Responses use `ApiResponse<T>` with `serviceId: user-service` for envelopes generated here. The outbound payment client propagates trace context. History lookups can retry transient failures; submitting a payment does not automatically retry.

## Build and run

Use **JDK 21**, Maven, and **Spring Boot 4.0.5**. Follow the [local dependency build order](../banking-common-utils/docs/webflux-feature-rollout.md#local-build) for sibling checkouts.

- Configure `spring.r2dbc` in [application.yml](src/main/resources/application.yml) or a profile override. The local database is `maybank_demo_db` on SQL Server, and a live flow needs the `users` table.
- Start the transaction service to use payment endpoints and history. `PAYMENT_SERVICE_URL` defaults to `http://localhost:8083`. The payment client's resilience policy is configured in the same YAML file.

```sh
mvn package
java -jar target/banking-user-service-0.0.1-SNAPSHOT.jar
```

The integration tests use a mocked repository and local HTTP stub to check payment response decoding, trace propagation, and the difference between read and write retries.
